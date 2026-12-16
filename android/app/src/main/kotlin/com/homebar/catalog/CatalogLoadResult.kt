package com.homebar.catalog

/**
 * Outcome of loading the catalog. Skips are returned as data; the decoder never logs
 * (research R2) — the presenter reports them through [Diagnostics].
 */
sealed interface CatalogLoadResult {

  /**
   * The catalog document was readable and its version known. [recipes] may be empty, which is
   * the empty state (FR-006), not an error. [skips] lists entries dropped under FR-019.
   */
  data class Loaded(val recipes: List<Recipe>, val skips: List<SkipRecord>) : CatalogLoadResult {
    val isEmpty: Boolean
      get() = recipes.isEmpty()
  }

  /** Catalog-level failure (FR-007, FR-017). [reason] is for diagnostics only. */
  data class Failed(val reason: String) : CatalogLoadResult
}
