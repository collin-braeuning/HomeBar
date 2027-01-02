package com.homebar.preferences

import app.cash.turbine.test
import com.homebar.catalog.CatalogFailure
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SkipRecord
import com.homebar.catalog.StoreOperation
import com.homebar.pantry.OwnerIdentity
import com.homebar.units.DisplayUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class RecordingPreferencesDiagnostics : Diagnostics {
  val failures = mutableListOf<Pair<StoreOperation, String>>()
  override fun recipeSkipped(record: SkipRecord) {}
  override fun ingredientSkipped(record: IngredientSkipRecord) {}
  override fun catalogFailed(failure: CatalogFailure) {}
  override fun recipePreferencesFailed(operation: StoreOperation, errorType: String) {
    failures += operation to errorType
  }
}

/**
 * REC-063 and REC-065 (why: 008 decisions A29 and O12): the desired state is shown before it is
 * saved, and stays if saving fails.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecipePreferencesEmissionTest {
  private val recipe = "c2000000-0000-4000-8000-000000000001"
  private val other = "c2000000-0000-4000-8000-000000000002"

  private suspend fun RecipePreferencesRepository.latest() = observe().first()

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
    repo.latest()
    val gate = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val write = launch { repo.setUnit(DisplayUnit.OZ) }
    runCurrent()
    assertEquals(DisplayUnit.OZ, repo.latest().unit)
    gate.complete(Unit)
    write.join()
  }

  @Test
  fun `a failed first read is reported once and a later choice reaches the same collector`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.dao.readFailure = IllegalStateException("disk")
    repo.observe().test {
      runCurrent()
      expectNoEvents()
      assertNull(repo.current())

      repo.dao.readFailure = null
      repo.setUnit(DisplayUnit.OZ)
      assertEquals(DisplayUnit.OZ, awaitItem().unit)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(1, repo.observeFailures.size)
  }

  @Test
  fun `there is a current value only once the store has been read`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    assertNull(repo.current())
    repo.latest()
    assertEquals(RecipePreferences(), repo.current())
  }

  private suspend fun FakeRecipePreferencesRepository.failToSave(write: suspend () -> Unit) {
    dao.writeFailure = IllegalStateException("disk")
    assertTrue(runCatching { write() }.isFailure)
    dao.writeFailure = null
  }

  @Test
  fun `a failed write keeps the choice shown`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.setUnit(DisplayUnit.OZ)
    repo.setFavorite(recipe, true)

    repo.failToSave { repo.setUnit(DisplayUnit.PARTS) }
    repo.failToSave { repo.setFavorite(recipe, false) }

    assertEquals(RecipePreferences(emptySet(), DisplayUnit.PARTS), repo.latest())
    // Nothing changed on the device.
    assertEquals(setOf(recipe), repo.favorites())
    assertEquals(DisplayUnit.OZ, repo.unit())
  }

  @Test
  fun `kept - saving something else leaves the unsaved choices shown`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.latest()
    repo.failToSave { repo.setUnit(DisplayUnit.PARTS) }
    repo.failToSave { repo.setFavorite(recipe, true) }

    repo.setFavorite(other, true)

    assertEquals(RecipePreferences(setOf(recipe, other), DisplayUnit.PARTS), repo.latest())
    assertEquals(setOf(other), repo.favorites())
    assertNull(repo.unit())
  }

  @Test
  fun `set again - a later successful write of the same thing is shown and saved`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.latest()
    repo.failToSave { repo.setUnit(DisplayUnit.PARTS) }
    repo.failToSave { repo.setFavorite(recipe, true) }

    repo.setUnit(DisplayUnit.ML)
    repo.setFavorite(recipe, true)

    assertEquals(RecipePreferences(setOf(recipe), DisplayUnit.ML), repo.latest())
    assertEquals(DisplayUnit.ML, repo.unit())
    assertEquals(setOf(recipe), repo.favorites())
  }

  @Test
  fun `set again to the saved unit writes nothing and logs nothing more`() = runTest {
    val diagnostics = RecordingPreferencesDiagnostics()
    val store = FakeRecipePreferencesRepository()
    val repo = wrapped({ store }, diagnostics)
    repo.setUnit(DisplayUnit.OZ)
    store.failToSave { repo.setUnit(DisplayUnit.PARTS) }
    val writes = store.dao.writes.size

    assertFalse(repo.setUnit(DisplayUnit.OZ))

    assertEquals(DisplayUnit.OZ, repo.latest().unit)
    assertEquals(writes, store.dao.writes.size)
    assertEquals(listOf(StoreOperation.WRITE to "IllegalStateException"), diagnostics.failures)
  }

  @Test
  fun `relaunched - a new repository over the same database shows what was last saved`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.setUnit(DisplayUnit.ML)
    repo.setFavorite(recipe, true)
    repo.failToSave { repo.setUnit(DisplayUnit.PARTS) }
    repo.failToSave { repo.setFavorite(recipe, false) }

    val relaunched = FakeRecipePreferencesRepository(repo.dao)

    assertEquals(RecipePreferences(setOf(recipe), DisplayUnit.ML), relaunched.latest())
  }

  @Test
  fun `a choice made while reads fail shows, and stays on top once they recover`() = runTest {
    val dao = FakeRecipePreferencesDao()
    FakeRecipePreferencesRepository(dao).apply {
      setUnit(DisplayUnit.ML)
      setFavorite(recipe, true)
    }
    val repo = FakeRecipePreferencesRepository(dao)
    dao.readFailure = IllegalStateException("disk")

    repo.observe().test {
      runCurrent()
      expectNoEvents()
      assertTrue(runCatching { repo.setUnit(DisplayUnit.PARTS) }.isFailure)
      assertEquals(RecipePreferences(unit = DisplayUnit.PARTS), awaitItem())
      assertEquals(RecipePreferences(unit = DisplayUnit.PARTS), repo.current())

      // The next observation reads the store, which showing the choice did not count as doing.
      dao.readFailure = null
      assertEquals(RecipePreferences(setOf(recipe), DisplayUnit.PARTS), repo.latest())
      assertEquals(RecipePreferences(setOf(recipe), DisplayUnit.PARTS), awaitItem())
      cancelAndIgnoreRemainingEvents()
    }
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
    assertEquals(DisplayUnit.PARTS, repo.latest().unit)

    second.complete(Unit)
    older.join()
    newer.join()
    assertEquals(DisplayUnit.PARTS, repo.latest().unit)
    assertEquals(DisplayUnit.PARTS, repo.unit())
  }

  @Test
  fun `a newer write that fails stays shown over the older one saved`() = runTest {
    val repo = FakeRecipePreferencesRepository()
    repo.latest()
    val first = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val second = CompletableDeferred<Unit>().also { repo.dao.gates.add(it) }
    val older = launch { repo.setUnit(DisplayUnit.OZ) }
    val newer = launch { runCatching { repo.setUnit(DisplayUnit.PARTS) } }
    runCurrent()

    first.complete(Unit)
    runCurrent()
    assertEquals(DisplayUnit.PARTS, repo.latest().unit)
    second.completeExceptionally(IllegalStateException("disk"))
    older.join()
    newer.join()
    assertEquals(DisplayUnit.PARTS, repo.latest().unit)
    assertEquals(DisplayUnit.OZ, repo.unit())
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

    assertEquals(RecipePreferences(), repo.latest())
    repo.setUnit(DisplayUnit.OZ)
    assertEquals(DisplayUnit.OZ, repo.latest().unit)
    assertEquals(listOf(StoreOperation.OPEN to "IOException"), diagnostics.failures)
    assertTrue(broken.writes.isEmpty())
  }

  @Test
  fun `each later failure is reported once with its operation and type only`() = runTest {
    val diagnostics = RecordingPreferencesDiagnostics()
    val dao = FakeRecipePreferencesDao()
    val store =
      RoomRecipePreferencesRepository(
        dao,
        OwnerIdentity { FAKE_OWNER },
        onObserveFailure = { diagnostics.recipePreferencesFailed(StoreOperation.OBSERVE, it::class.java.simpleName) },
      )
    val repo = wrapped({ store }, diagnostics)
    assertNull(repo.unit())

    // Nothing has observed yet, so the first observation still has to read the database.
    dao.readFailure = IllegalArgumentException("secret id")
    repo.observe().test {
      runCurrent()
      expectNoEvents()
      assertTrue(runCatching { repo.favorites() }.isFailure)
      dao.readFailure = null
      dao.writeFailure = IllegalStateException("secret path")
      assertTrue(runCatching { repo.setUnit(DisplayUnit.OZ) }.isFailure)
      cancelAndIgnoreRemainingEvents()
    }

    assertEquals(
      listOf(
        StoreOperation.OBSERVE to "IllegalArgumentException",
        StoreOperation.READ to "IllegalArgumentException",
        StoreOperation.WRITE to "IllegalStateException",
      ),
      diagnostics.failures,
    )
  }
}
