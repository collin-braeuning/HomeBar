package com.homebar.catalog

import java.time.Instant

/**
 * One cocktail. Its shape, rules and wire format (catalog format 11) are CAT-032 to CAT-044,
 * CAT-061 to CAT-064, CAT-069, CAT-070, CAT-072 and CAT-073 in specs/areas/catalog-format.md.
 */
data class Recipe(
  val id: String,
  val name: String,
  val descriptor: String,
  /** Null means the catalog gives none. */
  val source: RecipeSource?,
  val ingredients: List<RecipeIngredientLine>,
  val steps: List<String>,
  val updatedAt: Instant,
  val deletedAt: Instant?,
  val ownerId: String?,
  /** How the drink is drawn; the default look when the catalog gives none (CAT-064). */
  val look: Look = Look.DEFAULT,
)

/** Where a recipe comes from (CAT-043). Each part is shown as written (CAT-024). */
data class RecipeSource(
  val name: String,
  val edition: String?,
  val collection: String?,
  /** A web address for the source, or null. It never changes the words shown or spoken. */
  val url: String? = null,
)

/** The line as shown: `Source: <name> (<edition>) · <collection>`, absent parts left out. */
fun RecipeSource.displayText(label: String): String = buildString {
  append(label).append(": ").append(name)
  if (edition != null) append(" (").append(edition).append(")")
  if (collection != null) append(" \u00B7 ").append(collection)
}

/** The line as read aloud: the same parts separated by commas, so no symbol is spoken. */
fun RecipeSource.spokenText(label: String): String = listOfNotNull(label, name, edition, collection).joinToString(", ")

/**
 * One line of a recipe: which ingredient, how much, in what form. The line has no name of its
 * own; it is resolved through the catalog's ingredients (CAT-035, UNT-022). An amount with no unit is a
 * count; no amount means no measure. An absent measure or [preparation] must render as absent.
 */
data class RecipeIngredientLine(
  val ingredientId: String,
  /** The amount in quarters (`amount × 4`), so fractions stay integers. */
  val amountQuarters: Int?,
  val unit: LineUnit?,
  val preparation: String?,
  val optional: Boolean = false,
  /** The bottle the source had in mind for [ingredientId] (CAT-073). */
  val brand: String? = null,
  /** What the line accepts besides [ingredientId], in order (CAT-072). */
  val alternatives: List<LineChoice> = emptyList(),
) {
  /** The line's own ingredient, then its alternatives (CAT-072). */
  val choices: List<LineChoice> get() = listOf(LineChoice(ingredientId, brand)) + alternatives

  companion object {
    /**
     * The most alternatives a line keeps (CAT-075): the reader drops the rest, and the custom cocktail
     * editor is to offer no more. `scripts/verify-references.py` fails when this differs from iOS's.
     */
    const val MAX_ALTERNATIVES = 2
  }
}

/** One ingredient a line accepts, with its brand, if it names one. */
data class LineChoice(val ingredientId: String, val brand: String? = null)

/**
 * The units a line can carry, with the combination table of CAT-038, which the decoder
 * and the formatter both ask.
 *
 * [quarterStep] is what `amount × 4` must be a multiple of, or null for a unit that takes no amount.
 */
enum class LineUnit(val wire: String, private val quarterStep: Int?, val converts: Boolean = false) {
  ML("ml", 2, converts = true),
  DASH("dash", WHOLE),
  DROP("drop", WHOLE),
  BARSPOON("barspoon", 1),
  TEASPOON("teaspoon", 1),
  TABLESPOON("tablespoon", 1),
  SHOT("shot", WHOLE),
  SPLASH("splash", null),
  PINCH("pinch", null),
  TOP("top", null),
  GRAM("g", WHOLE),
  ;

  val forbidsAmount: Boolean get() = quarterStep == null

  val requiresAmount: Boolean get() = !forbidsAmount

  val allowsFraction: Boolean get() = quarterStep != null && quarterStep < WHOLE

  /** Whether an amount of [quarters] is fine enough for this unit. */
  fun accepts(quarters: Int): Boolean = quarterStep != null && quarters % quarterStep == 0
}

/** One whole, in quarters. A count, which has no unit, takes whole amounts only. */
const val WHOLE = 4

/**
 * Records one catalog entry that was skipped during decoding (CAT-012, CAT-016).
 *
 * [index] is always present so an entry too corrupt to yield an id is still accounted for.
 * [reason] is for diagnostics only and is never shown to a person.
 */
data class SkipRecord(val index: Int, val recipeId: String?, val field: List<String>, val reason: String)

/** As [SkipRecord], for an ingredient dropped during decoding (CAT-011, CAT-017). */
data class IngredientSkipRecord(val index: Int, val ingredientId: String?, val field: List<String>, val reason: String)
