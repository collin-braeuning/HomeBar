package com.homebar.catalog

import androidx.compose.ui.unit.dp
import com.homebar.ingredients.ingredientColumnCount

// The filter sheet's sides and columns (REC-090, REC-093, why: 015 research R6 and R7), in dp and in content
// coordinates. Pure, so both apps assert `filter-sheet-cases.json`.

/** A strip of the sheet's content from [x], [width] wide. */
internal data class SheetSide(val x: Float, val width: Float)

/** Favorites and Liquors are on [leading], Ingredients on [trailing], or all on [leading] alone. */
internal data class FilterSheetLayout(
  val leading: SheetSide,
  val trailing: SheetSide?,
  val liquorColumns: Int,
  val ingredientColumns: Int,
)

/** SHL-027: the narrowest side a hinge may leave. */
private const val MIN_HINGE_SIDE = 280f

private const val MIN_TWO_SIDES_WIDTH = 800f
private const val SIDE_GAP = 24f
private const val MIN_LIQUOR_WIDTH = 84f
internal const val SHEET_SPACING = 8f
private const val MAX_LIQUOR_COLUMNS = 5

internal fun filterSheetLayout(width: Float, hinge: SheetSide?, accessibilitySize: Boolean): FilterSheetLayout {
  val whole = SheetSide(0f, width)
  val crossing = hinge?.takeIf { it.x + it.width > 0 && it.x < width }
  val sides =
    if (crossing != null) {
      val left = SheetSide(0f, crossing.x)
      val right = SheetSide(crossing.x + crossing.width, width - crossing.x - crossing.width)
      when {
        left.width >= MIN_HINGE_SIDE && right.width >= MIN_HINGE_SIDE -> listOf(left, right)
        left.width >= right.width -> listOf(left)
        else -> listOf(right)
      }
    } else if (width >= MIN_TWO_SIDES_WIDTH) {
      val half = (width - SIDE_GAP) / 2
      listOf(SheetSide(0f, half), SheetSide(half + SIDE_GAP, half))
    } else {
      listOf(whole)
    }
  val ingredientColumns = ingredientColumnCount(sides.last().width.dp, accessibilitySize)
  val liquorColumns =
    if (accessibilitySize) {
      ingredientColumnCount(sides.first().width.dp, true)
    } else {
      ((sides.first().width + SHEET_SPACING) / (MIN_LIQUOR_WIDTH + SHEET_SPACING)).toInt()
        .coerceIn(1, MAX_LIQUOR_COLUMNS)
    }
  return FilterSheetLayout(sides.first(), sides.getOrNull(1), liquorColumns, ingredientColumns)
}
