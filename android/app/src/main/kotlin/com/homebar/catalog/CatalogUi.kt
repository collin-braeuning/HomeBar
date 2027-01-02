package com.homebar.catalog

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldValue
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toComposeRect
import androidx.compose.ui.node.Ref
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.ingredients.IngredientCategory
import com.homebar.match.MatchGroup
import com.homebar.match.nearMiss
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.ListBarSize
import com.homebar.theme.ListHeadingStyle
import com.homebar.theme.RecipeListSize
import com.homebar.theme.ScreenTitleStyle
import com.homebar.ui.BesideFold
import com.homebar.ui.SearchField
import com.homebar.ui.rememberFoldBounds
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import kotlinx.coroutines.delay
import java.time.Instant

/**
 * Renders any [CatalogScreen.State]: a loading, empty or error state alone at every width, and a
 * loaded catalog as the list and the open recipe, in one pane or two. Holds no data of its own,
 * only where things are scrolled to and where focus should go.
 *
 * The list's scroll position is hoisted here, above the Loading/Loaded switch and the panes, so it
 * outlives the list leaving the composition: behind a recipe in one pane (REC-017), or at the other
 * destination (SHL-004, SHL-005).
 */
@Composable
fun Catalog(
  state: CatalogScreen.State,
  modifier: Modifier = Modifier,
  /** The fold that splits columns, in window pixels. A test passes one; no device in it has a hinge. */
  fold: Rect? = rememberFoldBounds(),
) {
  val listState = rememberLazyListState()
  val directive = catalogPaneDirective(currentWindowAdaptiveInfoV2(), fold)
  val twoPanes = directive.maxHorizontalPartitions > 1

  // "Show" and "Clear filters" start the list at its top (REC-095). What was already seen is saved, so
  // coming back to the list keeps its place.
  var seenRestarts by rememberSaveable { mutableIntStateOf(0) }
  val restarts = (state as? CatalogScreen.State.Loaded)?.listRestarts
  if (restarts != null) {
    remember(restarts) {
      if (restarts > seenRestarts) listState.requestScrollToItem(0)
      seenRestarts = restarts
      restarts
    }
  }

  // The view reports the pane count; the state layer decides what follows from it.
  val reported = (state as? CatalogScreen.State.Loaded)?.showsTwoPanes
  LaunchedEffect(twoPanes, state::class, reported) {
    val report = CatalogScreen.Event.PaneCountChanged(twoPanes)
    when (state) {
      is CatalogScreen.State.Loading -> state.eventSink(report)
      is CatalogScreen.State.Loaded -> if (state.showsTwoPanes != twoPanes) state.eventSink(report)
      CatalogScreen.State.Empty, CatalogScreen.State.Error -> Unit
    }
  }

  when (state) {
    is CatalogScreen.State.Loading -> CatalogLoadingPanes(directive, modifier)
    is CatalogScreen.State.Loaded -> CatalogPanes(state, directive, listState, fold, modifier)
    CatalogScreen.State.Empty -> TitledState(fold, modifier) { CatalogEmpty(it) }
    CatalogScreen.State.Error -> TitledState(fold, modifier) { CatalogError(it) }
  }

  // Out here, where it outlasts the list pane, so a return from a recipe says nothing new.
  if (state is CatalogScreen.State.Loaded) CountAnnouncement(state)

  val sheet = (state as? CatalogScreen.State.Loaded)?.sheet
  if (sheet != null) {
    // The sheet has a window of its own, so the fold goes to it in screen pixels (why: 015 research R7).
    val view = LocalView.current
    val onScreen =
      fold?.let {
        val window = IntArray(2).also(view.rootView::getLocationOnScreen)
        Rect(it).apply { offset(window[0], window[1]) }
      }
    FilterSheetModal(sheet, onScreen, state.eventSink)
  }
}

/**
 * Speaks the count when it changes while a filter or the search is on (REC-094). The list shows none, so
 * there is no element to be a live region: an empty one would be a stop for TalkBack.
 */
