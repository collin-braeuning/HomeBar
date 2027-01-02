package com.homebar.catalog

import android.util.Log
import com.homebar.drawing.DrawingsFailure

/** A store operation that can fail. A closed set, part of a report's name. */
enum class StoreOperation(val wire: String) {
  OPEN("open"),
  READ("read"),
  OBSERVE("observe"),
  WRITE("write"),
}

/** Reporting channel for catalog problems. Constructor-injected so tests can substitute it. */
interface Diagnostics {
  fun recipeSkipped(record: SkipRecord)

  fun ingredientSkipped(record: IngredientSkipRecord)

  fun catalogFailed(failure: CatalogFailure)

  /** A loaded recipe's line held more alternatives than are read, and lost the rest (CAT-075). */
  fun alternativesDropped(record: DroppedAlternativesRecord) {}

  /**
   * The drawings file could not be read, so no drink is drawn (DRW-009). Apart from [catalogFailed],
   * because every recipe still shows.
   */
  fun drawingsFailed(failure: DrawingsFailure) {}

  /**
   * Pantry records naming an ingredient the catalog no longer has (PAN-049). The first channel that
   * reports on user data, so it carries nothing identifying: not an id, and in production not even
   * the count (PAN-059).
   */
  fun orphanedPantry(count: Int) {}

  /**
   * The pantry store failed (PAN-059 to PAN-064). [errorType] is the exception's class name. Nothing
   * else: no message (it can carry a path or an id) and no ingredient.
   */
  fun pantryFailed(operation: StoreOperation, errorType: String) {}

  /**
   * The recipe preferences store failed. [errorType] is the exception's class name. Nothing else: never a recipe id or name, the
   * unit, a count of favorites or the error's message.
   */
  fun recipePreferencesFailed(operation: StoreOperation, errorType: String) {}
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

  override fun catalogFailed(failure: CatalogFailure) {
    val version = (failure as? CatalogFailure.UnknownVersion)?.let { " ${it.version}" }.orEmpty()
    Log.e(TAG, "Catalog failed to load: ${failure.code}$version")
  }

  override fun alternativesDropped(record: DroppedAlternativesRecord) {
    // The id is not written, as for a skip (SHL-040).
    Log.e(TAG, "Alternatives dropped at recipe index ${record.index}: ${record.field} had ${record.count}")
  }

  override fun drawingsFailed(failure: DrawingsFailure) {
    Log.e(TAG, "Drawings failed to load: ${failure.reason}")
  }

  override fun orphanedPantry(count: Int) {
    // Redacted: that a person owns something the catalog lacks is their data. The event is
    // logged; the value is not.
    Log.w(TAG, "Pantry holds records for unknown ingredients")
  }

  override fun pantryFailed(operation: StoreOperation, errorType: String) {
    Log.e(TAG, "Pantry store failed: ${operation.wire} ($errorType)")
  }

  override fun recipePreferencesFailed(operation: StoreOperation, errorType: String) {
    Log.e(TAG, "Recipe preferences store failed: ${operation.wire} ($errorType)")
  }

  private companion object {
    const val TAG = "HomeBarCatalog"
  }
}
