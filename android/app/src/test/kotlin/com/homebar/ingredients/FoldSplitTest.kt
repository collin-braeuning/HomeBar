package com.homebar.ingredients

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * contracts/layout.md, "The fold decision": the unit suites assert that the decision follows the
 * reported fold bounds, not that pixels clear the hinge (which is gate 6's screenshots). iOS asserts
 * the same `fold-cases.json`, so a change to either platform's column rule fails on both.
 */
class FoldSplitTest {
  private val min = 280
  private val spacing = 12

  private val cases =
    Json.parseToJsonElement(File(com.homebar.catalog.FixtureLoader.fixturesDir, "fold-cases.json").readText())
      .jsonObject["cases"]!!.jsonArray

  @Test
  fun `every shared fold case yields the same columns and widths as iOS`() {
    assertEquals(8, cases.size)
    for (c in cases) {
      val o = c.jsonObject
      val name = o["name"]!!.jsonPrimitive.content
      val width = o["contentWidth"]!!.jsonPrimitive.int
      val fold = o["fold"]!!.jsonObject
      val plan =
        foldGridPlan(width, fold["minX"]!!.jsonPrimitive.int, fold["maxX"]!!.jsonPrimitive.int, min, spacing)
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
    val plan = foldGridPlan(700, 80, 100, min, spacing)!!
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
