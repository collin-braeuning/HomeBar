package com.homebar.catalog

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.drawing.CategoryIcon
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Liquor
import com.homebar.theme.ACCESSIBILITY_FONT_SCALE
import com.homebar.theme.FilterButtonSize
import com.homebar.theme.FilterSheetSize
import com.homebar.theme.IngredientNameStyle
import com.homebar.theme.ListHeadingStyle
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.MessageBodyStyle
import com.homebar.theme.MessageHeadingStyle
import com.homebar.theme.ingredientShades
import com.homebar.theme.rgb
import com.homebar.ui.SearchField
import kotlinx.coroutines.launch

/**
 * The list's Filter button (REC-023). On, it is filled with the text color and shows how many filters are
 * on, which is also its spoken state.
 */
@Composable
internal fun FilterButton(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val on = count > 0
  val scheme = MaterialTheme.colorScheme
  val spoken =
    if (on) stringResource(R.string.filter_button_state, count) else stringResource(R.string.filter_button_state_none)
  Surface(
    onClick = onClick,
    modifier = modifier.semantics { stateDescription = spoken },
    shape = RoundedCornerShape(if (on) FilterButtonSize.CornerOn else FilterButtonSize.CornerOff),
    color = if (on) scheme.primary else scheme.secondaryContainer,
    contentColor = if (on) scheme.onPrimary else scheme.onSecondaryContainer,
  ) {
    Row(
      modifier = Modifier.heightIn(min = FilterButtonSize.MinHeight).padding(horizontal = 16.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(ImageVector.vectorResource(R.drawable.ic_filter_lines), contentDescription = null, Modifier.size(18.dp))
      Text(stringResource(R.string.filter_button), style = MaterialTheme.typography.labelLarge)
      if (on) {
        Box(
          Modifier
            .heightIn(min = FilterButtonSize.Count)
            .background(scheme.onPrimary, CircleShape)
            .padding(horizontal = 7.dp)
            .clearAndSetSemantics {},
          contentAlignment = Alignment.Center,
        ) {
          Text(count.toString(), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
        }
      }
    }
  }
}

/**
 * The filter sheet (REC-090): Favorites, the liquors, the ingredients with their search, and "Show".
 * [hinge] is the fold that splits columns, in screen pixels, since the sheet has a window of its own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSheetModal(sheet: FilterSheet, hinge: Rect?, send: (CatalogScreen.Event) -> Unit) {
  // Opened fully, with no half-open position (why: 015 research R8).
  val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
  val scope = rememberCoroutineScope()
  // Slides away before the state layer drops it. A swipe, a tap outside and back all mean Cancel.
  val close: (CatalogScreen.Event) -> Unit = { event ->
    scope.launch { state.hide() }.invokeOnCompletion { send(event) }
  }
  val neutral = LocalNeutralColors.current
  ModalBottomSheet(
    onDismissRequest = { send(CatalogScreen.Event.SheetDismissed) },
    sheetState = state,
    sheetMaxWidth = FilterSheetSize.MaxWidth,
    containerColor = neutral.page,
    contentColor = neutral.ink,
  ) {
    FilterSheetContent(
      sheet,
      hinge,
      send = { event ->
        when (event) {
          CatalogScreen.Event.ShowTapped, CatalogScreen.Event.SheetDismissed -> close(event)
          else -> send(event)
        }
      },
    )
  }
}

/** Where the "Ingredients" heading is in the one column: after Favorites and the liquors. */
private const val INGREDIENTS_ITEM = 2

/** Less height than this with the keyboard up leaves no room for the top row and "Show". */
private val CRAMPED_HEIGHT = 240.dp

/** The sheet's content, in one column or on two sides (REC-093). */
@Composable
internal fun FilterSheetContent(
  sheet: FilterSheet,
  hinge: Rect?,
  send: (CatalogScreen.Event) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
  // Where the content starts on the screen, to place the hinge within it.
  var originX by remember { mutableFloatStateOf(0f) }
  BoxWithConstraints(
    modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
      .padding(horizontal = FilterSheetSize.Edge)
      .onGloballyPositioned { originX = it.positionOnScreen().x },
  ) {
    val width = maxWidth.value
    val inContent =
      hinge?.let {
        with(density) {
          val left = (it.left - originX).toDp().value
          val hingeWidth = it.width().toDp().value
          // Content space starts at the leading edge (SHL-026), which is the right one right to left.
          SheetSide(if (rightToLeft) width - left - hingeWidth else left, hingeWidth)
        }
      }
    val layout = filterSheetLayout(width, inContent, density.fontScale >= ACCESSIBILITY_FONT_SCALE)
    val trailing = layout.trailing
    var searching by remember { mutableStateOf(false) }
    val typing = searching && WindowInsets.ime.getBottom(density) > 0
    // With the keyboard up in a short window, only the search and what it finds have room.
    val cramped = typing && maxHeight < CRAMPED_HEIGHT
    // Each arrangement scrolls on its own: shared, a fold would open the one column at the ingredients.
    val list = key(trailing == null) { rememberLazyListState() }
    // Brings the search to the top while it is typed in, so the keyboard doesn't cover what it finds.
    val searchItem = if (trailing == null) INGREDIENTS_ITEM else 0
    LaunchedEffect(typing, cramped, sheet.query) {
      if (typing) list.animateScrollToItem(if (cramped) searchItem + 1 else searchItem)
    }
    val search: @Composable () -> Unit = {
      IngredientSearch(sheet.query, send, Modifier.onFocusChanged { searching = it.hasFocus })
    }
    val show: @Composable () -> Unit = {
      if (!cramped) ShowButton(sheet.shownCount) { send(CatalogScreen.Event.ShowTapped) }
    }
    if (trailing == null) {
      Column(Modifier.padding(start = layout.leading.x.dp).width(layout.leading.width.dp).fillMaxHeight()) {
        if (!cramped) TopRow(sheet, send)
        LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(SHEET_SPACING.dp)) {
          item(key = "favorites") { FavoritesToggle(sheet.choices.favoritesOnly, send) }
          item(key = "liquors") { Liquors(sheet, layout.liquorColumns, send) }
          item(key = "ingredients-heading") {
            IngredientsHeading(Modifier.padding(top = FilterSheetSize.SectionGap))
          }
          // Stays under the top row once the list scrolls.
          stickyHeader(key = "search") { search() }
          ingredientRows(sheet, layout.ingredientColumns, send)
        }
        show()
      }
    } else {
      // The heading beside the top row is as tall as it, so the search starts level with Favorites.
      var topRowHeight by remember { mutableIntStateOf(0) }
      val headingHeight = with(density) { topRowHeight.toDp() } - SHEET_SPACING.dp
      Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(layout.leading.width.dp).fillMaxHeight()) {
          TopRow(sheet, send, Modifier.onSizeChanged { topRowHeight = it.height })
          Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SHEET_SPACING.dp),
          ) {
            FavoritesToggle(sheet.choices.favoritesOnly, send)
            Liquors(sheet, layout.liquorColumns, send)
          }
        }
        Spacer(Modifier.width((trailing.x - layout.leading.x - layout.leading.width).dp))
        Column(Modifier.width(trailing.width.dp).fillMaxHeight()) {
          LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(SHEET_SPACING.dp)) {
            item(key = "ingredients-heading") {
              Box(
                Modifier.heightIn(min = headingHeight.coerceAtLeast(0.dp)),
                contentAlignment = Alignment.CenterStart,
              ) { IngredientsHeading(bottom = 0.dp) }
            }
            stickyHeader(key = "search") { search() }
            ingredientRows(sheet, layout.ingredientColumns, send)
          }
          show()
        }
      }
    }
  }
}

