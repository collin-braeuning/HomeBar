package com.homebar.catalog

import com.homebar.ingredients.Ingredient

/**
 * Outcome of loading the catalog. Skips are returned as data; the decoder never logs
 * (research R2) — [SharedCatalog] reports them through [Diagnostics].
 */
sealed interface CatalogLoadResult {

  /**
   * The catalog document was readable and its version known. [recipes] may be empty, which is
   * the empty state (FR-006), not an error. [skips] lists recipes dropped under FR-019;
   * [ingredientSkips] lists ingredients dropped under FR-023, on a separate channel.
   */
  data class Loaded(
    val recipes: List<Recipe>,
    val skips: List<SkipRecord>,
    val ingredients: List<Ingredient>,
    val ingredientSkips: List<IngredientSkipRecord>,
  ) : CatalogLoadResult {
    /** Canonical display names by id. Every line of every loaded recipe resolves here. */
    val ingredientNames: Map<String, String> by lazy { ingredients.associate { it.id to it.name } }

    val isEmpty: Boolean
      get() = recipes.isEmpty()
  }

  /** Catalog-level failure (FR-007, FR-017). [reason] is for diagnostics only. */
  data class Failed(val reason: String) : CatalogLoadResult
}
