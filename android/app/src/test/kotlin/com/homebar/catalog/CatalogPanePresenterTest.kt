package com.homebar.catalog

import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.withCompositionLocal
import com.homebar.pantry.FakePantryRepository
import com.homebar.preferences.FakeRecipePreferencesRepository
import com.homebar.testing.awaitState
import com.homebar.units.DisplayUnit
import com.slack.circuit.test.CircuitReceiveTurbine
import com.slack.circuit.test.presenterTestOf
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * The pane count, what it changes about the favorites filter (REC-026), the focus request, and a
 * selection the system restores (REC-028).
 */
class CatalogPanePresenterTest {

  private val daiquiri = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
  private val negroni = "1b4e28ba-2fa1-11d2-883f-0016d3cca427"
  private val skippedBroken = "2c9e6679-7425-40de-944b-e07fc1f90ae7"

  private fun presenter(
    preferences: FakeRecipePreferencesRepository = FakeRecipePreferencesRepository(),
    startRecipeId: String? = null,
    fixture: String = "valid-minimal.json",
    catalog: SharedCatalog = FixtureLoader.sharedCatalog(fixture, RecordingDiagnostics()),
  ) = CatalogPresenter(
    catalog,
    FakePantryRepository(),
    preferences,
    openLink = {},
    startRecipeId,
  )

  private suspend fun favoritesOf(vararg ids: String) =
    FakeRecipePreferencesRepository().apply { ids.forEach { setFavorite(it, true) } }

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.awaitLoaded(
    expected: (CatalogScreen.State.Loaded) -> Boolean = { true },
  ) = awaitState<CatalogScreen.State.Loaded>(expected)

  private fun CatalogScreen.State.Loaded.panes(two: Boolean) = eventSink(CatalogScreen.Event.PaneCountChanged(two))

  private fun CatalogScreen.State.Loaded.select(id: String) = eventSink(CatalogScreen.Event.Select(id))

  private fun CatalogScreen.State.Loaded.tapHeart(id: String) = eventSink(CatalogScreen.Event.FavoriteTapped(id))

  /** Turns the Favorites filter on or off through the sheet, as a person does. */
  private fun CatalogScreen.State.Loaded.toggleFilter() {
    eventSink(CatalogScreen.Event.FiltersOpened)
    eventSink(CatalogScreen.Event.FavoritesChoiceToggled)
    eventSink(CatalogScreen.Event.ShowTapped)
  }

  /** Reports two panes, then selects [id]. */
  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.selectWithTwoPanes(
    id: String,
  ): CatalogScreen.State.Loaded {
    awaitLoaded().panes(true)
    awaitLoaded { it.showsTwoPanes }.select(id)
    return awaitLoaded { it.selectedRecipeId == id }
  }

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.selectWithOnePane(
    id: String,
  ): CatalogScreen.State.Loaded {
    awaitLoaded().select(id)
    return awaitLoaded { it.selectedRecipeId == id }
  }

  // ---- The pane count ----

