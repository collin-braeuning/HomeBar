package com.homebar.reporting

import com.homebar.catalog.CatalogFailure
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.DroppedAlternativesRecord
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SkipRecord
import com.homebar.catalog.StoreOperation
import com.homebar.drawing.DrawingsFailure

/**
 * Every channel writes its line through [log], then sends its report. Orphaned pantry records are
 * logged and never sent. A skip's id and reason are left out of its report.
 */
class ReportingDiagnostics(private val log: Diagnostics, private val reporter: ErrorReporter) : Diagnostics {
  override fun recipeSkipped(record: SkipRecord) {
    log.recipeSkipped(record)
    send("recipe-skipped", "index" to record.index, "field" to record.field.joinToString(","))
  }

  override fun ingredientSkipped(record: IngredientSkipRecord) {
    log.ingredientSkipped(record)
    send("ingredient-skipped", "index" to record.index, "field" to record.field.joinToString(","))
  }

  override fun catalogFailed(failure: CatalogFailure) {
    log.catalogFailed(failure)
    val name = "catalog-failed.${failure.code}"
    if (failure is CatalogFailure.UnknownVersion) send(name, "version" to failure.version) else send(name)
  }

  override fun alternativesDropped(record: DroppedAlternativesRecord) {
    log.alternativesDropped(record)
    send("alternatives-dropped", "index" to record.index, "field" to record.field, "count" to record.count)
  }

  override fun drawingsFailed(failure: DrawingsFailure) {
    log.drawingsFailed(failure)
    send("drawings-failed.${failure.code}")
  }

  override fun orphanedPantry(count: Int) {
    log.orphanedPantry(count)
  }

  override fun pantryFailed(operation: StoreOperation, errorType: String) {
    log.pantryFailed(operation, errorType)
    send("pantry-store-failed.${operation.wire}", "error" to errorType)
  }

  override fun recipePreferencesFailed(operation: StoreOperation, errorType: String) {
    log.recipePreferencesFailed(operation, errorType)
    send("preferences-store-failed.${operation.wire}", "error" to errorType)
  }

  private fun send(name: String, vararg details: Pair<String, Any>) {
    reporter.send(ErrorReport(name, details.toMap()))
  }
}
