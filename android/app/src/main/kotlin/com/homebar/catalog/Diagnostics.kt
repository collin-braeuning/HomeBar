package com.homebar.catalog

import android.util.Log

/** Reporting channel for catalog problems. Constructor-injected so tests can substitute it. */
interface Diagnostics {
  fun recipeSkipped(record: SkipRecord)

  fun ingredientSkipped(record: IngredientSkipRecord)

  fun catalogFailed(reason: String)

  /** A loaded recipe's line held more alternatives than are read, and lost the rest (CAT-075). */
  fun alternativesDropped(record: DroppedAlternativesRecord) {}

  /**
   * The drawings file could not be read, so no drink is drawn (DRW-009). Apart from [catalogFailed],
   * because every recipe still shows.
   */
  fun drawingsFailed(reason: String) {}

  /**
   * Pantry records naming an ingredient the catalog no longer has (PAN-049). The first channel that
   * reports on user data, so it carries nothing identifying: not an id, and in production not even
   * the count (PAN-059).
   */
  fun orphanedPantry(count: Int) {}

  /**
   * The pantry store failed (PAN-059 to PAN-064). [operation] is one of
   * "open", "observe" or "write"; [errorType] is the exception's class name. Nothing else: no
   * message (it can carry a path or an id) and no ingredient.
   */
  fun pantryFailed(operation: String, errorType: String) {}

  /**
   * The recipe preferences store failed. [operation] is one of "open", "read", "observe" or
   * "write"; [errorType] is the exception's class name. Nothing else: never a recipe id or name, the
   * unit, a count of favorites or the error's message.
   */
  fun recipePreferencesFailed(operation: String, errorType: String) {}
}

/** Production implementation backed by [Log]. */
class LogDiagnostics : Diagnostics {
  override fun recipeSkipped(record: SkipRecord) {
    // The id and the reason are not written: Log has no way to redact them (SHL-040).
    Log.w(TAG, "Skipped recipe at index ${record.index}: ${record.field.joinToString(",")}")
  }

  override fun ingredientSkipped(record: IngredientSkipRecord) {
    // The id and the reason are not written: Log has no way to redact them (SHL-040).
    Log.w(TAG, "Skipped ingredient at index ${record.index}: ${record.field.joinToString(",")}")
  }

  override fun catalogFailed(reason: String) {
    Log.e(TAG, "Catalog failed to load: $reason")
  }

  override fun alternativesDropped(record: DroppedAlternativesRecord) {
    // The id is not written, as for a skip (SHL-040).
    Log.e(TAG, "Alternatives dropped at recipe index ${record.index}: ${record.field} had ${record.count}")
  }

  override fun drawingsFailed(reason: String) {
    Log.e(TAG, "Drawings failed to load: $reason")
  }

  override fun orphanedPantry(count: Int) {
    // Redacted: that a person owns something the catalog lacks is their data. The event is
    // logged; the value is not.
    Log.w(TAG, "Pantry holds records for unknown ingredients")
  }

  override fun pantryFailed(operation: String, errorType: String) {
    Log.e(TAG, "Pantry store failed: $operation ($errorType)")
  }

  override fun recipePreferencesFailed(operation: String, errorType: String) {
    Log.e(TAG, "Recipe preferences store failed: $operation ($errorType)")
  }

  private companion object {
    const val TAG = "HomeBarCatalog"
  }
}
