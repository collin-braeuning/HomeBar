package com.homebar.catalog

import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.alwaysOwnedIds

/**
 * Outcome of loading the catalog. Skips are returned as data; the decoder never logs
 * (SHL-039; why: 001 research R2) — [SharedCatalog] reports them through [Diagnostics].
 */
sealed interface CatalogLoadResult {

  /**
   * The catalog document was readable and its version known. [recipes] may be empty, which is
   * the empty state (CAT-010), not an error. [skips] lists recipes dropped under CAT-012;
   * [ingredientSkips] lists ingredients dropped under CAT-011, on a separate channel.
   */
  data class Loaded(
    val recipes: List<Recipe>,
    val skips: List<SkipRecord>,
    val ingredients: List<Ingredient>,
    val ingredientSkips: List<IngredientSkipRecord>,
  ) : CatalogLoadResult {
    /** Canonical display names by id. Every line of every loaded recipe resolves here. */
    val ingredientNames: Map<String, String> by lazy { ingredients.associate { it.id to it.name } }

    val ingredientCategories: Map<String, IngredientCategory> by lazy { ingredients.associate { it.id to it.category } }

    val alwaysOwnedIds: Set<String> by lazy { ingredients.alwaysOwnedIds() }
    val ingredientColors: Map<String, Int> by lazy { ingredients.associate { it.id to it.color } }

    val isEmpty: Boolean
      get() = recipes.isEmpty()
  }

  /** Catalog-level failure (CAT-009). [reason] is for diagnostics only. */
  data class Failed(val reason: String) : CatalogLoadResult
}
