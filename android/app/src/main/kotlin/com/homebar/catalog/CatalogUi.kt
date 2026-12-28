package com.homebar.catalog

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toComposeRect
import androidx.compose.ui.node.Ref
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.match.MatchGroup
import com.homebar.match.NearMiss
import com.homebar.match.nearMiss
import com.homebar.theme.HomeBarTheme
import com.homebar.ui.InkFilterChip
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
    is CatalogScreen.State.Loading -> BesideFold(fold, modifier) { CatalogLoading(it) }
    is CatalogScreen.State.Loaded -> CatalogPanes(state, directive, listState, fold, modifier)
    CatalogScreen.State.Empty -> BesideFold(fold, modifier) { CatalogEmpty(it) }
    CatalogScreen.State.Error -> BesideFold(fold, modifier) { CatalogError(it) }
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
    modifier = modifier,
  )
}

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
  // A LazyColumn holds on to its first visible key, so anything arriving above it would be left off
  // screen: the groups, which would also follow the first ungrouped recipe down into its group
  // (#59), the pantry notice (REC-013, REC-014), and the recipes the favorites filter brings back. A list
  // still at the top is told to stay there. A scrolled one keeps its place, as does every other
  // change to the groups.
  val grouped = match != null
  remember(grouped, state.pantryNotice, state.favoritesOnly) {
    val atTop =
      Snapshot.withoutReadObservation {
        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
      }
    if (atTop) listState.requestScrollToItem(0)
    atTop
  }
  Column(modifier = modifier.fillMaxSize()) {
    FavoritesBar(state.favoritesOnly) { state.eventSink(CatalogScreen.Event.FavoritesFilterToggled) }
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
          item(key = "empty-pantry-note") { NoteText(stringResource(R.string.match_empty_pantry_note)) }
        }
        if (match.nextBottles.isNotEmpty()) {
          item(key = "next-bottle-header") { GroupHeader(stringResource(R.string.match_next_bottle_header)) }
          items(match.nextBottles, key = { "next-${it.ingredientId}" }) { bottle ->
            NextBottleRow(state.ingredientNames.getValue(bottle.ingredientId), bottle.readyUnlocks)
          }
        }
        for (group in MatchGroup.entries) {
          val results = match.group(group)
          if (results.isNotEmpty()) {
            item(key = "header-$group") { GroupHeader(groupHeaderText(group)) }
            items(results, key = { it.recipeId }) { result ->
              val recipe = recipesById.getValue(result.recipeId)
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
      if (state.showsEmptyFavorites) {
        item(key = "no-favorites") { CatalogNoFavorites() }
      }
    }
  }
}

/** The list's top bar. The root already applies the window insets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoritesBar(favoritesOnly: Boolean, onToggle: () -> Unit) {
  val spoken =
    stringResource(
      if (favoritesOnly) R.string.favorites_filter_state_on else R.string.favorites_filter_state_off,
    )
  TopAppBar(
    title = {},
    actions = {
      InkFilterChip(
        selected = favoritesOnly,
        onClick = onToggle,
        label = stringResource(R.string.favorites_filter),
        modifier = Modifier.padding(end = 16.dp).semantics { stateDescription = spoken },
        tonal = true,
      )
    },
    windowInsets = WindowInsets(),
  )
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

/** REC-019: only a near-miss (one or two missing) names anything. */
@Composable
private fun needsText(nearMiss: NearMiss): String = when (nearMiss) {
  is NearMiss.One -> stringResource(R.string.match_needs_one, nearMiss.name)
  is NearMiss.Two -> stringResource(R.string.match_needs_two, nearMiss.first, nearMiss.second)
}

@Composable
private fun GroupHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    fontWeight = FontWeight.SemiBold,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
  )
}