  @Test
  fun `the pane count is one until the view reports two`() = runTest {
    presenter().test {
      val loaded = awaitLoaded()
      assertFalse(loaded.showsTwoPanes)
      loaded.panes(true)
      awaitLoaded { it.showsTwoPanes }.panes(false)
      awaitLoaded { !it.showsTwoPanes }
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a pane count change keeps the selection and requests no focus`() = runTest {
    presenter().test {
      selectWithOnePane(negroni).panes(true)
      val two = awaitLoaded { it.showsTwoPanes }
      assertEquals(negroni, two.selectedRecipeId)
      assertNull(two.focusRequest)
      two.panes(false)
      val one = awaitLoaded { !it.showsTwoPanes }
      assertEquals(negroni, one.selectedRecipeId)
      assertNull(one.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a pane count change keeps a listed recipe's quantity`() = paneCountKeepsQuantity(hiddenByFilter = false)

  @Test
  fun `a pane count change keeps the quantity of a recipe the filter hides`() =
    paneCountKeepsQuantity(hiddenByFilter = true)

  /** One pane, two, then one again, with the Negroni open at three drinks. */
  private fun paneCountKeepsQuantity(hiddenByFilter: Boolean) = runTest {
    // The Daiquiri is the one favorite, so the filter takes the Negroni out of the list.
    presenter(favoritesOf(daiquiri)).test {
      selectWithOnePane(negroni).eventSink(CatalogScreen.Event.QuantityIncreased)
      awaitLoaded { it.openRecipe?.quantity == 2 }.eventSink(CatalogScreen.Event.QuantityIncreased)
      var state = awaitLoaded { it.openRecipe?.quantity == 3 }
      if (hiddenByFilter) {
        state.toggleFilter()
        state = awaitLoaded { it.filter.favoritesOnly }
        assertEquals(listOf(daiquiri), state.recipes.map { it.id })
      }
      for (two in listOf(true, false)) {
        state.panes(two)
        state = awaitLoaded { it.showsTwoPanes == two }
        assertEquals(negroni, state.selectedRecipeId)
        assertEquals(3, state.openRecipe?.quantity)
        assertNull(state.focusRequest)
      }
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a recipe the filter hides stays selected through widening and everything but its own unlisting`() = runTest {
    val preferences = favoritesOf(daiquiri)
    presenter(preferences).test {
      selectWithOnePane(negroni).toggleFilter()
      awaitLoaded { it.filter.favoritesOnly }.panes(true)
      var state = awaitLoaded { it.showsTwoPanes }
      assertEquals(listOf(daiquiri), state.recipes.map { it.id })
      assertEquals(negroni, state.selectedRecipeId)

      // An unrelated favorite changed here.
      state.tapHeart(daiquiri)
      state = awaitLoaded { it.favorites.isEmpty() }
      assertEquals(negroni, state.selectedRecipeId)
      state.tapHeart(daiquiri)
      state = awaitLoaded { daiquiri in it.favorites }
      assertEquals(negroni, state.selectedRecipeId)

      // Changes that arrive from the repository.
      preferences.setFavorite(daiquiri, false)
      state = awaitLoaded { it.favorites.isEmpty() }
      assertEquals(negroni, state.selectedRecipeId)
      preferences.setUnit(DisplayUnit.PARTS)
      state = awaitLoaded { it.unit == DisplayUnit.PARTS }
      assertEquals(negroni, state.selectedRecipeId)

      state.toggleFilter()
      assertEquals(negroni, awaitLoaded { !it.filter.favoritesOnly }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- Turning the filter on, and unfavoriting ----

  @Test
  fun `turning the filter on with two panes clears an unlisted selection and turning it off restores nothing`() =
    runTest {
      presenter(favoritesOf(daiquiri)).test {
        selectWithTwoPanes(negroni).toggleFilter()
        val narrowed = awaitLoaded { it.filter.favoritesOnly }
        assertNull(narrowed.selectedRecipeId)
        assertNull(narrowed.focusRequest)
        narrowed.toggleFilter()
        assertNull(awaitLoaded { !it.filter.favoritesOnly }.selectedRecipeId)
        cancelAndIgnoreRemainingEvents()
      }
    }

  @Test
  fun `turning the filter on with two panes keeps a favorite selected`() = runTest {
    presenter(favoritesOf(daiquiri)).test {
      selectWithTwoPanes(daiquiri).toggleFilter()
      assertEquals(daiquiri, awaitLoaded { it.filter.favoritesOnly }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `turning the filter on with one pane keeps the selection`() = runTest {
    presenter(favoritesOf(daiquiri)).test {
      selectWithOnePane(negroni).toggleFilter()
      assertEquals(negroni, awaitLoaded { it.filter.favoritesOnly }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `unfavoriting the selected recipe with the filter on and two panes clears it`() = runTest {
    presenter(favoritesOf(daiquiri)).test {
      selectWithTwoPanes(daiquiri).toggleFilter()
      awaitLoaded { it.filter.favoritesOnly }.tapHeart(daiquiri)
      val after = awaitLoaded { it.favorites.isEmpty() && it.selectedRecipeId == null }
      assertNull(after.focusRequest)
      after.toggleFilter()
      assertNull(awaitLoaded { !it.filter.favoritesOnly }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `unfavoriting the selected recipe with the filter on and one pane keeps it`() = runTest {
    presenter(favoritesOf(daiquiri)).test {
      selectWithOnePane(daiquiri).toggleFilter()
      awaitLoaded { it.filter.favoritesOnly }.tapHeart(daiquiri)
      assertEquals(daiquiri, awaitLoaded { it.favorites.isEmpty() }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `unfavoriting the selected recipe with the filter off keeps it`() = runTest {
    presenter(favoritesOf(daiquiri)).test {
      selectWithTwoPanes(daiquiri).tapHeart(daiquiri)
      assertEquals(daiquiri, awaitLoaded { it.favorites.isEmpty() }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `unfavoriting another recipe with the filter on keeps the selection`() = runTest {
    presenter(favoritesOf(daiquiri, negroni)).test {
      selectWithTwoPanes(daiquiri).toggleFilter()
      awaitLoaded { it.filter.favoritesOnly }.tapHeart(negroni)
      assertEquals(daiquiri, awaitLoaded { it.favorites == setOf(daiquiri) }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- The focus request ----

  @Test
  fun `selecting a different recipe with two panes requests focus until it is taken`() = runTest {
    presenter().test {
      val selected = selectWithTwoPanes(negroni)
      assertEquals(negroni, selected.focusRequest)
      selected.eventSink(CatalogScreen.Event.FocusTaken)
      val taken = awaitLoaded { it.focusRequest == null }
      assertEquals(negroni, taken.selectedRecipeId)

      // A reselect asks for nothing; the next emission shows it.
      taken.select(negroni)
      taken.panes(false)
      assertNull(awaitLoaded { !it.showsTwoPanes }.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a request moves to the newly selected recipe`() = runTest {
    presenter().test {
      selectWithTwoPanes(negroni).select(daiquiri)
      assertEquals(daiquiri, awaitLoaded { it.selectedRecipeId == daiquiri }.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `folding drops an untaken request, and unfolding does not bring it back`() = runTest {
    presenter().test {
      selectWithTwoPanes(negroni).panes(false)
      val folded = awaitLoaded { !it.showsTwoPanes }
      assertEquals(negroni, folded.selectedRecipeId)
      assertNull(folded.focusRequest)
      folded.panes(true)
      val unfolded = awaitLoaded { it.showsTwoPanes }
      assertEquals(negroni, unfolded.selectedRecipeId)
      assertNull(unfolded.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `reporting two panes again keeps an untaken request`() = runTest {
    presenter().test {
      val selected = selectWithTwoPanes(negroni)
      selected.panes(true)
      selected.tapHeart(daiquiri)
      assertEquals(negroni, awaitLoaded { daiquiri in it.favorites }.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `selecting with one pane requests no focus`() = runTest {
    presenter().test {
      selectWithTwoPanes(negroni).panes(false)
      awaitLoaded { !it.showsTwoPanes }.select(daiquiri)
      assertNull(awaitLoaded { it.selectedRecipeId == daiquiri }.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `clearing the selection drops an untaken request`() = runTest {
    presenter().test {
      selectWithTwoPanes(negroni).eventSink(CatalogScreen.Event.Deselect)
      val cleared = awaitLoaded { it.selectedRecipeId == null }
      assertNull(cleared.focusRequest)
      // The same recipe is a different selection again after that.
      cleared.select(negroni)
      assertEquals(negroni, awaitLoaded { it.selectedRecipeId == negroni }.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `an id that did not load changes neither the selection nor the request`() = runTest {
    presenter().test {
      val selected = selectWithTwoPanes(negroni)
      selected.select(skippedBroken)
      // An unrelated change, to get the next emission without folding.
      selected.tapHeart(daiquiri)
      val after = awaitLoaded { daiquiri in it.favorites }
      assertEquals(negroni, after.selectedRecipeId)
      assertEquals(negroni, after.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a start recipe requests no focus`() = runTest {
    presenter(startRecipeId = negroni).test {
      val started = awaitLoaded { it.selectedRecipeId == negroni }
      assertNull(started.focusRequest)
      started.panes(true)
      assertNull(awaitLoaded { it.showsTwoPanes }.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the pane count reported while loading is in the first loaded state`() = runTest {
    // The read is held until the report is in: left to itself it can finish first.
    val reported = CountDownLatch(1)
    val source =
      CatalogSource { name ->
        check(reported.await(10, TimeUnit.SECONDS)) { "the read was never released" }
        FixtureLoader.fixtures().read(name)
      }
    val held = SharedCatalog(CatalogRepository(source, "valid-minimal.json"), RecordingDiagnostics())
    presenter(catalog = held).test {
      (awaitItem() as CatalogScreen.State.Loading).eventSink(CatalogScreen.Event.PaneCountChanged(true))
      reported.countDown()
      assertTrue(awaitLoaded().showsTwoPanes)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- A restored selection ----

  /** Tests [presenter] with what the system saves and restores: [registry]. */
  private suspend fun restorable(
    presenter: CatalogPresenter,
    registry: SaveableStateRegistry,
    block: suspend CircuitReceiveTurbine<CatalogScreen.State>.() -> Unit,
  ) = presenterTestOf(
    presentFunction = { withCompositionLocal(LocalSaveableStateRegistry provides registry) { presenter.present() } },
    block = block,
  )

  /** Selects [negroni] at three drinks and returns what the system would save. */
  private suspend fun savedSelection(): Map<String, List<Any?>> {
    val registry = SaveableStateRegistry(null) { true }
    var saved: Map<String, List<Any?>> = emptyMap()
    restorable(presenter(), registry) {
      selectWithTwoPanes(negroni).eventSink(CatalogScreen.Event.QuantityIncreased)
      awaitLoaded { it.openRecipe?.quantity == 2 }.eventSink(CatalogScreen.Event.QuantityIncreased)
      awaitLoaded { it.openRecipe?.quantity == 3 }
      saved = registry.performSave()
      cancelAndIgnoreRemainingEvents()
    }
    return saved
  }

  @Test
  fun `a restored selection returns at a quantity of 1 and requests no focus`() = runTest {
    val registry = SaveableStateRegistry(savedSelection()) { true }
    restorable(presenter(), registry) {
      val restored = awaitLoaded()
      assertEquals(negroni, restored.selectedRecipeId)
      assertEquals(1, restored.openRecipe?.quantity)
      assertNull(restored.focusRequest)
      restored.panes(true)
      assertNull(awaitLoaded { it.showsTwoPanes }.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a restored id that did not load reads as none`() = runTest {
    // This catalog has the Daiquiri only, not the Negroni that was saved.
    val registry = SaveableStateRegistry(savedSelection()) { true }
    restorable(presenter(fixture = "dangling-reference.json"), registry) {
      val restored = awaitLoaded()
      assertNull(restored.selectedRecipeId)
      assertNull(restored.openRecipe)
      assertNull(restored.focusRequest)
      cancelAndIgnoreRemainingEvents()
    }
  }
}
