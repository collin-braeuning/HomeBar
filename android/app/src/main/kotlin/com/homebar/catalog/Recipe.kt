package com.homebar.catalog

import java.time.Instant

/** One cocktail. Shape and rules follow `data-model.md`; wire format is `recipes.schema.json`. */
data class Recipe(
  val id: String,
  val name: String,
  val descriptor: String,
  val ingredients: List<IngredientEntry>,
  val steps: List<String>,
  val updatedAt: Instant,
  val deletedAt: Instant?,
  val ownerId: String?,
)

/** One line of a recipe. A null [measure] means a garnish or rinse and must render as absent. */
data class IngredientEntry(val name: String, val measure: String?)

/**
 * Records one catalog entry that was skipped during decoding (FR-019, FR-020).
 *
 * [index] is always present so an entry too corrupt to yield an id is still accounted for.
 * [reason] is for diagnostics only and is never shown to a person.
 */
data class SkipRecord(
  val index: Int,
  val recipeId: String?,
  val field: String,
  val reason: String,
)
