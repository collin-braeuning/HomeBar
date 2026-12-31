package com.homebar.ingredients

import android.graphics.Rect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.homebar.R
import com.homebar.drawing.CATEGORY_SCALLOP
import com.homebar.drawing.CategoryIcon
import com.homebar.drawing.MessageArt
import com.homebar.theme.ACCESSIBILITY_FONT_SCALE
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.IngredientCategoryStyle
import com.homebar.theme.IngredientNameStyle
import com.homebar.theme.IngredientTileSize
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.PlaceholderSize
import com.homebar.theme.SearchFieldHeight
import com.homebar.theme.ingredientShades
import com.homebar.theme.rgb
import com.homebar.ui.BesideFold
import com.homebar.ui.InkFilterChip
import com.homebar.ui.PlaceholderBar
import com.homebar.ui.PlaceholderCircle
import com.homebar.ui.PlaceholderShape
import com.homebar.ui.rememberFoldBounds

/**
 * Renders any [IngredientsScreen.State]. The grid state is hoisted above the state switch so
 * the scroll position survives the brief Loading state, as the catalog's does (SHL-004, SHL-005).
 */
@Composable
fun Ingredients(state: IngredientsScreen.State, modifier: Modifier = Modifier, fold: Rect? = rememberFoldBounds()) {
  val gridState = rememberLazyGridState()
  when (state) {
    IngredientsScreen.State.Loading -> IngredientsLoading(fold, modifier)
    is IngredientsScreen.State.Loaded -> IngredientsLoaded(state, gridState, fold, modifier)
    IngredientsScreen.State.Empty -> BesideFold(fold, modifier) { IngredientsEmpty(it) }
    IngredientsScreen.State.Error -> BesideFold(fold, modifier) { IngredientsError(it) }
  }
}

private val ScreenPadding = 16.dp

/** The disabled search field is the field color at half strength, as the loading drawing has it. */
private const val DISABLED_FIELD_ALPHA = 0.5f

/** PAN-040, PAN-065: the space between tiles, shared with iOS. */
internal val INGREDIENT_COLUMN_SPACING = 8.dp

/** PAN-040. */
private val MIN_FOLD_SIDE_WIDTH = 240.dp

/** PAN-065. */
private val MIN_WIDTH_FOR_TWO_COLUMNS = 296.dp

/** PAN-065. */
private val MIN_COLUMN_WIDTH_FOR_THREE_OR_MORE = 240.dp

/** PAN-065: the columns across [width]. Pure, so both platforms assert the same `fold-cases.json`. */
internal fun ingredientColumnCount(width: Dp, accessibilitySize: Boolean): Int {
  val usual =
    if (width < MIN_WIDTH_FOR_TWO_COLUMNS) {
      1
    } else {
      val fitting =
        (width + INGREDIENT_COLUMN_SPACING) / (MIN_COLUMN_WIDTH_FOR_THREE_OR_MORE + INGREDIENT_COLUMN_SPACING)
      maxOf(2, fitting.toInt())
    }
  return if (accessibilitySize) maxOf(1, usual / 2) else usual
}

/** PAN-040: a side of a fold narrower than one column has none. */
internal fun foldSideColumnCount(side: Dp, accessibilitySize: Boolean): Int =
  if (side < MIN_FOLD_SIDE_WIDTH) 0 else ingredientColumnCount(side, accessibilitySize)

/**
 * PAN-037: the column count is a function of the width available and the text size, never of device
 * identity (PAN-065). No detail pane (PAN-037, PAN-007; why: 002 research R7).
 *
 * With a fully occluding vertical fold the grid is a run of columns each side of a gutter the width of
 * the fold, with the same per-side column rule as iOS (PAN-038 to PAN-042). The fold's reported bounds
 * decide where the sides end, so an asymmetric fold is honoured as reported.
 *
 * The tiles of a row are as tall as its tallest (PAN-068).
 */