@Composable
private fun NoteText(text: String) {
  Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * REC-013, REC-014: the owned set could not be read. The list stays usable: ungrouped if nothing was ever read,
 * otherwise with the last groups, which are then [stale].
 */
@Composable
private fun PantryNotice(stale: Boolean) {
  val announcement =
    stringResource(
      if (stale) {
        R.string.match_pantry_stale_announcement
      } else {
        R.string.match_pantry_unreadable_announcement
      },
    )
  Text(
    text = stringResource(if (stale) R.string.match_pantry_stale else R.string.match_pantry_unreadable),
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.error,
    modifier =
    Modifier.semantics(mergeDescendants = true) {
      contentDescription = announcement
      liveRegion = LiveRegionMode.Assertive
    },
  )
}

/** REC-011: hidden by the caller when the engine has nothing to suggest. */
@Composable
private fun NextBottleRow(name: String, readyUnlocks: Int) {
  val finishes =
    if (readyUnlocks == 1) {
      stringResource(R.string.match_finishes_one)
    } else {
      stringResource(R.string.match_finishes_many, readyUnlocks)
    }
  Row(
    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(text = name, style = MaterialTheme.typography.bodyLarge)
    Text(
      text = finishes,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

private val CARD_PADDING = 16.dp

/** Around the selected card: told by the outline's presence, not by a colour change alone. */
private val SELECTED_OUTLINE = 3.dp

/**
 * REC-021 / T032: nothing here fixes a height or caps lines, so every line wraps and the card
 * grows with the text. Do not add `maxLines` or `Modifier.height` to card content.
 */
@Composable
private fun RecipeCard(
  recipe: Recipe,
  ingredientNames: Map<String, String>,
  unit: DisplayUnit,
  nearMiss: NearMiss?,
  isFavorite: Boolean,
  isSelected: Boolean,
  onFavorite: () -> Unit,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val smallest = MeasureFormatter.base(recipe.ingredients)
  val lines = recipe.ingredients.map { it.displayText(ingredientNames, unit, smallest) }
  val spokenLines = recipe.ingredients.map { it.spokenText(ingredientNames, unit, smallest) }
  val locale = LocalConfiguration.current.locales[0]
  val base =
    stringResource(
      R.string.catalog_card_description,
      recipe.name,
      recipe.descriptor,
      spokenList(spokenLines, locale),
    )
  val needs = nearMiss?.let { needsText(it) }
  val description = if (needs != null) "$base $needs." else base
  // The heart's 48 dp target is centred on the name's first line, whatever the font scale, and adds no
  // height to the card: below the name, only the drawn heart's clear space overlaps the text.
  val nameLine = with(LocalDensity.current) { MaterialTheme.typography.titleLarge.lineHeight.toDp() }
  val heartTop = (CARD_PADDING + nameLine / 2 - 24.dp).coerceAtLeast(0.dp)

  // The heart is a sibling drawn over the card, never a child: the card replaces its
  // descendants' semantics, which would hide a button inside it from TalkBack.
  Box(modifier = modifier.fillMaxWidth()) {
    // clearAndSetSemantics drops the click action Card's `onClick` would contribute, so the
    // button role and action are re-declared on the one merged node TalkBack sees.
    Card(
      onClick = onClick,
      // Drawn inside the card's bounds, so marking it moves nothing.
      border = if (isSelected) BorderStroke(SELECTED_OUTLINE, MaterialTheme.colorScheme.primary) else null,
      modifier =
      Modifier.fillMaxWidth().clearAndSetSemantics {
        contentDescription = description
        role = Role.Button
        // Only on the marked card, so the others are not each read as "not selected".
        if (isSelected) selected = true
        onClick {
          onClick()
          true
        }
      },
    ) {
      Column(modifier = Modifier.padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // The end padding keeps a long name from running under the heart.
        Text(
          text = recipe.name,
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(end = 44.dp),
        )
        Text(
          text = recipe.descriptor,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (needs != null) {
          Text(text = needs, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        Column(modifier = Modifier.padding(top = 8.dp)) {
          lines.forEach { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
        }
      }
    }
    FavoriteButton(
      isFavorite = isFavorite,
      label =
      stringResource(
        if (isFavorite) R.string.favorite_row_remove else R.string.favorite_row_add,
        recipe.name,
      ),
      onClick = onFavorite,
      modifier = Modifier.align(Alignment.TopEnd).padding(top = heartTop, end = 4.dp),
    )
  }
}

/**
 * `[measure] [name] [preparation]`, space-joined, each omitted when absent: "60 ml Bourbon",
 * "Orange peel", "1 Sugar cube". The name comes from the resolved catalog entry, never from the
 * line. An absent part must never leave an empty slot, a dash, or the word "null". [base] is the
 * recipe's, from [MeasureFormatter.base].
 */
internal fun RecipeIngredientLine.displayText(
  names: Map<String, String>,
  unit: DisplayUnit,
  base: Int?,
  quantity: Int = 1,
): String = joinLine(MeasureFormatter.text(this, unit, base, quantity), names.getValue(ingredientId), quantity)

/** [displayText] as assistive technology reads it: "60 milliliters Bourbon". */
internal fun RecipeIngredientLine.spokenText(
  names: Map<String, String>,
  unit: DisplayUnit,
  base: Int?,
  quantity: Int = 1,
): String = joinLine(MeasureFormatter.spoken(this, unit, base, quantity), names.getValue(ingredientId), quantity)

private fun RecipeIngredientLine.joinLine(measure: String?, name: String, quantity: Int): String {
  val line = listOfNotNull(measure, name, preparation).joinToString(" ")
  if (!MeasureFormatter.pluralizes(this, quantity)) return line
  // The line ends with the preparation, or with the name when there is none.
  val last = line.substringAfterLast(' ')
  return line.dropLast(last.length) + MeasureFormatter.plural(last)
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
