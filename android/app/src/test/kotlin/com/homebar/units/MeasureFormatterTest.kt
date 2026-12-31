package com.homebar.units

import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.LineChoice
import com.homebar.catalog.LineUnit
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.catalog.asOnCard
import com.homebar.catalog.displayText
import com.homebar.catalog.spokenText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

  @Test fun `quantity-volumes-oz-2`() = assertCase("quantity-volumes-oz-2")

  @Test fun `quantity-shown-quarter-times-4`() = assertCase("quantity-shown-quarter-times-4")

  @Test fun `quantity-oz-minimum-times-4`() = assertCase("quantity-oz-minimum-times-4")

  @Test fun `quantity-volumes-parts-2`() = assertCase("quantity-volumes-parts-2")

  @Test fun `quantity-half-part-times-3`() = assertCase("quantity-half-part-times-3")

  @Test fun `quantity-single-line-parts-2`() = assertCase("quantity-single-line-parts-2")

  @Test fun `quantity-ml-times-3`() = assertCase("quantity-ml-times-3")

  @Test fun `quantity-dash-and-count-2`() = assertCase("quantity-dash-and-count-2")

  @Test fun `quantity-no-amounts`() = assertCase("quantity-no-amounts")

  @Test fun `quantity-plural-preparation`() = assertCase("quantity-plural-preparation")

  @Test fun `quantity-plural-name`() = assertCase("quantity-plural-name")

  @Test fun `quantity-plural-y-and-es`() = assertCase("quantity-plural-y-and-es")

  @Test fun `quantity-no-plural-at-1`() = assertCase("quantity-no-plural-at-1")

  @Test fun `quantity-no-plural-when-written-plural`() = assertCase("quantity-no-plural-when-written-plural")

  @Test fun `quantity-half-ml-times-2`() = assertCase("quantity-half-ml-times-2")

  @Test fun `quantity-half-ml-times-3`() = assertCase("quantity-half-ml-times-3")

  @Test fun `quantity-spoon-half-times-3`() = assertCase("quantity-spoon-half-times-3")

  @Test fun `quantity-spoon-quarters-times-4`() = assertCase("quantity-spoon-quarters-times-4")

  @Test fun `quantity-drop-and-shot-2`() = assertCase("quantity-drop-and-shot-2")

  @Test fun `quantity-words-unchanged`() = assertCase("quantity-words-unchanged")

  @Test fun `count-above-1-plural-name`() = assertCase("count-above-1-plural-name")

  @Test fun `count-above-1-plural-name-times-2`() = assertCase("count-above-1-plural-name-times-2")

  @Test fun `count-above-1-plural-preparation`() = assertCase("count-above-1-plural-preparation")

  @Test fun `count-above-1-plural-preparation-times-2`() = assertCase("count-above-1-plural-preparation-times-2")

  @Test fun `count-above-1-ends-in-s`() = assertCase("count-above-1-ends-in-s")

  @Test fun `count-of-1-ends-in-s`() = assertCase("count-of-1-ends-in-s")

  @Test fun `grams-170`() = assertCase("grams-170")

  @Test fun `grams-170-times-3`() = assertCase("grams-170-times-3")

  @Test fun `gram-one`() = assertCase("gram-one")

  @Test fun `gram-one-times-3`() = assertCase("gram-one-times-3")

  @Test fun `grams-outside-base`() = assertCase("grams-outside-base")

  @Test
  fun `a line's choices are joined as the shared cases say (UNT-022)`() {
    for (case in choiceNames("joins")) {
      val names = case.getValue("names").jsonArray.map { it.jsonPrimitive.content }
      assertEquals(case.stringOrNull("id"), case.stringOrNull("text"), MeasureFormatter.choiceText(names))
    }
  }

  @Test
  fun `a line with choices reads as the shared cases say (UNT-023)`() {
    for (case in choiceNames("lines")) {
      val choices = case.getValue("names").jsonArray.map { it.jsonPrimitive.content }
      // Each name is its own id here.
      val line = decodeLine(case).copy(
        ingredientId = choices.first(),
        alternatives = choices.drop(1).map { LineChoice(it) },
      )
      val names = choices.associateWith { it }
      val quantity = case.getValue("quantity").jsonPrimitive.int
      val id = case.stringOrNull("id")
      assertEquals(id, case.stringOrNull("text"), line.displayText(names, DisplayUnit.OZ, null, quantity))
      assertEquals(id, case.stringOrNull("spoken"), line.spokenText(names, DisplayUnit.OZ, null, quantity))
      // A card names the first choice alone (REC-018).
      val card = line.asOnCard()
      assertEquals(id, case.stringOrNull("card"), card.displayText(names, DisplayUnit.OZ, null, quantity))
      assertEquals(id, case.stringOrNull("cardSpoken"), card.spokenText(names, DisplayUnit.OZ, null, quantity))
    }
  }

  private fun choiceNames(key: String): List<JsonObject> {
    val moduleDir = File(System.getProperty("user.dir") ?: error("user.dir is unset"))
    val file = File(moduleDir, "../../specs/contracts/fixtures/units/choice-names.json").canonicalFile
    return Json.parseToJsonElement(file.readText()).jsonObject.getValue(key).jsonArray.map { it.jsonObject }
  }

  @Test
  fun `every shipped line's number at 4 is four times its number at 1`() {
    val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    var measured = 0
    var unmeasured = 0
    for (recipe in shipped.recipes) {
      val base = MeasureFormatter.base(recipe.ingredients)
      for (line in recipe.ingredients) {
        for (unit in DisplayUnit.entries) {
          val one = MeasureFormatter.text(line, unit, base)
          val four = MeasureFormatter.text(line, unit, base, quantity = 4)
          val label = "${recipe.name}, ${unit.wire}: $one then $four"
          if (line.amountQuarters == null) {
            assertEquals(label, one, four)
            unmeasured++
          } else {
            assertEquals(label, 4 * hundredths(one), hundredths(four))
            measured++
          }
        }
      }
    }
    assertTrue("no measured line was checked", measured > 0)
    assertTrue("no unmeasured line was checked", unmeasured > 0)
  }

  /** The number that starts a measure, in hundredths: "1½ oz" is 150 and "22.5 ml" is 2250. */
  private fun hundredths(measure: String?): Int {
    val match = requireNotNull(Regex("^(\\d*)([\u00BC\u00BD\u00BE]?)(\\.5)?").find(measure.orEmpty()))
    val (whole, glyph, half) = match.destructured
    require(match.value.isNotEmpty()) { "no number in $measure" }
    val fraction =
      when (glyph) {
        "\u00BC" -> 25
        "\u00BD" -> 50
        "\u00BE" -> 75
        else -> if (half.isEmpty()) 0 else 50
      }
    return (whole.toIntOrNull() ?: 0) * 100 + fraction
  }

  private fun assertCase(id: String) {
    val case = cases.single { it.getValue("id").jsonPrimitive.content == id }
    val lines = case.getValue("lines").jsonArray.map { decodeLine(it.jsonObject) }
    val wire = case.getValue("unit").jsonPrimitive.content
    val unit = DisplayUnit.entries.single { it.wire == wire }
    val expected = case.getValue("expected").jsonObject
    val base = MeasureFormatter.base(lines)
    val quantity = case["quantity"]?.jsonPrimitive?.int ?: 1

    assertEquals(
      "$id: hasVolume",
      expected.getValue("hasVolume").jsonPrimitive.boolean,
      MeasureFormatter.hasVolume(lines),
    )
    assertEquals(
      "$id: hasAmount",
      expected.getValue("hasAmount").jsonPrimitive.boolean,
      MeasureFormatter.hasAmount(lines),
    )
    assertEquals(
      "$id: lines",
      expected.getValue("lines").jsonArray.map {
        it.jsonObject.stringOrNull("text") to it.jsonObject.stringOrNull("spoken")
      },
      lines.map {
        MeasureFormatter.text(it, unit, base, quantity) to MeasureFormatter.spoken(it, unit, base, quantity)
      },
    )

    val linePairs = case.getValue("lines").jsonArray.zip(expected.getValue("lines").jsonArray)
    linePairs.forEachIndexed { index, (input, output) ->
      val line = output.jsonObject.stringOrNull("line") ?: return@forEachIndexed
      val names = mapOf("a" to requireNotNull(input.jsonObject.stringOrNull("name")))
      assertEquals("$id: line", line, lines[index].displayText(names, unit, base, quantity))
      assertEquals(
        "$id: lineSpoken",
        output.jsonObject.stringOrNull("lineSpoken"),
        lines[index].spokenText(names, unit, base, quantity),
      )
    }
  }

  private fun decodeLine(line: JsonObject): RecipeIngredientLine {
    val wire = line.stringOrNull("unit")
    return RecipeIngredientLine(
      ingredientId = "a",
      amountQuarters = line["amount"]?.jsonPrimitive?.double?.let { (it * 4).toInt() },
      unit = wire?.let { w -> LineUnit.entries.single { it.wire == w } },
      preparation = line.stringOrNull("preparation"),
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