@Composable
private fun IngredientGrid(
  ingredients: List<Ingredient>,
  owned: Set<String>,
  onToggle: (String) -> Unit,
  gridState: LazyGridState,
  plan: FoldGridPlan?,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val measurer = rememberTextMeasurer()
  val categoryNames = IngredientCategory.entries.associateWith { it.displayName() }
  val inset = with(density) { IngredientTileSize.InsetHorizontal.roundToPx() }
  TileGrid(ingredients, { it.id }, gridState, plan, modifier) { ingredient, index, tileWidths, placed ->
    // How many lines the longest name, and the longest category, in this tile's row need.
    val row = index / tileWidths.size
    val members = ingredients.drop(row * tileWidths.size).take(tileWidths.size)
    val (nameLines, categoryLines) =
      remember(members, tileWidths, density) {
        fun lines(text: String, style: TextStyle, column: Int) = measurer.measure(
          text,
          style,
          constraints = Constraints(maxWidth = maxOf(0, tileWidths[column] - 2 * inset)),
        ).lineCount
        members.indices.maxOf { lines(members[it].name, IngredientNameStyle, it) } to
          members.indices.maxOf { lines(categoryNames.getValue(members[it].category), IngredientCategoryStyle, it) }
      }
    IngredientRow(ingredient, ingredient.id in owned, { onToggle(ingredient.id) }, placed, nameLines, categoryLines)
  }
}

/** Marks a tile's placeholder for a test. */
internal const val INGREDIENT_PLACEHOLDER_TAG = "ingredient-placeholder"

/** The loaded grid's columns, spacing and split at a fold, with placeholders for tiles (PAN-074). */
@Composable
internal fun IngredientPlaceholderGrid(gridState: LazyGridState, plan: FoldGridPlan?, modifier: Modifier = Modifier) {
  val places = remember { List(PlaceholderSize.TILES) { it } }
  TileGrid(places, { it }, gridState, plan, modifier, scrolls = false) { place, _, _, placed ->
    IngredientPlaceholder(
      PlaceholderSize.TileNames[place % PlaceholderSize.TileNames.size],
      placed.testTag(INGREDIENT_PLACEHOLDER_TAG),
    )
  }
}

/**
 * [items] as tiles in the grid's columns. [tile] is given its item, the item's index, the width of each
 * tile in a row, left to right and in pixels, and what places it in its column.
 */
@Composable
private fun <T : Any> TileGrid(
  items: List<T>,
  key: (T) -> Any,
  gridState: LazyGridState,
  plan: FoldGridPlan?,
  modifier: Modifier = Modifier,
  scrolls: Boolean = true,
  tile: @Composable (T, Int, List<Int>, Modifier) -> Unit,
) {
  val density = LocalDensity.current
  BoxWithConstraints(modifier.fillMaxSize()) {
    val spacing = with(density) { INGREDIENT_COLUMN_SPACING.roundToPx() }
    val count = ingredientColumnCount(maxWidth - ScreenPadding * 2, density.fontScale >= ACCESSIBILITY_FONT_SCALE)
    val foldColumns = plan?.columns(spacing)
    // The width of each tile in one row, left to right.
    val tileWidths =
      if (plan == null || foldColumns == null) {
        val content = constraints.maxWidth - 2 * with(density) { ScreenPadding.roundToPx() }
        List(count) { (content - (count - 1) * spacing) / count }
      } else {
        foldColumns.filterIndexed { index, _ -> index != plan.leftColumns }.map { it.width - it.trailingSpace }
      }

    if (plan == null || foldColumns == null) {
      LazyVerticalGrid(
        columns = GridCells.Fixed(count),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(INGREDIENT_COLUMN_SPACING),
        horizontalArrangement = Arrangement.spacedBy(INGREDIENT_COLUMN_SPACING),
        userScrollEnabled = scrolls,
      ) {
        itemsIndexed(items, key = { _, it -> key(it) }) { index, it -> tile(it, index, tileWidths, Modifier) }
      }
    } else {
      // The grid's own spacing is zero: spacing lives inside the columns (see FoldColumn), because a
      // uniform grid spacing would also fall either side of the gutter and overflow the content.
      LazyVerticalGrid(
        columns = FoldColumns(foldColumns),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(INGREDIENT_COLUMN_SPACING),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        userScrollEnabled = scrolls,
      ) {
        val cells = foldCells(items, plan)
        itemsIndexed(cells, key = { index, cell -> cell?.let(key) ?: "gutter-$index" }) { index, cell ->
          if (cell == null) {
            Spacer(Modifier.height(1.dp))
          } else {
            val column = foldColumns[index % foldColumns.size]
            // The gutter cells are not items, so take them out of the index.
            val gutters = index / foldColumns.size + if (index % foldColumns.size > plan.leftColumns) 1 else 0
            val trailing = with(density) { column.trailingSpace.toDp() }
            tile(cell, index - gutters, tileWidths, Modifier.padding(end = trailing))
          }
        }
      }
    }
  }
}

