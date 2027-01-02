package com.homebar.pantry

import com.homebar.catalog.CatalogFailure
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SkipRecord
import com.homebar.catalog.StoreOperation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A store that fails every call, standing in for a Room file that will not open. */
class ThrowingPantryRepository(private val failure: Throwable = IllegalStateException("boom")) : PantryRepository {
  override fun observeOwned(): Flow<Set<String>> = kotlinx.coroutines.flow.flow { throw failure }

  override suspend fun owned(): Set<String> = throw failure

  override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean = throw failure
}

class RecordingPantryDiagnostics : Diagnostics {
  val failures = mutableListOf<Pair<StoreOperation, String>>()
  override fun recipeSkipped(record: SkipRecord) {}
  override fun ingredientSkipped(record: IngredientSkipRecord) {}
  override fun catalogFailed(failure: CatalogFailure) {}
  override fun pantryFailed(operation: StoreOperation, errorType: String) {
    failures += operation to errorType
  }
}

class FallbackPantryRepositoryTest {
  @Test
  fun `a store that opens is used as it is and nothing is reported`() = runTest {
    val diagnostics = RecordingPantryDiagnostics()
    val primary = FakePantryRepository(setOf("a"))
    val repo = FallbackPantryRepository({ primary }, { FakePantryRepository() }, diagnostics)
    assertEquals(setOf("a"), repo.observeOwned().first())
    assertTrue(repo.setOwned("b", true))
    assertEquals(listOf("b" to true), primary.writes)
    assertTrue(diagnostics.failures.isEmpty())
  }

  @Test
  fun `a store that will not open is reported once and the session uses the fallback`() = runTest {
    val diagnostics = RecordingPantryDiagnostics()
    val fallback = FakePantryRepository()
    val repo = FallbackPantryRepository({ ThrowingPantryRepository() }, { fallback }, diagnostics)
    assertEquals(emptySet<String>(), repo.observeOwned().first())
    repo.setOwned("a", true)
    assertEquals(setOf("a"), repo.owned())
    assertEquals(listOf("a" to true), fallback.writes)
    assertEquals(listOf(StoreOperation.OPEN to "IllegalStateException"), diagnostics.failures)
  }

  @Test
  fun `a primary that throws on construction is an open failure too`() = runTest {
    val diagnostics = RecordingPantryDiagnostics()
    val repo =
      FallbackPantryRepository({ throw java.io.IOException("disk") }, { FakePantryRepository() }, diagnostics)
    assertEquals(emptySet<String>(), repo.owned())
    assertEquals(listOf(StoreOperation.OPEN to "IOException"), diagnostics.failures)
  }
}
