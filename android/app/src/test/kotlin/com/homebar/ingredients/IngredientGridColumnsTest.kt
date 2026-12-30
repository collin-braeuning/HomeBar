package com.homebar.ingredients

import androidx.compose.ui.unit.dp
import com.homebar.catalog.FixtureLoader
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** PAN-065: the columns with no fold, from the cases in `fold-cases.json` that iOS asserts too. */
class IngredientGridColumnsTest {

  private val cases =
    Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "fold-cases.json").readText())
      .jsonObject.getValue("noFoldCases").jsonArray.map { it.jsonObject }

  @Test
  fun `every shared case with no fold yields its column count`() {
    assertEquals(18, cases.size)
    for (case in cases) {
      val name = case.getValue("name").jsonPrimitive.content
      val columns = ingredientColumnCount(
        case.getValue("contentWidth").jsonPrimitive.int.dp,
        case.getValue("accessibilitySize").jsonPrimitive.boolean,
      )
      assertEquals(name, case.getValue("columns").jsonPrimitive.int, columns)
    }
  }
}
