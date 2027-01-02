package com.homebar.catalog

import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Liquor
import com.homebar.ingredients.alwaysOwnedIds

/**
 * Outcome of loading the catalog. Skips are returned as data; the decoder never logs
 * (SHL-039; why: 001 research R2) — [SharedCatalog] reports them through [Diagnostics].
 */
sealed interface CatalogLoadResult {

  /**
   * The catalog document was readable and its version known. [recipes] may be empty, which is
   * the empty state (CAT-010), not an error. [skips] lists recipes dropped under CAT-012;
   * [ingredientSkips] lists ingredients dropped under CAT-011, and
   * [droppedAlternatives] the lines cut short under CAT-075, each on a separate channel.
   */
  data class Loaded(
    val recipes: List<Recipe>,
    val skips: List<SkipRecord>,
    val ingredients: List<Ingredient>,
    val ingredientSkips: List<IngredientSkipRecord>,
    /** Lines of loaded recipes that lost alternatives past the limit (CAT-075). */
    val droppedAlternatives: List<DroppedAlternativesRecord> = emptyList(),
    /** In the document's order (CAT-076). */
    val liquors: List<Liquor> = emptyList(),
  ) : CatalogLoadResult {
    /** Canonical display names by id. Every line of every loaded recipe resolves here. */
    val ingredientNames: Map<String, String> by lazy { ingredients.associate { it.id to it.name } }

    val ingredientCategories: Map<String, IngredientCategory> by lazy { ingredients.associate { it.id to it.category } }

    val alwaysOwnedIds: Set<String> by lazy { ingredients.alwaysOwnedIds() }

    /** Each spirit's liquor (CAT-076). */
    val liquorOf: Map<String, String> by lazy {
      ingredients.mapNotNull { i -> i.liquor?.let { i.id to it } }.toMap()
    }
    val ingredientColors: Map<String, Int> by lazy { ingredients.associate { it.id to it.color } }

    val isEmpty: Boolean
      get() = recipes.isEmpty()
  }

  /** Catalog-level failure (CAT-009). [failure] is for diagnostics only. */
  data class Failed(val failure: CatalogFailure) : CatalogLoadResult
}

/**
 * Why the catalog could not be read, one of four causes (SHL-039). [code] is how the log and the
 * report name it. Nothing else from the file, and nothing from a parser's message, goes with it.
 */
sealed class CatalogFailure(val code: String) {
  /** The file is missing or can't be read. */
  data object Unreadable : CatalogFailure("unreadable")

  data object NotJson : CatalogFailure("not-json")

  /** Not an object, no whole-number `schemaVersion`, or no `ingredients` or `recipes` list. */
  data object Malformed : CatalogFailure("malformed")

  data class UnknownVersion(val version: Long) : CatalogFailure("unknown-version")
}

/**
 * One line of a loaded recipe whose `alternatives` held more than the limit (CAT-075). [index] and
 * [recipeId] are as a skip's, [field] is the list's path and [count] is how many it held.
 */
data class DroppedAlternativesRecord(val index: Int, val recipeId: String, val field: String, val count: Int)
