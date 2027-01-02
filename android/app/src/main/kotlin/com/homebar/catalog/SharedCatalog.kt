package com.homebar.catalog

import com.homebar.drawing.DrawingsFailure
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The process's one catalog read (SHL-012 to SHL-019 in specs/areas/app-shell.md). Every
 * reader takes this; it reads once, reports once and keeps the result, success or failure.
 *
 * Reporting and caching happen inside the `NonCancellable` block. A caller cancelled mid-read, its
 * presenter having left composition, may still see `CancellationException` on return, but the read
 * is already reported and kept, so it is never thrown away and repeated.
 */
class SharedCatalog(
  private val repository: CatalogRepository,
  private val diagnostics: Diagnostics,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  /** Reads the drawings if nothing has yet, and says why if that failed (DRW-009). */
  private val drawingsFailure: () -> DrawingsFailure? = { null },
) {
  private val mutex = Mutex()

  @Volatile private var cached: CatalogLoadResult? = null

  /** The kept result if the read has finished; null otherwise. Never starts a read. */
  val current: CatalogLoadResult?
    get() = cached

  /** The result. The first call reads and reports; every call returns the same value. */
  suspend fun load(): CatalogLoadResult = cached
    ?: mutex.withLock {
      withContext(ioDispatcher + NonCancellable) {
        cached
          ?: repository.load().also {
            drawingsFailure()?.let(diagnostics::drawingsFailed)
            report(it)
            cached = it
          }
      }
    }

  private fun report(result: CatalogLoadResult) {
    when (result) {
      is CatalogLoadResult.Loaded -> {
        result.ingredientSkips.forEach(diagnostics::ingredientSkipped)
        result.skips.forEach(diagnostics::recipeSkipped)
        result.droppedAlternatives.forEach(diagnostics::alternativesDropped)
      }

      is CatalogLoadResult.Failed -> diagnostics.catalogFailed(result.failure)
    }
  }
}
