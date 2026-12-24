package com.homebar.preferences

import com.homebar.catalog.Diagnostics
import com.homebar.units.DisplayUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The preferences store as production wires it (008 `contracts/recipe-preferences.md`, "When the
 * store fails"). If the store can't be opened it is reported once and [fallback] serves the rest of
 * the session. Every later failure is reported here, once, whichever screens were watching, and then
 * passed on to the caller.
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
    report("open", e)
    fallback()
  }

  override fun observe(): Flow<RecipePreferences> = flow {
    emitAll(
      active().observe().catch {
        report("observe", it)
        throw it
      },
    )
  }

  override fun current(): RecipePreferences? = resolved?.current()

  override suspend fun favorites(): Set<String> = reporting("read") { it.favorites() }

  override suspend fun unit(): DisplayUnit? = reporting("read") { it.unit() }

  override suspend fun setFavorite(recipeId: String, favorite: Boolean): Boolean =
    reporting("write") { it.setFavorite(recipeId, favorite) }

  override suspend fun setUnit(unit: DisplayUnit): Boolean = reporting("write") { it.setUnit(unit) }

  private suspend fun <T> reporting(operation: String, call: suspend (RecipePreferencesRepository) -> T): T {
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

  private fun report(operation: String, error: Throwable) {
    diagnostics.recipePreferencesFailed(operation, error::class.java.simpleName.ifEmpty { "Throwable" })
  }
}
