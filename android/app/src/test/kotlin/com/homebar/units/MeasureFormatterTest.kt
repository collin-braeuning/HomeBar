package com.homebar.units

import com.homebar.catalog.LineUnit
import com.homebar.catalog.RecipeIngredientLine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * Runs every case of the shared unit fixture (constitution Principle V). One test per case id,
 * named with the id, so `scripts/verify-unit-coverage.py` and the test report both show it.
 * The fixture is read from `specs/` directly; there is no copy to drift.
 */
class MeasureFormatterTest {

  @Test fun `ml-matches-v2-strings`() = assertCase("ml-matches-v2-strings")

  @Test fun `daiquiri-oz`() = assertCase("daiquiri-oz")

  @Test fun `daiquiri-parts`() = assertCase("daiquiri-parts")

  @Test fun `oz-minimum-quarter`() = assertCase("oz-minimum-quarter")

  @Test fun `oz-whole-and-fraction`() = assertCase("oz-whole-and-fraction")

  @Test fun `single-volume-line`() = assertCase("single-volume-line")

  @Test fun `no-volume-lines`() = assertCase("no-volume-lines")

  @Test fun `optional-volume-line-counts-for-base`() = assertCase("optional-volume-line-counts-for-base")

  /** Rows of the contract's spoken table that no fixture case reaches. */
  @Test
  fun `singular and half-ounce spoken forms`() {
    fun spoken(amount: Int, unit: DisplayUnit) =
      MeasureFormatter.spoken(RecipeIngredientLine("a", amount, LineUnit.ML, null), unit, base = null)
    assertEquals("1 milliliter", spoken(1, DisplayUnit.ML))
    assertEquals("half an ounce", spoken(15, DisplayUnit.OZ))
    assertEquals("1 ounce", spoken(30, DisplayUnit.OZ))
  }

  private fun assertCase(id: String) {
    val case = cases.single { it.getValue("id").jsonPrimitive.content == id }
    val lines = case.getValue("lines").jsonArray.map { decodeLine(it.jsonObject) }
    val wire = case.getValue("unit").jsonPrimitive.content
    val unit = DisplayUnit.entries.single { it.wire == wire }
    val expected = case.getValue("expected").jsonObject
    val base = MeasureFormatter.base(lines)

    assertEquals(
      "$id: hasVolume",
      expected.getValue("hasVolume").jsonPrimitive.boolean,
      MeasureFormatter.hasVolume(lines),
    )
    assertEquals(
      "$id: lines",
      expected.getValue("lines").jsonArray.map {
        it.jsonObject.stringOrNull("text") to it.jsonObject.stringOrNull("spoken")
      },
      lines.map { MeasureFormatter.text(it, unit, base) to MeasureFormatter.spoken(it, unit, base) },
    )
  }

  private fun decodeLine(line: JsonObject): RecipeIngredientLine {
    val wire = line.stringOrNull("unit")
    return RecipeIngredientLine(
      ingredientId = "a",
      amount = line["amount"]?.jsonPrimitive?.int,
      unit = wire?.let { w -> LineUnit.entries.single { it.wire == w } },
      preparation = null,
    )
  }

  private fun JsonObject.stringOrNull(key: String): String? =
    get(key)?.takeUnless { it == JsonNull }?.jsonPrimitive?.content

  private companion object {
    // Gradle runs unit tests from the module directory (android/app), as FixtureLoader notes.
    val cases: List<JsonObject> by lazy {
      val moduleDir = File(System.getProperty("user.dir") ?: error("user.dir is unset"))
      val file = File(moduleDir, "../../specs/contracts/fixtures/units/unit-cases.json").canonicalFile
      Json.parseToJsonElement(file.readText()).jsonObject.getValue("cases").jsonArray.map { it.jsonObject }
    }
  }
}