/** "Cancel", the title and "Clear all", which wraps at large text rather than cutting off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopRow(sheet: FilterSheet, send: (CatalogScreen.Event) -> Unit, modifier: Modifier = Modifier) {
  FlowRow(
    modifier = modifier.fillMaxWidth().padding(bottom = SHEET_SPACING.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    TextButton(onClick = { send(CatalogScreen.Event.SheetDismissed) }) {
      Text(stringResource(R.string.filter_cancel))
    }
    Text(
      stringResource(R.string.filter_title),
      style = ListHeadingStyle,
      modifier = Modifier.padding(horizontal = 8.dp).semantics { heading() },
    )
    TextButton(onClick = { send(CatalogScreen.Event.ChoicesCleared) }) {
      // Quiet with nothing to clear.
      val neutral = LocalNeutralColors.current
      Text(stringResource(R.string.filter_clear_all), color = if (sheet.choices.isOn) neutral.ink else neutral.quietInk)
    }
  }
}

@Composable
private fun FavoritesToggle(on: Boolean, send: (CatalogScreen.Event) -> Unit) {
  Row(
    modifier =
    Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(FilterSheetSize.Corner))
      .background(LocalNeutralColors.current.panel)
      .toggleable(value = on, role = Role.Switch) { send(CatalogScreen.Event.FavoritesChoiceToggled) }
      .heightIn(min = FilterSheetSize.FavoritesMinHeight)
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(stringResource(R.string.favorites_filter), style = IngredientNameStyle, modifier = Modifier.weight(1f))
    Switch(checked = on, onCheckedChange = null)
  }
}

/** A section's name and how its choices combine, as one heading (REC-090). */
@Composable
private fun SheetHeading(
  name: String,
  combine: String,
  spoken: String,
  modifier: Modifier = Modifier,
  bottom: Dp = SHEET_SPACING.dp,
) {
  val quiet = LocalNeutralColors.current.quietInk
  Text(
    buildAnnotatedString {
      append(name)
      append(' ')
      withStyle(SpanStyle(color = quiet)) { append(combine) }
    },
    style = ListHeadingStyle,
    modifier =
    modifier.padding(bottom = bottom).clearAndSetSemantics {
      heading()
      contentDescription = spoken
    },
  )
}

