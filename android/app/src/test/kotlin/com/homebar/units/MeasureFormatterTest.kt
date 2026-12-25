package com.homebar.units

import com.homebar.catalog.LineUnit
import com.homebar.catalog.RecipeIngredientLine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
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

  @Test fun `equal-parts-oz`() = assertCase("equal-parts-oz")

  @Test fun `equal-parts-parts`() = assertCase("equal-parts-parts")

  @Test fun `oz-half-and-whole`() = assertCase("oz-half-and-whole")

  @Test fun `parts-large-top-up-whole`() = assertCase("parts-large-top-up-whole")

  @Test fun `parts-large-top-up-half`() = assertCase("parts-large-top-up-half")

  @Test fun `non-volume-lines-unchanged-ml`() = assertCase("non-volume-lines-unchanged-ml")

  @Test fun `non-volume-lines-unchanged-oz`() = assertCase("non-volume-lines-unchanged-oz")

  @Test fun `non-volume-lines-unchanged-parts`() = assertCase("non-volume-lines-unchanged-parts")

  @Test fun `ml-half-22-5-ml`() = assertCase("ml-half-22-5-ml")

  @Test fun `ml-half-22-5-oz`() = assertCase("ml-half-22-5-oz")

  @Test fun `ml-half-22-5-parts`() = assertCase("ml-half-22-5-parts")

  @Test fun `ml-half-7-5-ml`() = assertCase("ml-half-7-5-ml")

  @Test fun `ml-half-7-5-oz`() = assertCase("ml-half-7-5-oz")

  @Test fun `ml-half-7-5-parts`() = assertCase("ml-half-7-5-parts")

  @Test fun `ml-half-52-5-base-22-5-ml`() = assertCase("ml-half-52-5-base-22-5-ml")

  @Test fun `ml-half-52-5-base-22-5-oz`() = assertCase("ml-half-52-5-base-22-5-oz")

  @Test fun `ml-half-52-5-base-22-5-parts`() = assertCase("ml-half-52-5-base-22-5-parts")

  @Test fun `ml-half-12-5-ml`() = assertCase("ml-half-12-5-ml")

  @Test fun `ml-half-12-5-oz`() = assertCase("ml-half-12-5-oz")

  @Test fun `ml-half-12-5-parts`() = assertCase("ml-half-12-5-parts")

  @Test fun `ml-half-only`() = assertCase("ml-half-only")

  @Test fun `drop-one`() = assertCase("drop-one")

  @Test fun `drop-six`() = assertCase("drop-six")

  @Test fun `barspoon-half`() = assertCase("barspoon-half")

  @Test fun `barspoon-quarter`() = assertCase("barspoon-quarter")

  @Test fun `barspoon-three-quarters`() = assertCase("barspoon-three-quarters")

  @Test fun `barspoon-one-and-a-half`() = assertCase("barspoon-one-and-a-half")

  @Test fun `teaspoon-two`() = assertCase("teaspoon-two")

  @Test fun `tablespoon-one`() = assertCase("tablespoon-one")

  @Test fun `shot-one`() = assertCase("shot-one")

  @Test fun `splash`() = assertCase("splash")

  @Test fun `pinch`() = assertCase("pinch")

  @Test fun `top`() = assertCase("top")

  @Test fun `iba-non-volume-unchanged-oz`() = assertCase("iba-non-volume-unchanged-oz")

  @Test fun `iba-non-volume-unchanged-parts`() = assertCase("iba-non-volume-unchanged-parts")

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
      amountQuarters = line["amount"]?.jsonPrimitive?.double?.let { (it * 4).toInt() },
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
