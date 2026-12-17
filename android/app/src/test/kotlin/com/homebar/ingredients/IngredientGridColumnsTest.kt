package com.homebar.ingredients

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * contracts/layout.md: the minimum cell width is 280 and both platforms agree on it. This calls
 * the production GridCells instance, so the count is Compose's own, not a reimplementation of
 * columns(width) = max(1, floor((width + 12) / (280 + 12))).
 */
class IngredientGridColumnsTest {

  // Density 1 makes pixels equal dp, so the contract's widths pass through unchanged.
  private val density = Density(1f)

  private fun columns(width: Int): Int =
    with(ingredientGridCells) {
      density.calculateCrossAxisCellSizes(width, with(density) { INGREDIENT_GRID_SPACING.roundToPx() })
    }.size

  @Test fun `400 gives 1 column`() = assertEquals(1, columns(400))

  @Test fun `600 gives 2 columns`() = assertEquals(2, columns(600))

  @Test fun `900 gives 3 columns`() = assertEquals(3, columns(900))

  @Test fun `1200 gives 4 columns`() = assertEquals(4, columns(1200))

  @Test fun `1333 gives 4 columns`() = assertEquals(4, columns(1333))

  @Test fun `narrower than one cell still gives 1 column`() = assertEquals(1, columns(200))
}
