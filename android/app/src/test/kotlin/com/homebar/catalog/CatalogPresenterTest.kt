package com.homebar.catalog

import com.slack.circuit.test.FakeNavigator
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

  private fun presenter(
    fixture: String,
    diagnostics: Diagnostics,
    navigator: FakeNavigator = FakeNavigator(CatalogScreen),
  ) = CatalogPresenter(CatalogRepository(FixtureLoader.fixtures(), fixture), diagnostics, navigator)

  private val daiquiri = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
  private val negroni = "1b4e28ba-2fa1-11d2-883f-0016d3cca427"
  private val skippedBroken = "2c9e6679-7425-40de-944b-e07fc1f90ae7"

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
  fun `invalid JSON reaches the error state and is reported`() = runTest {
    // Covered in CatalogRepositoryTest too, but the state layer is where the error has to
    // surface as a state rather than an exception, so expectations.md's row is proven here.
    val diagnostics = RecordingDiagnostics()
    presenter("not-json.json", diagnostics).test {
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

  @Test
  fun `selection starts null`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      assertNull((awaitItem() as CatalogScreen.State.Loaded).selectedRecipeId)
    }
  }

  @Test
  fun `selecting sets the id and opens detail`() = runTest {
    val navigator = FakeNavigator(CatalogScreen)
    presenter("valid-minimal.json", RecordingDiagnostics(), navigator).test {
      awaitItem()
      (awaitItem() as CatalogScreen.State.Loaded).eventSink(CatalogScreen.Event.Select(daiquiri))
      assertEquals(daiquiri, (awaitItem() as CatalogScreen.State.Loaded).selectedRecipeId)
      assertEquals(RecipeDetailScreen(daiquiri), navigator.awaitNextScreen())
    }
  }

  @Test
  fun `a repeated select does not push a second detail screen`() = runTest {
    // A double-tap landing before the transition completes used to push two records, so
    // leaving detail took two backs. iOS is value-bound and idempotent by construction.
    val navigator = FakeNavigator(CatalogScreen)
    presenter("valid-minimal.json", RecordingDiagnostics(), navigator).test {
      awaitItem()
      (awaitItem() as CatalogScreen.State.Loaded).eventSink(CatalogScreen.Event.Select(daiquiri))
      val selected = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(daiquiri, selected.selectedRecipeId)
      selected.eventSink(CatalogScreen.Event.Select(daiquiri))
      assertEquals(RecipeDetailScreen(daiquiri), navigator.awaitNextScreen())
      navigator.assertGoToIsEmpty()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `selecting another recipe replaces the selection`() = runTest {
    val navigator = FakeNavigator(CatalogScreen)
    presenter("valid-minimal.json", RecordingDiagnostics(), navigator).test {
      awaitItem()
      (awaitItem() as CatalogScreen.State.Loaded).eventSink(CatalogScreen.Event.Select(daiquiri))
      val first = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(daiquiri, first.selectedRecipeId)
      first.eventSink(CatalogScreen.Event.Select(negroni))
      assertEquals(negroni, (awaitItem() as CatalogScreen.State.Loaded).selectedRecipeId)
      assertEquals(RecipeDetailScreen(daiquiri), navigator.awaitNextScreen())
      assertEquals(RecipeDetailScreen(negroni), navigator.awaitNextScreen())
    }
  }

  @Test
  fun `deselecting resets the selection to null`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      awaitItem()
      (awaitItem() as CatalogScreen.State.Loaded).eventSink(CatalogScreen.Event.Select(daiquiri))
      val selected = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(daiquiri, selected.selectedRecipeId)
      selected.eventSink(CatalogScreen.Event.Deselect)
      assertNull((awaitItem() as CatalogScreen.State.Loaded).selectedRecipeId)
    }
  }

  @Test
  fun `a skipped recipe can never become the selection`() = runTest {
    val navigator = FakeNavigator(CatalogScreen)
    val diagnostics = RecordingDiagnostics()
    presenter("one-malformed-entry.json", diagnostics, navigator).test {
      awaitItem()
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf(skippedBroken), diagnostics.skips.map { it.recipeId })
      assertTrue(loaded.recipes.none { it.id == skippedBroken })

      loaded.eventSink(CatalogScreen.Event.Select(skippedBroken))
      loaded.eventSink(CatalogScreen.Event.Select("not-a-recipe-at-all"))
      // A valid selection afterwards proves the sink is alive and the refusals were deliberate.
      loaded.eventSink(CatalogScreen.Event.Select(negroni))
      assertEquals(negroni, (awaitItem() as CatalogScreen.State.Loaded).selectedRecipeId)
      assertEquals(RecipeDetailScreen(negroni), navigator.awaitNextScreen())
      navigator.assertGoToIsEmpty()
    }
  }
}
