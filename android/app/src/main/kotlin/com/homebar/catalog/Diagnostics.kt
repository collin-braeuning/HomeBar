package com.homebar.catalog

import android.util.Log

/** Reporting channel for catalog problems. Constructor-injected so tests can substitute it. */
interface Diagnostics {
  fun recipeSkipped(record: SkipRecord)

  fun ingredientSkipped(record: IngredientSkipRecord)

  fun catalogFailed(reason: String)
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

  private companion object {
    const val TAG = "HomeBarCatalog"
  }
}