@Composable
private fun IngredientsHeading(modifier: Modifier = Modifier, bottom: Dp = SHEET_SPACING.dp) {
  SheetHeading(
    stringResource(R.string.filter_ingredients),
    stringResource(R.string.filter_ingredients_combine),
    stringResource(R.string.filter_ingredients_spoken),
    modifier,
    bottom,
  )
}

@Composable
private fun Liquors(sheet: FilterSheet, columns: Int, send: (CatalogScreen.Event) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(SHEET_SPACING.dp)) {
    SheetHeading(
      stringResource(R.string.filter_liquors),
      stringResource(R.string.filter_liquors_combine),
      stringResource(R.string.filter_liquors_spoken),
      Modifier.padding(top = FilterSheetSize.SectionGap - SHEET_SPACING.dp),
    )
    sheet.liquors.chunked(columns).forEach { row ->
      TileRow(row, columns) { liquor, place ->
        LiquorTile(liquor, liquor.name in sheet.choices.liquors, place) {
          send(CatalogScreen.Event.LiquorChoiceToggled(liquor.name))
        }
      }
    }
  }
}

/** Tiles of equal width and, in a row, equal height (PAN-068). A short last row keeps the columns. */
@Composable
private fun <T> TileRow(items: List<T>, columns: Int, tile: @Composable (T, Modifier) -> Unit) {
  Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(SHEET_SPACING.dp)) {
    items.forEach { tile(it, Modifier.weight(1f).fillMaxHeight()) }
    repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
  }
}

