package com.homebar.catalog

import java.util.concurrent.CopyOnWriteArrayList

/** Records the catalog channels, and in [events] the order they were called in. */
internal class RecordingDiagnostics : Diagnostics {
  val skips = CopyOnWriteArrayList<SkipRecord>()
  val ingredientSkips = CopyOnWriteArrayList<IngredientSkipRecord>()
  val failures = CopyOnWriteArrayList<String>()
  val drawingsFailures = CopyOnWriteArrayList<String>()
  val events = CopyOnWriteArrayList<String>()

  override fun recipeSkipped(record: SkipRecord) {
    skips += record
    events += "recipe skip ${record.index}"
  }

  override fun ingredientSkipped(record: IngredientSkipRecord) {
    ingredientSkips += record
    events += "ingredient skip ${record.index}"
  }

  override fun catalogFailed(reason: String) {
    failures += reason
    events += "failed"
  }

  override fun drawingsFailed(reason: String) {
    drawingsFailures += reason
    events += "drawings failed"
  }
}