@Composable
private fun CountAnnouncement(state: CatalogScreen.State.Loaded) {
  val count =
    if (state.isNarrowed) stringResource(R.string.recipes_narrowing, state.recipes.size, state.total) else null
  val view = LocalView.current
  var announced by rememberSaveable { mutableStateOf(count) }
  LaunchedEffect(count) {
    if (count != announced) {
      announced = count
      // Deprecated in favor of live regions and pane titles, neither of which speaks with nothing shown.
      @Suppress("DEPRECATION")
      if (count != null) view.announceForAccessibility(count)
    }
  }
}

/**
 * The library's directive, with two panes from medium width, and changed where a hinge counts
 * (SHL-023; why: 019 research R3): only [fold] is kept clear, with no spacer beside it, and a change
 * of layout never moves focus.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun catalogPaneDirective(info: WindowAdaptiveInfo, fold: Rect?): PaneScaffoldDirective {
  val base = calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(info)
  // Not copy(), which turns automatic focus back on.
  return PaneScaffoldDirective(
    maxHorizontalPartitions = base.maxHorizontalPartitions,
    horizontalPartitionSpacerSize = if (fold == null) base.horizontalPartitionSpacerSize else 0.dp,
    maxVerticalPartitions = base.maxVerticalPartitions,
    verticalPartitionSpacerSize = base.verticalPartitionSpacerSize,
    defaultPanePreferredWidth = base.defaultPanePreferredWidth,
    defaultPanePreferredHeight = base.defaultPanePreferredHeight,
    // Window pixels; the scaffold places them within itself, beside a navigation rail or not.
    excludedBounds = listOfNotNull(fold?.toComposeRect()),
    shouldAutoFocusCurrentDestination = false,
  )
}

/**
 * The list and the open recipe. Which panes show comes from the selection, not from a navigator with
 * a back stack of its own.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun CatalogPanes(
  state: CatalogScreen.State.Loaded,
  directive: PaneScaffoldDirective,
  listState: LazyListState,
  fold: Rect?,
  modifier: Modifier = Modifier,
) {
  val twoPanes = directive.maxHorizontalPartitions > 1
  val open = state.openRecipe
  // A new state for each recipe, so a different one starts at its top (and so does one opened again).
  val openScroll = key(open?.recipe?.id) { rememberScrollState() }
  // With one pane the recipe is still on screen while it leaves after back.
  val last = remember { Ref<Pair<OpenRecipe, ScrollState>>() }
  if (open != null) last.value = open to openScroll
  val shown = if (open != null) open to openScroll else last.value.takeUnless { twoPanes }

  // With a screen reader the recipe's own heart is what holds focus when the recipe closes: the
  // filter and the cards' hearts are in the list. The prompt then takes it.
  var recipeHeldFocus by remember { mutableStateOf(false) }
  // A tap that left the recipe open.
  LaunchedEffect(state.favorites) { if (state.openRecipe != null) recipeHeldFocus = false }

  BackHandler(enabled = !twoPanes && open != null) { state.eventSink(CatalogScreen.Event.Deselect) }

  val both = PaneAdaptedValue.Expanded
  val none = PaneAdaptedValue.Hidden
  ListDetailPaneScaffold(
    directive = directive,
    value =
    ThreePaneScaffoldValue(
      primary = if (twoPanes || open != null) both else none,
      secondary = if (twoPanes || open == null) both else none,
      tertiary = none,
    ),
    listPane = {
      AnimatedPane(Modifier.semantics { isTraversalGroup = true }) {
        CatalogList(state, listState, markSelected = twoPanes)
      }
    },
    detailPane = {
      // After the list in reading order.
      AnimatedPane(
        Modifier.semantics {
          isTraversalGroup = true
          traversalIndex = 1f
        },
      ) {
        if (shown != null) {
          val (recipe, scroll) = shown
          // Nothing of one recipe's screen carries over to the next.
          key(recipe.recipe.id) {
            RecipeDetail(
              state,
              fold = fold,
              open = recipe,
              showsBack = !twoPanes,
              scrollState = scroll,
              onFavorite = {
                recipeHeldFocus = true
                state.eventSink(CatalogScreen.Event.FavoriteTapped(recipe.recipe.id))
              },
            )
          }
        } else if (twoPanes) {
          val focus = remember { FocusRequester() }
          val view = LocalView.current
          LaunchedEffect(Unit) {
            if (recipeHeldFocus) {
              delay(SCREEN_READER_FOCUS_DELAY_MILLIS)
              if (view.context.isScreenReaderOn()) {
                focus.requestFocus()
                view.focusScreenReaderTarget()
              }
              recipeHeldFocus = false
            }
          }
          RecipePrompt(
            Modifier
              .focusRequester(focus)
              .focusProperties { canFocus = view.context.isScreenReaderOn() }
              .focusable()
              .semantics { screenReaderTarget() },
          )
        }
      }
    },
    modifier = modifier.behindStatusBar(open?.recipe?.look?.takeUnless { twoPanes }),
  )
}

/**
 * The placeholders where the loaded list will be: the whole width with one pane, the list's column
 * with two, placed by the same scaffold, so clear of a hinge as the list is (REC-087). Nothing else.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun CatalogLoadingPanes(directive: PaneScaffoldDirective, modifier: Modifier = Modifier) {
  val both = PaneAdaptedValue.Expanded
  val none = PaneAdaptedValue.Hidden
  val twoPanes = directive.maxHorizontalPartitions > 1
  ListDetailPaneScaffold(
    directive = directive,
    value = ThreePaneScaffoldValue(primary = if (twoPanes) both else none, secondary = both, tertiary = none),
    listPane = {
      AnimatedPane {
        Column(Modifier.fillMaxSize()) {
          ListBar()
          CatalogLoading(Modifier.weight(1f))
        }
      }
    },
    detailPane = { AnimatedPane {} },
    modifier = modifier,
  )
}

/** The space around the list's items, and around their placeholders. */
internal val RecipeListPadding =
  PaddingValues(
    start = RecipeListSize.ScreenEdge,
    top = RecipeListSize.Top,
    end = RecipeListSize.ScreenEdge,
    bottom = RecipeListSize.ScreenEdge,
  )

