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
 * (unitContractVersion 1). Pure and on [Int] only: no locale, no floating point, no formatter, so
 * both platforms produce the same string. The shared fixture
 * `specs/contracts/fixtures/units/unit-cases.json` is its executable specification.
 *
 * `base` is the recipe's smallest volume, from [base]; only [DisplayUnit.PARTS] reads it.
 */
object MeasureFormatter {
  /** Whether any line can be converted; with none, every unit renders the same. */
  fun hasVolume(lines: List<RecipeIngredientLine>): Boolean = base(lines) != null

  /** The smallest volume amount among [lines], optional lines included; `null` with no volume. */
  fun base(lines: List<RecipeIngredientLine>): Int? =
    lines.filter { it.unit == LineUnit.ML }.mapNotNull { it.amount }.minOrNull()

  /** The displayed measure, or `null` for a line with none. */
  fun text(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?): String? {
    val amount = line.amount ?: return null
    return when (line.unit) {
      null -> "$amount"

      LineUnit.DASH -> if (amount == 1) "1 dash" else "$amount dashes"

      LineUnit.ML ->
        when (unit) {
          DisplayUnit.ML -> "$amount ml"
          DisplayUnit.OZ -> ounces(quarterOunces(amount))
          DisplayUnit.PARTS -> parts(halfParts(amount, base))
        }
    }
  }

  /** What assistive technology reads in place of [text]: no glyphs or abbreviations. */
  fun spoken(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?): String? {
    val amount = line.amount ?: return null
    if (line.unit != LineUnit.ML) return text(line, unit, base)
    return when (unit) {
      DisplayUnit.ML -> if (amount == 1) "1 milliliter" else "$amount milliliters"
      DisplayUnit.OZ -> spokenOunces(quarterOunces(amount))
      DisplayUnit.PARTS -> spokenParts(halfParts(amount, base))
    }
  }

  /** Round half up of `amount * 4 / 30`, never below one quarter ounce. */
  private fun quarterOunces(amount: Int): Int = maxOf(1, (amount * 8 + 30) / 60)

  /** Round half up of `amount * 2 / base`. */
  private fun halfParts(amount: Int, base: Int?): Int {
    val smallest = requireNotNull(base) { "parts need the recipe's base" }
    return (amount * 4 + smallest) / (2 * smallest)
  }

  private fun ounces(quarters: Int): String {
    val whole = quarters / 4
    val fraction = listOf("", "\u00BC", "\u00BD", "\u00BE")[quarters % 4]
    return (if (whole > 0) "$whole" else "") + fraction + " oz"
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
