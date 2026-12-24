package com.homebar.preferences

import app.cash.turbine.test
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SkipRecord
import com.homebar.units.DisplayUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class RecordingPreferencesDiagnostics : Diagnostics {
  val failures = mutableListOf<Pair<String, String>>()
  override fun recipeSkipped(record: SkipRecord) {}
  override fun ingredientSkipped(record: IngredientSkipRecord) {}
  override fun catalogFailed(reason: String) {}
  override fun recipePreferencesFailed(operation: String, errorType: String) {
    failures += operation to errorType
  }
}

/** Decision A29: the desired state is shown before it is saved, and taken back if saving fails. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecipePreferencesEmissionTest {
  private val recipe = "c2000000-0000-4000-8000-000000000001"

  private suspend fun RecipePreferencesRepository.current() = observe().first()

  @Test
  fun `a set is emitted while its write is still in flight`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    val gate = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    repo.observe().test {
      assertNull(awaitItem().unit)
      val write = launch { repo.setUnit(DisplayUnit.OZ) }
      assertEquals(DisplayUnit.OZ, awaitItem().unit)
      assertTrue(repo.dao.unitRows.isEmpty())
      gate.complete(Unit)
      write.join()
      expectNoEvents()
    }
  }

  @Test
  fun `a screen that starts observing during a write is not kept waiting`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.current()
    val gate = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val write = launch { repo.setUnit(DisplayUnit.OZ) }
    runCurrent()
    assertEquals(DisplayUnit.OZ, repo.current().unit)
    gate.complete(Unit)
    write.join()
  }

  @Test
  fun `a failed write puts the previous state back`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.setUnit(DisplayUnit.OZ)
    repo.setFavorite(recipe, true)
    repo.dao.writeFailure = IllegalStateException("disk")

    assertTrue(runCatching { repo.setUnit(DisplayUnit.PARTS) }.isFailure)
    assertTrue(runCatching { repo.setFavorite(recipe, false) }.isFailure)

    assertEquals(RecipePreferences(setOf(recipe), DisplayUnit.OZ), repo.current())
  }

  @Test
  fun `a superseded write that fails does not undo the newer choice`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    val first = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val second = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val older = launch { runCatching { repo.setUnit(DisplayUnit.OZ) } }
    val newer = launch { repo.setUnit(DisplayUnit.PARTS) }
    runCurrent()

    first.completeExceptionally(IllegalStateException("disk"))
    runCurrent()
    assertEquals(DisplayUnit.PARTS, repo.current().unit)

    second.complete(Unit)
    older.join()
    newer.join()
    assertEquals(DisplayUnit.PARTS, repo.current().unit)
    assertEquals(DisplayUnit.PARTS, repo.unit())
  }

  @Test
  fun `a newer write that fails goes back to the last one saved`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.current()
    val first = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val second = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val older = launch { repo.setUnit(DisplayUnit.OZ) }
    val newer = launch { runCatching { repo.setUnit(DisplayUnit.PARTS) } }
    runCurrent()

    first.complete(Unit)
    runCurrent()
    assertEquals(DisplayUnit.PARTS, repo.current().unit)
    second.completeExceptionally(IllegalStateException("disk"))
    older.join()
    newer.join()
    assertEquals(DisplayUnit.OZ, repo.current().unit)
  }

  @Test
  fun `cancelling the caller does not lose the choice`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    val gate = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val write = launch { repo.setUnit(DisplayUnit.OZ) }
    runCurrent()
    val cancel = launch { write.cancelAndJoin() }
    runCurrent()
    gate.complete(Unit)
    cancel.join()
    assertEquals(DisplayUnit.OZ, repo.unit())
  }

  // ---- the production wrapper ----

  private fun wrapped(primary: () -> RecipePreferencesRepository, diagnostics: RecordingPreferencesDiagnostics) =
    FallbackRecipePreferencesRepository(primary, { InMemoryRecipePreferencesRepository() }, diagnostics)

  @Test
  fun `a store that will not open is reported once and the session uses memory`() = runTest {
    val diagnostics = RecordingPreferencesDiagnostics()
    val broken = FakeRecipePreferencesDao().apply { readFailure = java.io.IOException("disk") }
    val repo = wrapped({ FakeRecipePreferencesRepository(broken) }, diagnostics)

    assertEquals(RecipePreferences(), repo.current())
    repo.setUnit(DisplayUnit.OZ)
    assertEquals(DisplayUnit.OZ, repo.current().unit)
    assertEquals(listOf("open" to "IOException"), diagnostics.failures)
    assertTrue(broken.writes.isEmpty())
  }

  @Test
  fun `each later failure is reported once with its operation and type only`() = runTest {
    val diagnostics = RecordingPreferencesDiagnostics()
    val store = FakeRecipePreferencesRepository()
    val repo = wrapped({ store }, diagnostics)
    assertNull(repo.unit())

    // Nothing has observed yet, so the first observation still has to read the database.
    store.dao.readFailure = IllegalArgumentException("secret id")
    assertTrue(runCatching { repo.current() }.isFailure)
    assertTrue(runCatching { repo.favorites() }.isFailure)
    store.dao.readFailure = null
    store.dao.writeFailure = IllegalStateException("secret path")
    assertTrue(runCatching { repo.setUnit(DisplayUnit.OZ) }.isFailure)

    assertEquals(
      listOf(
        "observe" to "IllegalArgumentException",
        "read" to "IllegalArgumentException",
        "write" to "IllegalStateException",
      ),
      diagnostics.failures,
    )
  }
}
