package com.homebar.pantry

import com.homebar.catalog.Diagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the list working when the on-disk store cannot be opened (contracts/pantry.md, "When the
 * store fails"). Room opens lazily, on first use, so the failure surfaces from the first call and
 * not from construction; this wrapper forces that first call once, and if it fails reports
 * "open" and uses [fallback] (an in-memory store) for the rest of the session. Marks made then do
 * not survive termination, which is why it is reported rather than absorbed.
 *
 * Only the first use is treated as an open failure. A later failure belongs to the operation that
 * hit it and propagates to the caller.
 */
class FallbackPantryRepository(
  private val primary: () -> PantryRepository,
  private val fallback: () -> PantryRepository,
  private val diagnostics: Diagnostics,
) : PantryRepository {
  private val lock = Mutex()
  // Read outside the lock on the fast path, so writes must be visible across threads.
  @Volatile private var resolved: PantryRepository? = null

  private suspend fun active(): PantryRepository =
    resolved ?: lock.withLock {
      resolved ?: resolve().also { resolved = it }
    }

  private suspend fun resolve(): PantryRepository =
    try {
      primary().also { it.owned() } // forces Room to open the file
    } catch (e: CancellationException) {
      throw e
    } catch (e: Throwable) {
      diagnostics.pantryFailed("open", e::class.java.simpleName.ifEmpty { "Throwable" })
      fallback()
    }

  override fun observeOwned(): Flow<Set<String>> = flow { emitAll(active().observeOwned()) }

  override suspend fun owned(): Set<String> = active().owned()

  override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean =
    active().setOwned(ingredientId, owned)
}
