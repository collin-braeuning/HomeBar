package com.homebar.catalog

import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * State-layer coverage for the detail screen. The back control is routed through the
 * presenter rather than handled in the UI, so it is behaviour this layer owns and must
 * prove (Principle V).
 */
class RecipeDetailPresenterTest {

  private val daiquiri = "7c9e6679-7425-40de-944b-e07fc1f90ae7"

  /** Present in `one-malformed-entry.json` but skipped, so it never reaches the loaded set. */
  private val skippedBroken = "2c9e6679-7425-40de-944b-e07fc1f90ae7"

  private fun presenter(
    recipeId: String,
    fixture: String = "valid-minimal.json",
    // Seeded as catalog -> detail, the stack a reader actually arrives with. Rooting the
    // fake at the detail screen instead makes pop() a no-op that returns null, since the
    // root cannot be popped.
    navigator: FakeNavigator = FakeNavigator(CatalogScreen, RecipeDetailScreen(recipeId)),
  ) =
    RecipeDetailPresenter(
      recipeId,
      FixtureLoader.sharedCatalog(fixture, RecordingDiagnostics()),
      navigator,
    )

  @Test
  fun `starts loaded when the shared load has finished`() = runTest {
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    RecipeDetailPresenter(daiquiri, catalog, FakeNavigator(CatalogScreen, RecipeDetailScreen(daiquiri)))
      .test { assertEquals("Daiquiri", (awaitItem() as RecipeDetailScreen.State.Loaded).recipe.name) }
  }

  @Test
  fun `a skipped recipe is unavailable and adds no report`() = runTest {
    val diagnostics = RecordingDiagnostics()
    val catalog = FixtureLoader.sharedCatalog("one-malformed-entry.json", diagnostics)
    CatalogPresenter(catalog, FakeNavigator(CatalogScreen)).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      assertTrue(awaitItem() is CatalogScreen.State.Loaded)
    }
    RecipeDetailPresenter(
        skippedBroken,
        catalog,
        FakeNavigator(CatalogScreen, RecipeDetailScreen(skippedBroken)),
      )
      .test { assertTrue(awaitItem() is RecipeDetailScreen.State.Unavailable) }
    assertEquals(1, diagnostics.skips.size)
  }

  @Test
  fun `a known id resolves to the recipe`() = runTest {
    presenter(daiquiri).test {
      assertTrue(awaitItem() is RecipeDetailScreen.State.Loading)
      val loaded = awaitItem() as RecipeDetailScreen.State.Loaded
      assertEquals("Daiquiri", loaded.recipe.name)
      // The name on a line comes from the resolved catalog entry, never from the line.
      assertEquals(
        listOf("60 ml White rum", "25 ml Lime juice", "20 ml Simple syrup", "Lime wheel"),
        loaded.recipe.ingredients.map { it.displayText(loaded.ingredientNames) },
      )
    }
  }

  @Test
  fun `an unknown id resolves to unavailable, not a blank recipe`() = runTest {
    presenter("00000000-0000-0000-0000-000000000000").test {
      assertTrue(awaitItem() is RecipeDetailScreen.State.Loading)
      assertTrue(awaitItem() is RecipeDetailScreen.State.Unavailable)
    }
  }

  @Test
  fun `a skipped recipe is unavailable here too`() = runTest {
    // The list refuses to select it; this proves the detail screen agrees, so arriving by
    // any other route — a restored nav stack, say — cannot surface a skipped recipe.
    presenter(skippedBroken, fixture = "one-malformed-entry.json").test {
      assertTrue(awaitItem() is RecipeDetailScreen.State.Loading)
      assertTrue(awaitItem() is RecipeDetailScreen.State.Unavailable)
    }
  }

  @Test
  fun `an unreadable catalog is unavailable, never a crash`() = runTest {
    presenter(daiquiri, fixture = "not-json.json").test {
      assertTrue(awaitItem() is RecipeDetailScreen.State.Loading)
      assertTrue(awaitItem() is RecipeDetailScreen.State.Unavailable)
    }
  }

  @Test
  fun `back pops the navigator`() = runTest {
    val navigator = FakeNavigator(CatalogScreen, RecipeDetailScreen(daiquiri))
    presenter(daiquiri, navigator = navigator).test {
      assertTrue(awaitItem() is RecipeDetailScreen.State.Loading)
      val loaded = awaitItem() as RecipeDetailScreen.State.Loaded
      loaded.eventSink(RecipeDetailScreen.Event.Back)
      assertEquals(RecipeDetailScreen(daiquiri), navigator.awaitPop().poppedScreen)
    }
  }

  @Test
  fun `back works while still loading, so no screen is a dead end`() = runTest {
    val navigator = FakeNavigator(CatalogScreen, RecipeDetailScreen(daiquiri))
    presenter(daiquiri, navigator = navigator).test {
      val loading = awaitItem() as RecipeDetailScreen.State.Loading
      loading.eventSink(RecipeDetailScreen.Event.Back)
      assertEquals(RecipeDetailScreen(daiquiri), navigator.awaitPop().poppedScreen)
      cancelAndIgnoreRemainingEvents()
    }
  }
}
