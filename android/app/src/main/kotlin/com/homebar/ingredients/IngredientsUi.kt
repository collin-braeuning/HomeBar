package com.homebar.ingredients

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.homebar.R
import com.homebar.drawing.CategoryIcon
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.IngredientCategoryStyle
import com.homebar.theme.IngredientNameStyle
import com.homebar.theme.IngredientTileSize
import com.homebar.theme.LocalIngredientColors
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.SearchFieldHeight
import com.homebar.ui.InkFilterChip
import com.homebar.ui.rememberFoldBounds

/**
 * Renders any [IngredientsScreen.State]. The grid state is hoisted above the state switch so
 * the scroll position survives the brief Loading state, as the catalog's does (SHL-004, SHL-005).
 */
@Composable
fun Ingredients(state: IngredientsScreen.State, modifier: Modifier = Modifier) {
  val gridState = rememberLazyGridState()
  when (state) {
    IngredientsScreen.State.Loading -> IngredientsLoading(modifier)
    is IngredientsScreen.State.Loaded -> IngredientsLoaded(state, gridState, modifier)
    IngredientsScreen.State.Empty -> IngredientsEmpty(modifier)
    IngredientsScreen.State.Error -> IngredientsError(modifier)
  }
}

/** SHL-027, PAN-040: minimum cell width, shared with iOS. Asserted by IngredientGridColumnsTest. */
internal val INGREDIENT_GRID_MIN_CELL_WIDTH = 280.dp

/** PAN-039, PAN-040: inter-cell spacing, shared with iOS. */
internal val INGREDIENT_GRID_SPACING = 12.dp

internal val ingredientGridCells = GridCells.Adaptive(minSize = INGREDIENT_GRID_MIN_CELL_WIDTH)

/**
 * PAN-037: an adaptive grid, so the column count is a function of the width available and never
 * of device identity. A minimum cell width of 280dp gives one column on a phone and more on a
 * tablet or unfolded device. No detail pane (PAN-037, PAN-007; why: 002 research R7).
 *
 * With a fully occluding vertical fold the grid becomes a run of columns each side of a gutter the
 * width of the fold, using the same per-side column rule as iOS (PAN-038 to PAN-042). The fold's
 * reported bounds decide where the sides end, so an asymmetric fold is honoured as reported.
 */
@Composable
private fun IngredientGrid(
  ingredients: List<Ingredient>,
  owned: Set<String>,
  onToggle: (String) -> Unit,
  gridState: LazyGridState,
  modifier: Modifier = Modifier,
) {
  val fold = rememberFoldBounds()
  val density = LocalDensity.current
  val padding = 16.dp
  var origin by remember { mutableStateOf(IntOffset.Zero) }
  var width by remember { mutableStateOf(0) }
  val plan =
    fold?.let {
      val contentLeft = origin.x + with(density) { padding.roundToPx() }
      foldGridPlan(
        contentWidth = width - 2 * with(density) { padding.roundToPx() },
        foldMinX = it.left - contentLeft,
        foldMaxX = it.right - contentLeft,
        minCell = with(density) { INGREDIENT_GRID_MIN_CELL_WIDTH.roundToPx() },
        spacing = with(density) { INGREDIENT_GRID_SPACING.roundToPx() },
      )
    }
  val modifierWithOrigin =
    modifier.fillMaxSize().onGloballyPositioned {
      origin = it.positionInWindow().round()
      width = it.size.width
    }
  if (plan == null || plan.leftColumns + plan.rightColumns == 0) {
    LazyVerticalGrid(
      columns = ingredientGridCells,
      state = gridState,
      modifier = modifierWithOrigin,
      contentPadding = PaddingValues(padding),
      verticalArrangement = Arrangement.spacedBy(INGREDIENT_GRID_SPACING),
      horizontalArrangement = Arrangement.spacedBy(INGREDIENT_GRID_SPACING),
    ) {
      items(ingredients, key = { it.id }) { IngredientRow(it, it.id in owned, { onToggle(it.id) }) }
    }
  } else {
    val columns = plan.columns(with(density) { INGREDIENT_GRID_SPACING.roundToPx() })
    // The grid's own spacing is zero: spacing lives inside the columns (see FoldColumn), because a
    // uniform grid spacing would also fall either side of the gutter and overflow the content.
    LazyVerticalGrid(
      columns = FoldColumns(columns),
      state = gridState,
      modifier = modifierWithOrigin,
      contentPadding = PaddingValues(padding),
      verticalArrangement = Arrangement.spacedBy(INGREDIENT_GRID_SPACING),
      horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
      val cells = foldCells(ingredients, plan)
      itemsIndexed(cells, key = { index, cell -> cell?.id ?: "gutter-$index" }) { index, cell ->
        if (cell == null) {
          Spacer(Modifier.height(1.dp))
        } else {
          val column = columns[index % columns.size]
          IngredientRow(
            cell,
            cell.id in owned,
            { onToggle(cell.id) },
            Modifier.padding(end = with(density) { column.trailingSpace.toDp() }),
          )
        }
      }
    }
  }
}

private class FoldColumns(private val columns: List<FoldColumn>) : GridCells {
  override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> =
    columns.map { it.width }
}