private class FoldColumns(private val columns: List<FoldColumn>) : GridCells {
  override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> =
    columns.map { it.width }
}

/** The items in order, with a `null` in each row's gutter column. */
internal fun <T : Any> foldCells(items: List<T>, plan: FoldGridPlan): List<T?> {
  val result = mutableListOf<T?>()
  val iterator = items.iterator()
  while (true) {
    repeat(plan.leftColumns) {
      if (!iterator.hasNext()) return result
      result += iterator.next()
    }
    result += null
    repeat(plan.rightColumns) {
      if (!iterator.hasNext()) return result
      result += iterator.next()
    }
    if (!iterator.hasNext()) return result
  }
}

/** One column: its slot width, and how much of it is spacing after the cell rather than cell. */
internal data class FoldColumn(val width: Int, val trailingSpace: Int)

/**
 * The fold decision (PAN-038 to PAN-043), in the grid's content space and in pixels. Pure, so
 * both platforms can assert the same `fold-cases.json`. `leftWidth + gutter + rightWidth` is
 * `contentWidth` exactly.
 */
internal data class FoldGridPlan(
  val leftColumns: Int,
  val rightColumns: Int,
  val leftWidth: Int,
  val rightWidth: Int,
  val gutter: Int,
) {
  /**
   * Left run, gutter, right run. Spacing falls inside a run and never beside the gutter, and a side
   * with no columns is folded into the gutter column so the gutter stays over the hinge.
   */
  fun columns(spacing: Int): List<FoldColumn> {
    fun run(side: Int, count: Int): List<FoldColumn> {
      if (count == 0) return emptyList()
      val cell = (side - (count - 1) * spacing) / count
      return (0 until count).map { i ->
        val last = i == count - 1
        // The last cell takes the rounding remainder so the run fills its side exactly.
        val own = if (last) side - (count - 1) * (cell + spacing) else cell
        FoldColumn(width = own + if (last) 0 else spacing, trailingSpace = if (last) 0 else spacing)
      }
    }
    val gutterWidth =
      gutter + (if (leftColumns == 0) leftWidth else 0) + (if (rightColumns == 0) rightWidth else 0)
    return run(leftWidth, leftColumns) + FoldColumn(gutterWidth, 0) + run(rightWidth, rightColumns)
  }
}

/**
 * Null when the fold does not intersect the content (`maxX <= 0` or `minX >= contentWidth`), in
 * which case the grid spans the content. A side exactly zero wide is a legitimate zero-column side.
 */
internal fun foldGridPlan(contentWidth: Int, foldMinX: Int, foldMaxX: Int, sideColumns: (Int) -> Int): FoldGridPlan? {
  if (foldMaxX <= foldMinX || foldMaxX <= 0 || foldMinX >= contentWidth) return null
  val minX = maxOf(0, foldMinX)
  val maxX = minOf(contentWidth, foldMaxX)
  val left = minX
  val right = contentWidth - maxX
  return FoldGridPlan(
    leftColumns = sideColumns(left),
    rightColumns = sideColumns(right),
    leftWidth = left,
    rightWidth = right,
    gutter = maxX - minX,
  )
}

/**
 * PAN-007 to PAN-009, PAN-066, PAN-067: the whole tile is the one control. One accessibility element reading
 * "<name>, <category>, owned" or "<name>, <category>, not owned", with a single click action labelled with what it
 * will do. Nothing here fixes a height or caps lines, so the tile grows with large text. [nameLines] and
 * [categoryLines] are the least it takes, to match the other tiles of its row (PAN-068).
 */