/** A bottle and a name, pale or, when chosen, stronger and checked (REC-090, PAN-067's shades). */
@Composable
private fun LiquorTile(liquor: Liquor, chosen: Boolean, modifier: Modifier, onToggle: () -> Unit) {
  val shades = ingredientShades(liquor.color)
  val spoken = stringResource(R.string.filter_liquor_description, liquor.name)
  Box(
    modifier
      .clip(RoundedCornerShape(FilterSheetSize.Corner))
      .background(rgb(if (chosen) shades.header else shades.card))
      .selectable(selected = chosen, role = Role.Checkbox, onClick = onToggle)
      .semantics { contentDescription = spoken }
      .heightIn(min = FilterSheetSize.LiquorMinHeight),
  ) {
    Column(
      Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 4.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      CategoryIcon(IngredientCategory.SPIRIT, liquor.color, Modifier.size(FilterSheetSize.Bottle))
      Text(
        liquor.name,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics {},
      )
    }
    if (chosen) {
      Icon(
        Icons.Filled.CheckCircle,
        contentDescription = null,
        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp),
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun IngredientSearch(query: String, send: (CatalogScreen.Event) -> Unit, modifier: Modifier = Modifier) {
  Box(modifier.fillMaxWidth().background(LocalNeutralColors.current.page).padding(bottom = SHEET_SPACING.dp)) {
    SearchField(
      query,
      { send(CatalogScreen.Event.IngredientQueryChanged(it)) },
      stringResource(R.string.ingredient_search_placeholder),
    )
  }
}

private fun LazyListScope.ingredientRows(sheet: FilterSheet, columns: Int, send: (CatalogScreen.Event) -> Unit) {
  if (sheet.ingredients.isEmpty()) {
    item(key = "no-ingredients") { NoIngredients() }
    return
  }
  items(sheet.ingredients.chunked(columns), key = { row -> row.first().id }) { row ->
    TileRow(row, columns) { ingredient, place ->
      IngredientChoiceTile(ingredient, ingredient.id in sheet.choices.ingredients, place) {
        send(CatalogScreen.Event.IngredientChoiceToggled(ingredient.id))
      }
    }
  }
}

/** A name and a check, in the ingredient's own shades (REC-090, PAN-067). */
@Composable
private fun IngredientChoiceTile(ingredient: Ingredient, chosen: Boolean, modifier: Modifier, onToggle: () -> Unit) {
  val shades = ingredientShades(ingredient.color)
  val spoken = stringResource(R.string.filter_ingredient_description, ingredient.name)
  Row(
    modifier
      .clip(RoundedCornerShape(FilterSheetSize.Corner))
      .background(rgb(if (chosen) shades.header else shades.card))
      .selectable(selected = chosen, role = Role.Checkbox, onClick = onToggle)
      .semantics { contentDescription = spoken }
      .heightIn(min = FilterSheetSize.IngredientMinHeight)
      .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(ingredient.name, style = IngredientNameStyle, modifier = Modifier.weight(1f).clearAndSetSemantics {})
    Icon(
      imageVector = if (chosen) Icons.Filled.CheckCircle else ImageVector.vectorResource(R.drawable.ic_circle_outline),
      contentDescription = null,
      modifier = Modifier.size(24.dp),
      tint = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
    )
  }
}

/** The sheet's search finds nothing, with no drawing. */
@Composable
private fun NoIngredients() {
  val neutral = LocalNeutralColors.current
  Column(
    Modifier.fillMaxWidth().padding(vertical = 24.dp).semantics(mergeDescendants = true) {
      liveRegion = LiveRegionMode.Polite
    },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      stringResource(R.string.ingredients_no_matches_title),
      style = MessageHeadingStyle,
      textAlign = TextAlign.Center,
    )
    Text(
      stringResource(R.string.filter_no_ingredients_body),
      style = MessageBodyStyle,
      color = neutral.quietInk,
      textAlign = TextAlign.Center,
    )
  }
}

/** Always in view, with the number the choices would list (REC-092). It works at 0. */
@Composable
private fun ShowButton(count: Int, onClick: () -> Unit) {
  HorizontalDivider()
  Button(
    onClick = onClick,
    modifier =
    Modifier.fillMaxWidth().padding(vertical = SHEET_SPACING.dp).heightIn(min = FilterSheetSize.ShowMinHeight),
  ) {
    Text(
      if (count == 1) stringResource(R.string.filter_show_one) else stringResource(R.string.filter_show, count),
      style = IngredientNameStyle,
      textAlign = TextAlign.Center,
      // The new number is announced after a choice.
      modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
  }
}