private val RecipeListUnderSearchPadding =
  PaddingValues(
    start = RecipeListSize.ScreenEdge,
    top = RecipeListSize.Gap,
    end = RecipeListSize.ScreenEdge,
    bottom = RecipeListSize.ScreenEdge,
  )

/** Android's compact height. */
private val SHORT_WINDOW = 480.dp

/**
 * 004: while [CatalogScreen.State.Loaded.match] is `null` (the owned set has not been read yet,
 * REC-007) every recipe shows in catalog order with no tier badge, as before 004. Once it
 * arrives, the list sections into the four match groups, in the order the engine returns them
 * (MAT-021: never re-sorted here), with "Worth buying next" above them when the engine has
 * suggestions (REC-011). A group with no recipes, header included, is omitted (REC-008).
 */
@Composable
private fun CatalogList(
  state: CatalogScreen.State.Loaded,
  listState: LazyListState,
  /** Beside the recipe, the selected card is marked. */
  markSelected: Boolean,
  modifier: Modifier = Modifier,
) {
  val marked = state.selectedRecipeId.takeIf { markSelected }
  val onSelect: (String) -> Unit = { state.eventSink(CatalogScreen.Event.Select(it)) }
  val recipesById = remember(state.recipes) { state.recipes.associateBy { it.id } }
  val match = state.match
  val onFavorite: (String) -> Unit = { state.eventSink(CatalogScreen.Event.FavoriteTapped(it)) }
  // In a short window the field scrolls with the list, which would otherwise have no room. The window's
  // height, not what the keyboard leaves of it, so typing never moves the field.
  val short = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < SHORT_WINDOW
  // A LazyColumn holds on to its first visible key, so anything arriving above it would be left off
  // screen: the groups, which would also follow the first ungrouped recipe down into its group
  // (#59), the pantry notice (REC-013, REC-014), and the recipes a filter brings back. A list
  // still at the top is told to stay there, as is one turned into a short window, where the search
  // field arrives as a row above. A scrolled one keeps its place, as does every other
  // change to the groups.
  val grouped = match != null
  remember(grouped, state.pantryNotice, state.filter, short) {
    val atTop =
      Snapshot.withoutReadObservation {
        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
      }
    if (atTop) listState.requestScrollToItem(0)
    atTop
  }
  val search: @Composable (Modifier) -> Unit = { placed ->
    SearchField(
      state.search,
      { state.eventSink(CatalogScreen.Event.SearchChanged(it)) },
      stringResource(R.string.recipe_search_placeholder),
      placed,
    )
  }
  Column(modifier = modifier.fillMaxSize()) {
    ListBar {
      FilterButton(state.filter.count, onClick = { state.eventSink(CatalogScreen.Event.FiltersOpened) })
    }
    // Outside the list, so it stays in view while the list scrolls (REC-096).
    if (!short) search(Modifier.padding(horizontal = RecipeListSize.ScreenEdge))
    // A notice or a card right under the search field stands off it as items do from each other. A
    // group header has its own space above it.
    val underSearch = !short && (state.pantryNotice || match == null || state.emptyPantry)
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = if (underSearch) RecipeListUnderSearchPadding else RecipeListPadding,
      verticalArrangement = Arrangement.spacedBy(RecipeListSize.Gap),
    ) {
      if (short) item(key = "search") { search(Modifier) }
      // Outside the branch: a failed first read has a notice and no match (REC-013).
      if (state.pantryNotice) {
        item(key = "pantry-notice") { PantryNotice(stale = match != null) }
      }
      if (match == null) {
        items(state.recipes, key = { it.id }) { recipe ->
          RecipeCard(
            recipe,
            state.ingredientNames,
            state.unit,
            nearMiss = null,
            isFavorite = recipe.id in state.favorites,
            isSelected = recipe.id == marked,
            onFavorite = { onFavorite(recipe.id) },
            onClick = { onSelect(recipe.id) },
          )
        }
      } else {
        if (state.emptyPantry) {
          item(key = "empty-pantry-note") { PantryHint() }
        }
        if (match.nextBottles.isNotEmpty()) {
          item(key = "next-bottle-header") { GroupHeader(stringResource(R.string.match_next_bottle_header)) }
          item(key = "next-bottles") {
            BuySuggestions(
              match.nextBottles.map {
                BuySuggestion(
                  checkNotNull(state.ingredientNames[it.ingredientId]) { "a next bottle has no name" },
                  state.ingredientCategories[it.ingredientId] ?: IngredientCategory.OTHER,
                  state.ingredientColors[it.ingredientId] ?: Look.DEFAULT.color,
                  it.readyUnlocks,
                )
              },
            )
          }
        }
        for (group in MatchGroup.entries) {
          val results = match.group(group)
          if (results.isNotEmpty()) {
            item(key = "header-$group") { GroupHeader(groupHeaderText(group)) }
            items(results, key = { it.recipeId }) { result ->
              val recipe = checkNotNull(recipesById[result.recipeId]) { "a match has no recipe" }
              val nearMiss = result.nearMiss(state.ingredientNames)
              RecipeCard(
                recipe,
                state.ingredientNames,
                state.unit,
                nearMiss,
                isFavorite = recipe.id in state.favorites,
                isSelected = recipe.id == marked,
                onFavorite = { onFavorite(recipe.id) },
                onClick = { onSelect(recipe.id) },
              )
            }
          }
        }
      }
      // Where the recipe rows would be, so everything above them stays (REC-025; why: 008 A35).
      when (state.nothingListed) {
        NothingListed.NO_FAVORITES -> item(key = "no-favorites") { CatalogNoFavorites() }

        NothingListed.NO_MATCHES ->
          item(key = "no-matches") {
            CatalogNoMatches(onClear = { state.eventSink(CatalogScreen.Event.FiltersCleared) })
          }

        null -> Unit
      }
    }
  }
}