@Composable
internal fun IngredientRow(
  ingredient: Ingredient,
  isOwned: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
  nameLines: Int = 1,
  categoryLines: Int = 1,
) {
  val category = ingredient.category.displayName()
  val description =
    stringResource(
      if (isOwned) R.string.ingredient_row_description_owned else R.string.ingredient_row_description,
      ingredient.name,
      category,
    )
  val action =
    stringResource(if (isOwned) R.string.ingredient_action_mark_not_owned else R.string.ingredient_action_mark_owned)
  val shape = RoundedCornerShape(IngredientTileSize.Corner)
  val shades = ingredientShades(ingredient.color)
  TileFrame(
    color = rgb(if (isOwned) shades.header else shades.card),
    modifier =
    modifier
      .fillMaxWidth()
      .clip(shape)
      .clickable(onClickLabel = action, role = Role.Button, onClick = onToggle)
      .semantics(mergeDescendants = true) { contentDescription = description },
    icon = { CategoryIcon(ingredient.category, ingredient.color, Modifier.size(IngredientTileSize.Icon)) },
    mark = {
      Icon(
        imageVector = if (isOwned) {
          Icons.Filled.CheckCircle
        } else {
          ImageVector.vectorResource(R.drawable.ic_circle_outline)
        },
        contentDescription = null,
        modifier = Modifier.size(IngredientTileSize.Mark),
        tint = if (isOwned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      )
    },
  ) {
    Text(text = ingredient.name, style = IngredientNameStyle, minLines = nameLines)
    Text(
      text = category,
      style = IngredientCategoryStyle,
      color = LocalNeutralColors.current.categoryText,
      minLines = categoryLines,
    )
  }
}

/** A tile's shape while the ingredients load: the same frame, with a bar for each line. */
@Composable
private fun IngredientPlaceholder(nameWidth: Dp, modifier: Modifier = Modifier) {
  TileFrame(
    color = LocalNeutralColors.current.panel,
    modifier = modifier.fillMaxWidth(),
    icon = { PlaceholderShape(CATEGORY_SCALLOP, IngredientTileSize.Icon) },
    mark = { PlaceholderCircle(IngredientTileSize.Mark) },
  ) {
    PlaceholderBar(IngredientNameStyle, nameWidth)
    PlaceholderBar(IngredientCategoryStyle, PlaceholderSize.TileCategory)
  }
}

/** The icon and mark at the top of a tile, and its words at the bottom. */
@Composable
private fun TileFrame(
  color: Color,
  modifier: Modifier,
  icon: @Composable () -> Unit,
  mark: @Composable () -> Unit,
  words: @Composable () -> Unit,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(IngredientTileSize.Corner),
    colors = CardDefaults.cardColors(containerColor = color, contentColor = MaterialTheme.colorScheme.onSurface),
  ) {
    Column(
      modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(min = IngredientTileSize.MinHeight)
        .padding(horizontal = IngredientTileSize.InsetHorizontal, vertical = IngredientTileSize.InsetVertical)
        .clearAndSetSemantics {},
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        icon()
        mark()
      }
      Column { words() }
    }
  }
}

/**
 * A pill filled with the field color, with no outline or underline. While it has any text, spaces
 * included, an X empties it and nothing else; the field keeps focus (PAN-070).
 */
@Composable
internal fun SearchField(query: String, onQueryChange: (String) -> Unit, enabled: Boolean = true) {
  val fill = LocalNeutralColors.current.field
  val ink = MaterialTheme.colorScheme.onSurface
  TextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = Modifier.fillMaxWidth().heightIn(min = SearchFieldHeight),
    enabled = enabled,
    placeholder = { Text(stringResource(R.string.ingredient_search_placeholder)) },
    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
    trailingIcon =
    if (query.isEmpty()) {
      null
    } else {
      {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.ingredient_search_clear))
        }
      }
    },
    singleLine = true,
    shape = CircleShape,
    colors =
    TextFieldDefaults.colors(
      focusedContainerColor = fill,
      unfocusedContainerColor = fill,
      disabledContainerColor = fill.copy(alpha = DISABLED_FIELD_ALPHA),
      focusedLeadingIconColor = ink,
      unfocusedLeadingIconColor = ink,
      focusedTrailingIconColor = ink,
      unfocusedTrailingIconColor = ink,
      focusedIndicatorColor = Color.Transparent,
      unfocusedIndicatorColor = Color.Transparent,
      disabledIndicatorColor = Color.Transparent,
    ),
  )
}