/** Ingredients in order, with a `null` placeholder in each row's gutter column. */
internal fun foldCells(ingredients: List<Ingredient>, plan: FoldGridPlan): List<Ingredient?> {
  val result = mutableListOf<Ingredient?>()
  val iterator = ingredients.iterator()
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

/** `max(0, floor((side + spacing) / (minCell + spacing)))`: a narrow side yields no columns. */
internal fun foldSideColumns(side: Int, minCell: Int, spacing: Int): Int =
  maxOf(0, (side + spacing) / (minCell + spacing))

/**
 * Null when the fold does not intersect the content (`maxX <= 0` or `minX >= contentWidth`), in
 * which case the adaptive grid is used. A side exactly zero wide is a legitimate zero-column side.
 */
internal fun foldGridPlan(contentWidth: Int, foldMinX: Int, foldMaxX: Int, minCell: Int, spacing: Int): FoldGridPlan? {
  if (foldMaxX <= foldMinX || foldMaxX <= 0 || foldMinX >= contentWidth) return null
  val minX = maxOf(0, foldMinX)
  val maxX = minOf(contentWidth, foldMaxX)
  val left = minX
  val right = contentWidth - maxX
  return FoldGridPlan(
    leftColumns = foldSideColumns(left, minCell, spacing),
    rightColumns = foldSideColumns(right, minCell, spacing),
    leftWidth = left,
    rightWidth = right,
    gutter = maxX - minX,
  )
}

/**
 * PAN-007 to PAN-009, PAN-066, PAN-067: the whole tile is the one control. One accessibility element reading
 * "<name>, <category>, owned" or "<name>, <category>, not owned", with a single click action labelled with what it
 * will do. Nothing here fixes a height or caps lines, so the tile grows with large text.
 */
@Composable
internal fun IngredientRow(
  ingredient: Ingredient,
  isOwned: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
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
  val colors = LocalIngredientColors.current.getValue(ingredient.category)
  Card(
    modifier =
    modifier
      .fillMaxWidth()
      .clip(shape)
      .clickable(onClickLabel = action, role = Role.Button, onClick = onToggle)
      .semantics(mergeDescendants = true) { contentDescription = description },
    shape = shape,
    colors =
    CardDefaults.cardColors(
      containerColor = if (isOwned) colors.owned else colors.notOwned,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ),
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
        CategoryIcon(ingredient.category, Modifier.size(IngredientTileSize.Icon))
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
      }
      Column {
        Text(text = ingredient.name, style = IngredientNameStyle)
        Text(text = category, style = IngredientCategoryStyle, color = LocalNeutralColors.current.categoryText)
      }
    }
  }
}

/** A pill filled with the field color, with no outline or underline. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
  val fill = LocalNeutralColors.current.field
  val ink = MaterialTheme.colorScheme.onSurface
  TextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = Modifier.fillMaxWidth().heightIn(min = SearchFieldHeight),
    placeholder = { Text(stringResource(R.string.ingredient_search_placeholder)) },
    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
    singleLine = true,
    shape = CircleShape,
    colors =
    TextFieldDefaults.colors(
      focusedContainerColor = fill,
      unfocusedContainerColor = fill,
      focusedLeadingIconColor = ink,
      unfocusedLeadingIconColor = ink,
      focusedIndicatorColor = Color.Transparent,
      unfocusedIndicatorColor = Color.Transparent,
    ),
  )
}

/** Search, category and ownership controls above the grid, or the message when nothing shows. */
@Composable
private fun IngredientsLoaded(
  state: IngredientsScreen.State.Loaded,
  gridState: LazyGridState,
  modifier: Modifier = Modifier,
) {
  val send: (IngredientsScreen.Event) -> Unit = state.eventSink
  val narrowing = stringResource(R.string.ingredient_narrowing, state.ingredients.size, state.total)
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val headerMax = maxHeight * 0.4f
    Column(modifier = Modifier.fillMaxSize()) {
      // PAN-009: at large text the controls must not push the list out of reach. The header is capped at
      // 40% of the height available and scrolls inside that cap; the chips scroll sideways in one row
      // so they stay a single line. It stays above the grid, not in it, so the hinge (PAN-038) still
      // splits only the list.
      Column(
        Modifier.heightIn(max = headerMax)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SearchField(state.criteria.query, onQueryChange = { send(IngredientsScreen.Event.QueryChanged(it)) })
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          InkFilterChip(
            selected = state.criteria.ownedOnly,
            onClick = { send(IngredientsScreen.Event.OwnedOnlyChanged(!state.criteria.ownedOnly)) },
            label = stringResource(R.string.ingredient_owned_only_label),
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
                selected = category in state.criteria.categories,
                onClick = { send(IngredientsScreen.Event.CategoryToggled(category)) },
                label = category.displayName(),
              )
            }
          }
        }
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
      when (state.emptiness) {
        IngredientsScreen.Emptiness.BAR_IS_EMPTY ->
          IngredientsNothingVisible(
            title = R.string.ingredients_bar_empty_title,
            body = R.string.ingredients_bar_empty_body,
            announcement = R.string.ingredients_bar_empty_announcement,
            onClear = { send(IngredientsScreen.Event.ClearFilters) },
          )

        IngredientsScreen.Emptiness.NO_MATCHES ->
          IngredientsNothingVisible(
            title = R.string.ingredients_no_matches_title,
            body = R.string.ingredients_no_matches_body,
            announcement = R.string.ingredients_no_matches_announcement,
            onClear = { send(IngredientsScreen.Event.ClearFilters) },
          )

        null ->
          IngredientGrid(
            ingredients = state.ingredients,
            owned = state.owned,
            onToggle = { send(IngredientsScreen.Event.ToggleOwned(it)) },
            gridState = gridState,
          )
      }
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
