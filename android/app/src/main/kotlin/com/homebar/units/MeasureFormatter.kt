package com.homebar.units

import com.homebar.catalog.LineUnit
import com.homebar.catalog.RecipeIngredientLine

/** The unit a recipe's volumes are shown in (008 `contracts/units.md`). */
enum class DisplayUnit(val wire: String) {
  ML("ml"),
  OZ("oz"),
  PARTS("parts"),
  ;

  companion object {
    /** What recipes show until a person chooses a unit (008 FR-012, O11). */
    val DEFAULT = OZ
  }
}

/**
 * The measure text of a recipe line, implementing `specs/008-recipe-options/contracts/units.md`
 * (unitContractVersion 2). Pure and on [Int] only: no locale, no floating point, no formatter, so
 * both platforms produce the same string. The shared fixture
 * `specs/contracts/fixtures/units/unit-cases.json` is its executable specification.
 *
 * `base` is the recipe's smallest volume, from [base]; only [DisplayUnit.PARTS] reads it.
 */
object MeasureFormatter {
  /** Whether any line can be converted; with none, every unit renders the same. */
  fun hasVolume(lines: List<RecipeIngredientLine>): Boolean = base(lines) != null

  /** The smallest volume among [lines], in quarter ml, optional lines included; `null` with no volume. */
  fun base(lines: List<RecipeIngredientLine>): Int? =
    lines.filter { it.unit?.converts == true }.mapNotNull { it.amountQuarters }.minOrNull()

  /** The displayed measure, or `null` for a line with none. */
  fun text(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?): String? {
    // These three are the only units without an amount.
    when (line.unit) {
      LineUnit.SPLASH -> return "A splash of"
      LineUnit.PINCH -> return "A pinch of"
      LineUnit.TOP -> return "Top with"
      else -> Unit
    }
    val quarters = line.amountQuarters ?: return null
    return when (line.unit) {
      null -> "${quarters / 4}"

      LineUnit.DASH, LineUnit.DROP, LineUnit.SHOT -> "${quarters / 4} " + noun(line.unit, plural = quarters > 4)

      LineUnit.BARSPOON, LineUnit.TEASPOON, LineUnit.TABLESPOON ->
        quarterGlyphs(quarters) + " " + noun(line.unit, plural = quarters > 4)

      LineUnit.ML ->
        when (unit) {
          DisplayUnit.ML -> millilitres(halfMillilitres(quarters))
          DisplayUnit.OZ -> quarterGlyphs(quarterOunces(quarters)) + " oz"
          DisplayUnit.PARTS -> parts(halfParts(quarters, base))
        }

      LineUnit.SPLASH, LineUnit.PINCH, LineUnit.TOP -> error("returned above")
    }
  }

  /** What assistive technology reads in place of [text]: no glyphs or abbreviations. */
  fun spoken(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?): String? {
    val quarters = line.amountQuarters ?: return text(line, unit, base)
    return when (line.unit) {
      LineUnit.BARSPOON, LineUnit.TEASPOON, LineUnit.TABLESPOON -> spokenSpoons(quarters, line.unit)

      LineUnit.ML ->
        when (unit) {
          DisplayUnit.ML -> spokenMillilitres(halfMillilitres(quarters))
          DisplayUnit.OZ -> spokenOunces(quarterOunces(quarters))
          DisplayUnit.PARTS -> spokenParts(halfParts(quarters, base))
        }

      else -> text(line, unit, base)
    }
  }

  /** An `ml` amount is a multiple of 0.5, so its quarters are even. */
  private fun halfMillilitres(quarters: Int): Int = quarters / 2

  /** Round half up of `amount * 4 / 30`, never below one quarter ounce. */
  private fun quarterOunces(quarters: Int): Int = maxOf(1, (halfMillilitres(quarters) * 4 + 30) / 60)

  /** Round half up of `amount * 2 / base`. */
  private fun halfParts(quarters: Int, base: Int?): Int {
    val base2 = halfMillilitres(requireNotNull(base) { "parts need the recipe's base" })
    return (halfMillilitres(quarters) * 4 + base2) / (2 * base2)
  }

  private fun noun(unit: LineUnit, plural: Boolean): String = when {
    !plural -> unit.wire
    unit == LineUnit.DASH -> "dashes"
    else -> unit.wire + "s"
  }

  private fun millilitres(halves: Int): String = "${halves / 2}" + (if (halves % 2 == 1) ".5" else "") + " ml"

  private fun spokenMillilitres(halves: Int): String {
    val whole = halves / 2
    return when {
      halves % 2 == 0 -> if (whole == 1) "1 milliliter" else "$whole milliliters"
      whole == 0 -> "half a milliliter"
      else -> "$whole and a half milliliters"
    }
  }

  /** `1½`, `¾`, `2`: the whole number, then a quarter fraction with no space. */
  private fun quarterGlyphs(quarters: Int): String {
    val whole = quarters / 4
    val fraction = listOf("", "\u00BC", "\u00BD", "\u00BE")[quarters % 4]
    return (if (whole > 0) "$whole" else "") + fraction
  }

  private fun spokenSpoons(quarters: Int, unit: LineUnit): String {
    val whole = quarters / 4
    val fraction = quarters % 4
    return when {
      whole == 0 -> listOf("a quarter of a ", "half a ", "three quarters of a ")[fraction - 1] + unit.wire

      fraction == 0 -> "$whole " + noun(unit, plural = whole > 1)

      else ->
        "$whole and " + listOf("a quarter", "a half", "three quarters")[fraction - 1] + " " + noun(unit, plural = true)
    }
  }

  private fun spokenOunces(quarters: Int): String {
    val whole = quarters / 4
    val fraction = quarters % 4
    return when {
      whole == 0 -> listOf("a quarter of an ounce", "half an ounce", "three quarters of an ounce")[fraction - 1]
      fraction == 0 -> if (whole == 1) "1 ounce" else "$whole ounces"
      else -> "$whole and " + listOf("a quarter", "a half", "three quarters")[fraction - 1] + " ounces"
    }
  }

  private fun parts(halves: Int): String =
    "${halves / 2}" + (if (halves % 2 == 1) "\u00BD" else "") + if (halves == 2) " part" else " parts"

  private fun spokenParts(halves: Int): String =
    if (halves % 2 == 1) "${halves / 2} and a half parts" else parts(halves)
}