/**
 * The search field above the filters, or, beside a fold, the field on one side of it and the filters on
 * the other. With no column on one side, both are on the other (PAN-069, SHL-025).
 */
@Composable
internal fun IngredientControls(plan: FoldGridPlan?, field: @Composable () -> Unit, filters: @Composable () -> Unit) {
  val density = LocalDensity.current
  fun Int.dp() = with(density) { toDp() }
  when {
    plan == null -> {
      field()
      filters()
    }

    plan.leftColumns > 0 && plan.rightColumns > 0 ->
      Row {
        Column(Modifier.width(plan.leftWidth.dp())) { field() }
        Spacer(Modifier.width(plan.gutter.dp()))
        Column(
          modifier = Modifier.width(plan.rightWidth.dp()).heightIn(min = SearchFieldHeight),
          verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) { filters() }
      }

    else -> {
      val leading = plan.leftColumns > 0
      Column(
        modifier =
        Modifier
          .padding(start = if (leading) 0.dp else (plan.leftWidth + plan.gutter).dp())
          .width((if (leading) plan.leftWidth else plan.rightWidth).dp()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        field()
        filters()
      }
    }
  }
}

/**
 * The controls over what [content] shows, and the split both take at a fold. At large text the controls
 * must not push the list out of reach (PAN-009): they are capped at 40% of the height available and
 * scroll inside that cap. They stay above the content, not in it, so they don't scroll with the list.
 */
@Composable
internal fun IngredientsFrame(
  fold: Rect?,
  modifier: Modifier = Modifier,
  controls: @Composable (FoldGridPlan?) -> Unit,
  content: @Composable (FoldGridPlan?) -> Unit,
) {
  val density = LocalDensity.current
  var originX by remember { mutableStateOf(0) }
  BoxWithConstraints(
    modifier = modifier.fillMaxSize().onGloballyPositioned { originX = it.positionInWindow().round().x },
  ) {
    val headerMax = maxHeight * 0.4f
    val padding = with(density) { ScreenPadding.roundToPx() }
    val accessibilitySize = density.fontScale >= ACCESSIBILITY_FONT_SCALE
    val plan =
      fold?.let {
        foldGridPlan(
          contentWidth = constraints.maxWidth - 2 * padding,
          foldMinX = it.left - originX - padding,
          foldMaxX = it.right - originX - padding,
        ) { side -> foldSideColumnCount(with(density) { side.toDp() }, accessibilitySize) }
      }?.takeIf { it.leftColumns + it.rightColumns > 0 }
    Column(modifier = Modifier.fillMaxSize()) {
      Column(
        Modifier.heightIn(max = headerMax)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        controls(plan)
      }
      content(plan)
    }
  }
}

/** "Owned only" and the categories, in one row that scrolls sideways so it stays a single line. */
@Composable
internal fun FilterChips(criteria: FilterCriteria, send: (IngredientsScreen.Event) -> Unit, enabled: Boolean = true) {
  Row(
    modifier = Modifier.horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    InkFilterChip(
      selected = criteria.ownedOnly,
      onClick = { send(IngredientsScreen.Event.OwnedOnlyChanged(!criteria.ownedOnly)) },
      label = stringResource(R.string.ingredient_owned_only_label),
      enabled = enabled,
    )
    // PAN-029: "Owned only" comes first. The categories after it are one group with a spoken label
    // and nothing drawn for it, spaced as the outer row is, and "Owned only" stays outside it.
    val categoriesLabel = stringResource(R.string.ingredient_categories_label)
    Row(
      modifier =
      Modifier.semantics {
        contentDescription = categoriesLabel
        isTraversalGroup = true
      },
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IngredientCategory.entries.forEach { category ->
        InkFilterChip(
          selected = category in criteria.categories,
          onClick = { send(IngredientsScreen.Event.CategoryToggled(category)) },
          label = category.displayName(),
          enabled = enabled,
        )
      }
    }
  }
}

/** Search, category and ownership controls above the grid, or the message when nothing shows. */
@Composable
private fun IngredientsLoaded(
  state: IngredientsScreen.State.Loaded,
  gridState: LazyGridState,
  fold: Rect?,
  modifier: Modifier = Modifier,
) {
  val send: (IngredientsScreen.Event) -> Unit = state.eventSink
  val narrowing = stringResource(R.string.ingredient_narrowing, state.ingredients.size, state.total)
  // Moved, not rebuilt, when a fold puts it beside the filters, so it keeps its focus.
  val search = remember {
    movableContentOf { query: String, onQueryChange: (String) -> Unit -> SearchField(query, onQueryChange) }
  }
  IngredientsFrame(
    fold = fold,
    modifier = modifier,
    controls = { plan ->
      val field = @Composable {
        search(state.criteria.query) { send(IngredientsScreen.Event.QueryChanged(it)) }
      }
      val filters = @Composable {
        FilterChips(state.criteria, send)
        if (state.criteria.isActive) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = narrowing,
              style = MaterialTheme.typography.bodySmall,
              modifier =
              Modifier.weight(1f).semantics {
                // Announced whenever the count changes while a criterion is active (PAN-033).
                liveRegion = LiveRegionMode.Polite
              },
            )
            TextButton(onClick = { send(IngredientsScreen.Event.ClearFilters) }) {
              Text(stringResource(R.string.ingredient_clear_filters))
            }
          }
        }
      }
      IngredientControls(plan, field, filters)
    },
  ) { plan ->
    when (state.emptiness) {
      IngredientsScreen.Emptiness.BAR_IS_EMPTY ->
        BesideFold(fold) { placed ->
          IngredientsNothingVisible(
            art = MessageArt.EMPTY_BAR,
            title = R.string.ingredients_bar_empty_title,
            body = R.string.ingredients_bar_empty_body,
            announcement = R.string.ingredients_bar_empty_announcement,
            onClear = { send(IngredientsScreen.Event.ClearFilters) },
            modifier = placed,
          )
        }

      IngredientsScreen.Emptiness.NO_MATCHES ->
        BesideFold(fold) { placed ->
          IngredientsNothingVisible(
            art = MessageArt.NO_MATCHES,
            title = R.string.ingredients_no_matches_title,
            body = R.string.ingredients_no_matches_body,
            announcement = R.string.ingredients_no_matches_announcement,
            onClear = { send(IngredientsScreen.Event.ClearFilters) },
            modifier = placed,
          )
        }

      null ->
        IngredientGrid(
          ingredients = state.ingredients,
          owned = state.owned,
          onToggle = { send(IngredientsScreen.Event.ToggleOwned(it)) },
          gridState = gridState,
          plan = plan,
        )
    }
  }
}

