package com.homebar.ingredients

import com.homebar.catalog.Look
import java.text.Normalizer
import java.util.Locale

/**
 * One thing that goes in a drink, named once for the whole app. Its wire format is CAT-028 to
 * CAT-030, CAT-071, CAT-074 and CAT-076 in specs/areas/catalog-format.md. [color] is `0xRRGGBB`.
 */
data class Ingredient(
  val id: String,
  val name: String,
  val category: IngredientCategory,
  val color: Int = Look.DEFAULT.color,
  /** Whether everybody has it, so it is never missing and never listed to own (CAT-074). */
  val alwaysOwned: Boolean = false,
  /** The name of the [Liquor] it is, if it is one (CAT-076). */
  val liquor: String? = null,
)

/** A broad kind of spirit, such as Whiskey (CAT-076). [color] is `0xRRGGBB`. */
data class Liquor(val name: String, val color: Int = Look.DEFAULT.color)

/** The ids of the ingredients everybody has (CAT-074). */
fun List<Ingredient>.alwaysOwnedIds(): Set<String> = filter { it.alwaysOwned }.mapTo(HashSet()) { it.id }

/**
 * The closed set of eight categories. Adding a ninth is a format change, not a data change.
 *
 * [fromWire] returns null for anything outside the set. It never defaults to [OTHER]: an
 * unknown value is a malformed entry and the decoder skips it, because silently filing a typo
 * under "other" would hide an authoring mistake and put the ingredient in the wrong filter.
 */
enum class IngredientCategory(val wire: String) {
  SPIRIT("spirit"),
  LIQUEUR("liqueur"),
  MIXER("mixer"),
  JUICE("juice"),
  SYRUP("syrup"),
  BITTERS("bitters"),
  GARNISH("garnish"),
  OTHER("other"),
  ;

  companion object {
    fun fromWire(value: String): IngredientCategory? = entries.firstOrNull { it.wire == value }
  }
}

/**
 * The name normalisation of PAN-022: trim, NFD, strip U+0300-U+036F, expand eszett,
 * lowercase under the root locale. Used here for the duplicate-name rule; the filter will reuse
 * it so the two can never disagree about whether two names are the same.
 */
fun normalizeIngredientName(raw: String): String {
  val trimmed = raw.trim { it.isWhitespace() }
  val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
  val stripped = decomposed.filter { it !in '\u0300'..'\u036F' }
  return stripped.replace("ß", "ss").replace("ẞ", "ss").lowercase(Locale.ROOT)
}
