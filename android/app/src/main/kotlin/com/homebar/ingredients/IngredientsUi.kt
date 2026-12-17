package com.homebar.ingredients

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import android.graphics.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.homebar.R
import com.homebar.theme.HomeBarTheme

/**
 * Renders any [IngredientsScreen.State]. The grid state is hoisted above the state switch so
 * the scroll position survives the brief Loading state, as the catalog's does (FR-009, FR-025).
 */
@Composable
fun Ingredients(state: IngredientsScreen.State, modifier: Modifier = Modifier) {
  val gridState = rememberLazyGridState()
  when (state) {
    IngredientsScreen.State.Loading -> IngredientsLoading(modifier)
    is IngredientsScreen.State.Loaded -> IngredientGrid(state.ingredients, gridState, modifier)
    IngredientsScreen.State.Empty -> IngredientsEmpty(modifier)
    IngredientsScreen.State.Error -> IngredientsError(modifier)
  }
}

/** contracts/layout.md: minimum cell width, shared with iOS. Asserted by IngredientGridColumnsTest. */
internal val INGREDIENT_GRID_MIN_CELL_WIDTH = 280.dp

/** contracts/layout.md: inter-cell spacing, shared with iOS. */
internal val INGREDIENT_GRID_SPACING = 12.dp

internal val ingredientGridCells = GridCells.Adaptive(minSize = INGREDIENT_GRID_MIN_CELL_WIDTH)

/**
 * FR-027: an adaptive grid, so the column count is a function of the width available and never
 * of device identity. A minimum cell width of 280dp gives one column on a phone and more on a
 * tablet or unfolded device. No detail pane (research R7, FR-030).
 *
 * With a fully occluding vertical fold the grid becomes two columns split at the fold's
 * reported bounds (contracts/layout.md): the gutter is the fold's width and the two columns
 * take whatever lies either side of it, so an asymmetric fold is honoured as reported.
 */
@Composable
private fun IngredientGrid(
  ingredients: List<Ingredient>,
  gridState: LazyGridState,
  modifier: Modifier = Modifier,
) {
  val fold = rememberFoldBounds()
  val density = LocalDensity.current
  val padding = 16.dp
  var origin by remember { mutableStateOf(IntOffset.Zero) }
  var width by remember { mutableStateOf(0) }
  val split =
    fold?.let {
      foldSplit(
        gridLeft = origin.x,
        gridWidth = width,
        padding = with(density) { padding.roundToPx() },
        foldLeft = it.left,
        foldRight = it.right,
      )
    }
  LazyVerticalGrid(
    columns = if (split == null) ingredientGridCells else FoldColumns(split.leftColumn),
    state = gridState,
    modifier =
      modifier.fillMaxSize().onGloballyPositioned {
        origin = it.positionInWindow().round()
        width = it.size.width
      },
    contentPadding = PaddingValues(padding),
    verticalArrangement = Arrangement.spacedBy(INGREDIENT_GRID_SPACING),
    horizontalArrangement = Arrangement.spacedBy(with(density) { (split?.gutter ?: INGREDIENT_GRID_SPACING.roundToPx()).toDp() }),
  ) {
    items(ingredients, key = { it.id }) { IngredientRow(it) }
  }
}

/** Two columns: the first [leftColumn] px wide, the second taking the rest after the gutter. */
private class FoldColumns(private val leftColumn: Int) : GridCells {
  override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
    val left = leftColumn.coerceIn(0, availableSize)
    return listOf(left, (availableSize - spacing - left).coerceAtLeast(0))
  }
}

/** The decision a fold produces: the left column's width and the gutter, both in pixels. */
internal data class FoldSplit(val leftColumn: Int, val gutter: Int)

/**
 * Pure, so it can be asserted: given a grid at [gridLeft] with [gridWidth] and [padding] each
 * side, and a fold occupying [foldLeft]..[foldRight] in window coordinates, how wide is the left
 * column and how wide is the gutter. Nothing assumes the fold is centred. Null when the fold
 * does not leave room for a column on both sides, in which case the adaptive grid is used.
 */
internal fun foldSplit(
  gridLeft: Int,
  gridWidth: Int,
  padding: Int,
  foldLeft: Int,
  foldRight: Int,
): FoldSplit? {
  val contentLeft = gridLeft + padding
  val contentRight = gridLeft + gridWidth - padding
  val left = foldLeft - contentLeft
  val right = contentRight - foldRight
  if (foldRight <= foldLeft || left <= 0 || right <= 0) return null
  return FoldSplit(leftColumn = left, gutter = foldRight - foldLeft)
}

/**
 * FR-026: one accessibility element reading "<name>, <category>", not two nodes. The row is
 * not clickable in this phase (FR-030 reserves its one interaction for marking owned).
 * Nothing here fixes a height or caps lines, so the row grows with large text.
 */
@Composable
internal fun IngredientRow(ingredient: Ingredient, modifier: Modifier = Modifier) {
  val category = ingredient.category.displayName()
  val description = stringResource(R.string.ingredient_row_description, ingredient.name, category)
  Card(modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = ingredient.name,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = category,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

/**
 * Sentence-case display name. Presentation only: the wire values and the decoded model stay
 * lowercase (copy.md, Row copy).
 */
@Composable
internal fun IngredientCategory.displayName(): String =
  stringResource(
    when (this) {
      IngredientCategory.SPIRIT -> R.string.category_spirit
      IngredientCategory.LIQUEUR -> R.string.category_liqueur
      IngredientCategory.MIXER -> R.string.category_mixer
      IngredientCategory.JUICE -> R.string.category_juice
      IngredientCategory.SYRUP -> R.string.category_syrup
      IngredientCategory.BITTERS -> R.string.category_bitters
      IngredientCategory.GARNISH -> R.string.category_garnish
      IngredientCategory.OTHER -> R.string.category_other
    }
  )

/**
 * The bounds of a fully occluding vertical fold in the window, as reported, or null when there
 * is none. Reads Jetpack WindowManager's layout info, which is empty on a device with no fold.
 */
@Composable
private fun rememberFoldBounds(): Rect? {
  val context = LocalContext.current
  var feature by remember { mutableStateOf<FoldingFeature?>(null) }
  val activity = context.findActivity()
  if (activity != null) {
    LaunchedEffect(activity) {
      WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
        feature = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
      }
    }
  }
  return feature?.takeIf(FoldingFeature::splitsColumns)?.bounds
}

/** Only a fold content cannot render across, on the axis the column split uses (layout.md). */
internal fun FoldingFeature.splitsColumns(): Boolean =
  isSeparating &&
    occlusionType == FoldingFeature.OcclusionType.FULL &&
    orientation == FoldingFeature.Orientation.VERTICAL

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Preview(showBackground = true)
@Composable
private fun IngredientsPreview() {
  HomeBarTheme {
    Ingredients(
      IngredientsScreen.State.Loaded(
        listOf(
          Ingredient("1", "Gin", IngredientCategory.SPIRIT),
          Ingredient("2", "Lime juice", IngredientCategory.JUICE),
        )
      )
    )
  }
}