/**
 * Sentence-case display name. Presentation only: the wire values and the decoded model stay
 * lowercase (PAN-004).
 */
@Composable
internal fun IngredientCategory.displayName(): String = stringResource(
  when (this) {
    IngredientCategory.SPIRIT -> R.string.category_spirit
    IngredientCategory.LIQUEUR -> R.string.category_liqueur
    IngredientCategory.MIXER -> R.string.category_mixer
    IngredientCategory.JUICE -> R.string.category_juice
    IngredientCategory.SYRUP -> R.string.category_syrup
    IngredientCategory.BITTERS -> R.string.category_bitters
    IngredientCategory.GARNISH -> R.string.category_garnish
    IngredientCategory.OTHER -> R.string.category_other
  },
)

@Preview(showBackground = true)
@Composable
private fun IngredientsPreview() {
  HomeBarTheme {
    Ingredients(
      IngredientsScreen.State.Loaded(
        listOf(
          Ingredient("1", "Gin", IngredientCategory.SPIRIT),
          Ingredient("2", "Lime juice", IngredientCategory.JUICE),
        ),
      ),
    )
  }
}

@Composable
private fun IngredientTileStates() {
  Surface {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(false, true).forEach { owned ->
        IngredientRow(Ingredient("1", "Gin", IngredientCategory.SPIRIT), owned, {})
      }
    }
  }
}

@Preview
@Composable
private fun IngredientTileLightPreview() {
  HomeBarTheme(darkTheme = false) { IngredientTileStates() }
}

@Preview
@Composable
private fun IngredientTileDarkPreview() {
  HomeBarTheme(darkTheme = true) { IngredientTileStates() }
}
