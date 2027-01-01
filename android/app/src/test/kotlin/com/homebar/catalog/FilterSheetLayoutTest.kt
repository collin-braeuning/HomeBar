package com.homebar.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The shared cases for the sheet's sides and columns (`filter-sheet-cases.json`). */
class FilterSheetLayoutTest {
  private fun JsonObject.number(key: String) = getValue(key).jsonPrimitive.float

  private fun JsonObject.side(key: String): SheetSide? {
    val value = get(key)
    return if (value == null ||
      value is JsonNull
    ) {
      null
    } else {
      SheetSide(value.jsonObject.number("x"), value.jsonObject.number("width"))
    }
  }

  @Test
  fun `the shared cases`() {
    val cases =
      Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "filter-sheet-cases.json").readText())
        .jsonObject.getValue("cases").jsonArray.map { it.jsonObject }
    assertTrue(cases.isNotEmpty())
    for (case in cases) {
      val expected = case.getValue("expected").jsonObject
      assertEquals(
        case.getValue("name").jsonPrimitive.content,
        FilterSheetLayout(
          expected.side("leading")!!,
          expected.side("trailing"),
          expected.getValue("liquorColumns").jsonPrimitive.int,
          expected.getValue("ingredientColumns").jsonPrimitive.int,
        ),
        filterSheetLayout(
          case.number("width"),
          case.side("hinge"),
          case.getValue("accessibility").jsonPrimitive.boolean,
        ),
      )
    }
  }
}
