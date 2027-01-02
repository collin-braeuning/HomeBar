package com.homebar.catalog

import com.homebar.drawing.DrawingsFailure
import java.util.concurrent.CopyOnWriteArrayList

/** Records the catalog channels, and in [events] the order they were called in. */
internal class RecordingDiagnostics : Diagnostics {
  val skips = CopyOnWriteArrayList<SkipRecord>()
  val ingredientSkips = CopyOnWriteArrayList<IngredientSkipRecord>()
  val failures = CopyOnWriteArrayList<CatalogFailure>()
  val dropped = CopyOnWriteArrayList<DroppedAlternativesRecord>()
  val drawingsFailures = CopyOnWriteArrayList<DrawingsFailure>()
  val events = CopyOnWriteArrayList<String>()

  override fun recipeSkipped(record: SkipRecord) {
    skips += record
    events += "recipe skip ${record.index}"
  }

  override fun ingredientSkipped(record: IngredientSkipRecord) {
    ingredientSkips += record
    events += "ingredient skip ${record.index}"
  }

  override fun catalogFailed(failure: CatalogFailure) {
    failures += failure
    events += "failed"
  }

  override fun alternativesDropped(record: DroppedAlternativesRecord) {
    dropped += record
    events += "alternatives dropped ${record.index}"
  }

  override fun drawingsFailed(failure: DrawingsFailure) {
    drawingsFailures += failure
    events += "drawings failed"
  }
}
