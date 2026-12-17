package com.homebar.catalog

import com.slack.circuit.test.test
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogPresenterTest {

  private class RecordingDiagnostics : Diagnostics {
    val skips = CopyOnWriteArrayList<SkipRecord>()
    val failures = CopyOnWriteArrayList<String>()

    override fun recipeSkipped(record: SkipRecord) {
      skips += record
    }

    override fun catalogFailed(reason: String) {
      failures += reason
    }
  }

  private fun presenter(fixture: String, diagnostics: Diagnostics) =
    CatalogPresenter(CatalogRepository(FixtureLoader.fixtures(), fixture), diagnostics)

  @Test
  fun `successful load populates recipes after loading`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("valid-minimal.json", diagnostics).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(2, loaded.recipes.size)
      assertTrue(diagnostics.skips.isEmpty())
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `empty catalog reaches the empty state not the error state`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("empty-catalog.json", diagnostics).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      assertEquals(CatalogScreen.State.Empty, awaitItem())
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `unreadable catalog reaches the error state and is reported`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("does-not-exist.json", diagnostics).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `unknown schema version reaches the error state`() = runTest {
    presenter("unknown-schema-version.json", RecordingDiagnostics()).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      assertEquals(CatalogScreen.State.Error, awaitItem())
    }
  }

  @Test
  fun `a malformed entry reaches neither empty nor error and reports exactly one skip`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("one-malformed-entry.json", diagnostics).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      assertTrue(awaitItem() is CatalogScreen.State.Loaded)
      assertEquals(1, diagnostics.skips.size)
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `null measure renders as the bare ingredient name`() {
    assertEquals("Lime wheel", IngredientEntry("Lime wheel", null).displayText())
    assertEquals("2 oz Gin", IngredientEntry("Gin", "2 oz").displayText())
    assertNull(IngredientEntry("Lime wheel", null).measure)
  }
}
