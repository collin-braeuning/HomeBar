package com.homebar.ingredients

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * contracts/layout.md: the unit suites assert that the decision follows the reported fold
 * bounds, not that pixels clear the hinge (which is gate 6's screenshots).
 */
class FoldSplitTest {

  // A 2000px-wide window, grid filling it, 40px padding each side.
  private fun split(foldLeft: Int, foldRight: Int) =
    foldSplit(gridLeft = 0, gridWidth = 2000, padding = 40, foldLeft = foldLeft, foldRight = foldRight)

  @Test
  fun `a centred fold gives two equal columns and a gutter the width of the fold`() {
    assertEquals(FoldSplit(leftColumn = 900, gutter = 120), split(940, 1060))
  }

  @Test
  fun `an asymmetric fold gives unequal columns, not a centred split`() {
    val s = split(foldLeft = 600, foldRight = 680)!!
    assertEquals(560, s.leftColumn)
    assertEquals(80, s.gutter)
    // Centred assumption would have produced (2000 - 80) / 2 - 40 = 920.
    assertNotEquals(920, s.leftColumn)
  }

  @Test
  fun `the column follows the grid's own origin, as when a rail sits beside it`() {
    val s = foldSplit(gridLeft = 200, gridWidth = 1800, padding = 40, foldLeft = 1000, foldRight = 1080)!!
    assertEquals(760, s.leftColumn)
  }

  @Test
  fun `a fold with no room on one side yields no split`() {
    assertNull(split(foldLeft = 20, foldRight = 100))
    assertNull(split(foldLeft = 1900, foldRight = 1990))
  }

  @Test
  fun `an empty fold yields no split`() {
    assertNull(split(foldLeft = 1000, foldRight = 1000))
  }
}