/** The list's empty and error states, under its title and on one side of a hinge (REC-067). */
@Composable
private fun TitledState(fold: Rect?, modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) {
  BesideFold(fold, modifier) { placed ->
    Column(placed) {
      ListBar()
      content(Modifier.weight(1f))
    }
  }
}

/**
 * The list's title and, once it has loaded, the Filter button (REC-006). The button drops under the
 * title where the two don't fit side by side, so both stay whole at any text size. The root already
 * applies the window insets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListBar(modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
  FlowRow(
    modifier =
    modifier
      .fillMaxWidth()
      .heightIn(min = ListBarSize.MinHeight)
      .padding(horizontal = RecipeListSize.ScreenEdge),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalArrangement = Arrangement.Center,
    itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = stringResource(R.string.destination_recipes),
      style = ScreenTitleStyle,
      modifier = Modifier.padding(end = ListBarSize.Gap).semantics { heading() },
    )
    action?.invoke()
  }
}

@Composable
private fun groupHeaderText(group: MatchGroup): String = stringResource(
  when (group) {
    MatchGroup.READY -> R.string.match_ready_header
    MatchGroup.ONE_AWAY -> R.string.match_one_away_header
    MatchGroup.TWO_AWAY -> R.string.match_two_away_header
    MatchGroup.NOT_YET -> R.string.match_not_yet_header
  },
)

@Composable
private fun GroupHeader(title: String) {
  Text(
    text = title,
    style = ListHeadingStyle,
    modifier = Modifier.padding(top = RecipeListSize.HeaderTop).semantics { heading() },
  )
}

/**
 * `[measure] [names] [preparation]`, space-joined, each omitted when absent: "60 ml Bourbon",
 * "45 ml Bourbon or Rye whiskey", "1 Sugar cube". The names are the line's choices (CAT-072), from the
 * resolved catalog entries, never from the line. An absent part must never leave an empty slot, a dash, or the word "null". [base] is the
 * recipe's, from [MeasureFormatter.base].
 */
