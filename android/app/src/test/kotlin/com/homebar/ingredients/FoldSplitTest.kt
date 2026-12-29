package com.homebar.ingredients

import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

/**
 * PAN-038 to PAN-043: the unit suites assert that the decision follows the
 * reported fold bounds, not that pixels clear the hinge (which is gate 6's screenshots). iOS asserts
 * the same `fold-cases.json`, so a change to either platform's column rule fails on both.
 */
class FoldSplitTest {
  private val spacing = 8

  /** At density 1 a pixel is a dp, so the fixture's widths pass through unchanged. */
  private fun plan(width: Int, minX: Int, maxX: Int, accessibilitySize: Boolean = false) =
    foldGridPlan(width, minX, maxX) { side -> foldSideColumnCount(side.dp, accessibilitySize) }

  private val cases =
    Json.parseToJsonElement(File(com.homebar.catalog.FixtureLoader.fixturesDir, "fold-cases.json").readText())
      .jsonObject["cases"]!!.jsonArray

  @Test
  fun `every shared fold case yields the same columns and widths as iOS`() {
    assertEquals(12, cases.size)
    for (c in cases) {
      val o = c.jsonObject
      val name = o["name"]!!.jsonPrimitive.content
      val width = o["contentWidth"]!!.jsonPrimitive.int
      val fold = o["fold"]!!.jsonObject
      val large = o["accessibilitySize"]?.jsonPrimitive?.boolean ?: false
      val plan = plan(width, fold["minX"]!!.jsonPrimitive.int, fold["maxX"]!!.jsonPrimitive.int, large)
      val expected = o["expected"]!!
      if (expected == JsonNull) {
        assertNull(name, plan)
        continue
      }
      val e = expected.jsonObject
      assertEquals(name, e["leftColumns"]!!.jsonPrimitive.int, plan!!.leftColumns)
      assertEquals(name, e["rightColumns"]!!.jsonPrimitive.int, plan.rightColumns)
      assertEquals(name, e["leftWidth"]!!.jsonPrimitive.int, plan.leftWidth)
      assertEquals(name, e["rightWidth"]!!.jsonPrimitive.int, plan.rightWidth)
      assertEquals(name, e["gutter"]!!.jsonPrimitive.int, plan.gutter)
      // The review's overflow: slot widths must sum to the content, exactly.
      assertEquals(name, width, plan.columns(spacing).sumOf { it.width })
    }
  }

  @Test
  fun `a zero-column side is folded into the gutter so the gutter stays over the hinge`() {
    val plan = plan(700, 80, 100)!!
    val columns = plan.columns(spacing)
    assertEquals(0, plan.leftColumns)
    assertEquals(100, columns.first().width) // 80 empty + 20 gutter, before the first real column
  }

  @Test
  fun `cells put a placeholder in every row's gutter column`() {
    val plan = FoldGridPlan(leftColumns = 2, rightColumns = 1, leftWidth = 600, rightWidth = 300, gutter = 20)
    val items = (1..5).map { Ingredient("$it", "n$it", IngredientCategory.SPIRIT) }
    assertEquals(listOf("1", "2", null, "3", "4", "5", null), foldCells(items, plan).map { it?.id })
  }
}
