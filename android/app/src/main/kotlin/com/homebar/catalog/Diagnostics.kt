package com.homebar.catalog

import android.util.Log

/** Reporting channel for catalog problems. Constructor-injected so tests can substitute it. */
interface Diagnostics {
  fun recipeSkipped(record: SkipRecord)

  fun ingredientSkipped(record: IngredientSkipRecord)

  fun catalogFailed(reason: String)

  /**
   * Pantry records naming an ingredient the catalog no longer has (FR-018). The first channel that
   * reports on user data, so it carries nothing identifying: not an id, and in production not even
   * the count (contracts/pantry.md, "Diagnostics").
   */
  fun orphanedPantry(count: Int) {}
}

/** Production implementation backed by [Log]. */
class LogDiagnostics : Diagnostics {
  override fun recipeSkipped(record: SkipRecord) {
    Log.w(
      TAG,
      "Skipped recipe at index ${record.index} (id=${record.recipeId}): " +
        "${record.field.joinToString(",")} - ${record.reason}",
    )
  }

  override fun ingredientSkipped(record: IngredientSkipRecord) {
    Log.w(
      TAG,
      "Skipped ingredient at index ${record.index} (id=${record.ingredientId}): " +
        "${record.field.joinToString(",")} - ${record.reason}",
    )
  }

  override fun catalogFailed(reason: String) {
    Log.e(TAG, "Catalog failed to load: $reason")
  }

  override fun orphanedPantry(count: Int) {
    // Redacted: that a person owns something the catalog lacks is their data. The event is
    // logged; the value is not.
    Log.w(TAG, "Pantry holds records for unknown ingredients")
  }

  private companion object {
    const val TAG = "HomeBarCatalog"
  }
}