internal fun RecipeIngredientLine.displayText(
  names: Map<String, String>,
  unit: DisplayUnit,
  base: Int?,
  quantity: Int = 1,
): String = joinLine(MeasureFormatter.text(this, unit, base, quantity), names, quantity)

/** [displayText] as assistive technology reads it: "60 milliliters Bourbon". */
internal fun RecipeIngredientLine.spokenText(
  names: Map<String, String>,
  unit: DisplayUnit,
  base: Int?,
  quantity: Int = 1,
): String = joinLine(MeasureFormatter.spoken(this, unit, base, quantity), names, quantity)

/** The line as a card shows and speaks it: by its own ingredient alone, without the others it accepts (REC-018). */
internal fun RecipeIngredientLine.asOnCard(): RecipeIngredientLine = copy(alternatives = emptyList())

private fun RecipeIngredientLine.joinLine(measure: String?, names: Map<String, String>, quantity: Int): String {
  val choiceNames = choices.map { checkNotNull(names[it.ingredientId]) { "a line's ingredient has no name" } }
  // A count's plural is on the preparation when there is one, else on every choice's name (UNT-023).
  val shown =
    if (preparation != null) choiceNames else choiceNames.map { MeasureFormatter.pluralized(it, this, quantity) }
  val line = listOfNotNull(measure, MeasureFormatter.choiceText(shown), preparation).joinToString(" ")
  return if (preparation != null) MeasureFormatter.pluralized(line, this, quantity) else line
}

@Preview(showBackground = true)
@Composable
private fun CatalogPreview() {
  val recipe =
    Recipe(
      id = "1",
      name = "Negroni",
      descriptor = "Bitter, boozy and balanced.",
      source = RecipeSource("HomeBar", null, null),
      ingredients =
      listOf(
        RecipeIngredientLine("gin", 120, LineUnit.ML, null),
        RecipeIngredientLine("orange", null, null, "peel"),
      ),
      steps = emptyList(),
      updatedAt = Instant.EPOCH,
      deletedAt = null,
      ownerId = null,
    )
  HomeBarTheme {
    Catalog(
      CatalogScreen.State.Loaded(
        listOf(recipe),
        mapOf("gin" to "Gin", "orange" to "Orange"),
        selectedRecipeId = null,
        match = null,
        pantryNotice = false,
        emptyPantry = false,
        eventSink = {},
      ),
    )
  }
}
