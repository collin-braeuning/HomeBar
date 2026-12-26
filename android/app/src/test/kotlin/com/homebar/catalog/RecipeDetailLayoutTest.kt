package com.homebar.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** 014 `detail-layout.md`: every shared case, which iOS asserts too. */
class RecipeDetailLayoutTest {

  private val fixture =
    Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "detail-layout-cases.json").readText()).jsonObject

  private fun JsonObject.number(key: String) = getValue(key).jsonPrimitive.float

  @Test
  fun `every shared case gives the same layout as iOS, and a split fills the content exactly`() {
    val cases = fixture.getValue("cases").jsonArray
    assertEquals(12, cases.size)
    val padding = fixture.number("padding")
    for (case in cases) {
      val o = case.jsonObject
      val name = o.getValue("name").jsonPrimitive.content
      val area = o.number("areaWidth")
      val fold = o.getValue("fold").takeUnless { it == JsonNull }?.jsonObject
      val expected = o.getValue("expected").jsonObject
      val layout =
        recipeDetailLayout(
          area,
          fold?.number("minX"),
          fold?.number("maxX"),
          o.getValue("hasSteps").jsonPrimitive.boolean,
          padding,
        )
      val wanted =
        when (expected.getValue("layout").jsonPrimitive.content) {
          "single" -> RecipeDetailLayout.Single

          "split" ->
            RecipeDetailLayout.Split(
              expected.number("leading"),
              expected.number("gutter"),
              expected.number("trailing"),
              expected.getValue("atHinge").jsonPrimitive.boolean,
            )

          else -> error("$name: unknown layout")
        }
      assertEquals(name, wanted, layout)
      if (layout is RecipeDetailLayout.Split) {
        val sum = layout.leading + layout.gutter + layout.trailing
        assertEquals("$name: sum", area - 2 * padding, sum, 0f)
      }
    }
  }
}
