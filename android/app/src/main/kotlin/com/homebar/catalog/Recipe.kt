package com.homebar.catalog

import java.time.Instant

/** One cocktail. Shape and rules follow `data-model.md`; wire format is `recipes.schema.json`. */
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
)

/** Where a recipe comes from (009 `catalog-format-v4.md`). Each part is shown as written. */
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
 * own; it is resolved through the catalog's ingredients (FR-006). An amount with no unit is a
 * count; no amount means no measure. An absent measure or [preparation] must render as absent.
 */
data class RecipeIngredientLine(
  val ingredientId: String,
  val amount: Int?,
  val unit: LineUnit?,
  val preparation: String?,
  val optional: Boolean = false,
)

/** The units a line's amount can be written in (008 `catalog-format-v3.md`). */
enum class LineUnit(val wire: String) {
  ML("ml"),
  DASH("dash"),
}

/**
 * Records one catalog entry that was skipped during decoding (FR-019, FR-020).
 *
 * [index] is always present so an entry too corrupt to yield an id is still accounted for.
 * [reason] is for diagnostics only and is never shown to a person.
 */
data class SkipRecord(val index: Int, val recipeId: String?, val field: List<String>, val reason: String)

/** As [SkipRecord], for an ingredient dropped during decoding (FR-023). */
data class IngredientSkipRecord(val index: Int, val ingredientId: String?, val field: List<String>, val reason: String)
