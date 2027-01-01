package com.homebar.units

import com.homebar.catalog.LineUnit
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.catalog.WHOLE

/** The unit a recipe's volumes are shown in (UNT-001). */
enum class DisplayUnit(val wire: String) {
  ML("ml"),
  OZ("oz"),
  PARTS("parts"),
  ;

  companion object {
    /** What recipes show until a person chooses a unit (REC-042; why: 008 O11). */
    val DEFAULT = OZ
  }
}

/**
 * The measure text of a recipe line, implementing UNT-001 to UNT-026 in specs/areas/units.md
 * (unitContractVersion 5). Pure and on [Int] only: no locale, no floating point, no formatter, so
 * both platforms produce the same string. The shared fixture
 * `specs/contracts/fixtures/units/unit-cases.json` is its executable specification.
 *
 * `base` is the recipe's smallest volume, from [base]; only [DisplayUnit.PARTS] reads it.
 *
 * `quantity` is how many drinks, 1 or more. It multiplies the amount as shown (the rounded quarter
 * ounces or half parts), never `base`, and nothing is rounded again.
 */
object MeasureFormatter {
  /** Whether any line can be converted; with none, every unit renders the same. */
  fun hasVolume(lines: List<RecipeIngredientLine>): Boolean = base(lines) != null

  /** Whether any line has a number for a quantity to multiply. */
  fun hasAmount(lines: List<RecipeIngredientLine>): Boolean = lines.any { it.amountQuarters != null }

  /** A line's choices as words: "A", "A or B", "A, B or C" (UNT-022). */
  fun choiceText(names: List<String>): String =
    if (names.size < 2) names.joinToString() else names.dropLast(1).joinToString(", ") + " or " + names.last()

  /**
   * [text], the line's joined words, with its last word plural where UNT-023 asks: a count of more
   * than one drink written as 1, or a count written above 1 that does not end in "s".
   */
  fun pluralized(text: String, line: RecipeIngredientLine, quantity: Int): String {
    val quarters = line.amountQuarters
    if (line.unit != null || quarters == null) return text
    val applies = if (quarters > WHOLE) !text.endsWith("s", ignoreCase = true) else quantity > 1
    if (!applies) return text
    val last = text.substringAfterLast(' ')
    return text.dropLast(last.length) + plural(last)
  }

  /** The plural of an ASCII word: Cherry to Cherries, Peach to Peaches, cube to cubes. */
  fun plural(word: String): String {
    val lower = word.lowercase()
    return when {
      lower.length > 1 && lower.last() == 'y' && lower[lower.length - 2] !in "aeiou" -> word.dropLast(1) + "ies"
      listOf("s", "x", "z", "ch", "sh").any { lower.endsWith(it) } -> word + "es"
      else -> word + "s"
    }
  }

  /** The smallest volume among [lines], in quarter ml, optional lines included; `null` with no volume. */
  fun base(lines: List<RecipeIngredientLine>): Int? =
    lines.filter { it.unit?.converts == true }.mapNotNull { it.amountQuarters }.minOrNull()

  /** The displayed measure, or `null` for a line with none. */
  fun text(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?, quantity: Int = 1): String? {
    require(quantity >= 1) { "quantity must be 1 or more" }
    // These three are the only units without an amount (UNT-015).
    when (line.unit) {
      LineUnit.SPLASH -> return "A splash of"
      LineUnit.PINCH -> return "A pinch of"
      LineUnit.TOP -> return "Top with"
      else -> Unit
    }
    val quarters = line.amountQuarters ?: return null
    return when (line.unit) {
      null -> "${quarters * quantity / 4}"

      LineUnit.DASH, LineUnit.DROP, LineUnit.SHOT ->
        "${quarters * quantity / 4} " + noun(line.unit, plural = quarters * quantity > 4)

      LineUnit.BARSPOON, LineUnit.TEASPOON, LineUnit.TABLESPOON ->
        quarterGlyphs(quarters * quantity) + " " + noun(line.unit, plural = quarters * quantity > 4)

      LineUnit.GRAM -> "${quarters * quantity / 4} g"

      LineUnit.ML ->
        when (unit) {
          DisplayUnit.ML -> millilitres(halfMillilitres(quarters) * quantity)
          DisplayUnit.OZ -> quarterGlyphs(quarterOunces(quarters) * quantity) + " oz"
          DisplayUnit.PARTS -> parts(halfParts(quarters, base) * quantity)
        }

      LineUnit.SPLASH, LineUnit.PINCH, LineUnit.TOP -> error("returned above")
    }
  }

  /** What assistive technology reads in place of [text]: no glyphs or abbreviations. */
  fun spoken(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?, quantity: Int = 1): String? {
    require(quantity >= 1) { "quantity must be 1 or more" }
    val quarters = line.amountQuarters ?: return text(line, unit, base, quantity)
    return when (line.unit) {
      LineUnit.BARSPOON, LineUnit.TEASPOON, LineUnit.TABLESPOON -> spokenSpoons(quarters * quantity, line.unit)

      LineUnit.GRAM -> spokenGrams(quarters * quantity / 4)

      LineUnit.ML ->
        when (unit) {
          DisplayUnit.ML -> spokenMillilitres(halfMillilitres(quarters) * quantity)
          DisplayUnit.OZ -> spokenOunces(quarterOunces(quarters) * quantity)
          DisplayUnit.PARTS -> spokenParts(halfParts(quarters, base) * quantity)
        }

      else -> text(line, unit, base, quantity)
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

  private fun spokenGrams(grams: Int): String = if (grams == 1) "1 gram" else "$grams grams"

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
