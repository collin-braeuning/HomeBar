package com.homebar.preferences

import com.homebar.catalog.Diagnostics
import com.homebar.catalog.StoreOperation
import com.homebar.reporting.errorType
import com.homebar.units.DisplayUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The preferences store as production wires it (REC-064). If the store can't be opened it is
 * reported once and [fallback] serves the rest of the session. Every later failure is reported
 * here, once, whichever screens were watching, and then passed on to the caller.
 */
class FallbackRecipePreferencesRepository(
  private val primary: () -> RecipePreferencesRepository,
  private val fallback: () -> RecipePreferencesRepository,
  private val diagnostics: Diagnostics,
) : RecipePreferencesRepository {
  private val lock = Mutex()

  @Volatile private var resolved: RecipePreferencesRepository? = null

  private suspend fun active(): RecipePreferencesRepository = resolved ?: lock.withLock {
    resolved ?: resolve().also { resolved = it }
  }

  private suspend fun resolve(): RecipePreferencesRepository = try {
    primary().also { it.unit() } // forces Room to open the file
  } catch (e: CancellationException) {
    throw e
  } catch (e: Throwable) {
    report(StoreOperation.OPEN, e)
    fallback()
  }

  override fun observe(): Flow<RecipePreferences> = flow {
    emitAll(
      active().observe().catch {
        report(StoreOperation.OBSERVE, it)
        throw it
      },
    )
  }

  override fun current(): RecipePreferences? = resolved?.current()

  override suspend fun favorites(): Set<String> = reporting(StoreOperation.READ) { it.favorites() }

  override suspend fun unit(): DisplayUnit? = reporting(StoreOperation.READ) { it.unit() }

  override suspend fun setFavorite(recipeId: String, favorite: Boolean): Boolean =
    reporting(StoreOperation.WRITE) { it.setFavorite(recipeId, favorite) }

  override suspend fun setUnit(unit: DisplayUnit): Boolean = reporting(StoreOperation.WRITE) { it.setUnit(unit) }

  private suspend fun <T> reporting(operation: StoreOperation, call: suspend (RecipePreferencesRepository) -> T): T {
    val repository = active()
    return try {
      call(repository)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Throwable) {
      report(operation, e)
      throw e
    }
  }

  private fun report(operation: StoreOperation, error: Throwable) {
    diagnostics.recipePreferencesFailed(operation, error.errorType())
  }
}
