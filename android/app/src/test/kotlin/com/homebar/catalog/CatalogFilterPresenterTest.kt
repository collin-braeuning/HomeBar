package com.homebar.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.homebar.Destination
import com.homebar.pantry.FakePantryRepository
import com.homebar.preferences.FakeRecipePreferencesRepository
import com.homebar.testing.awaitState
import com.slack.circuit.retained.rememberRetainedStateHolder
import com.slack.circuit.test.CircuitReceiveTurbine
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded

private fun drink(name: String) = shipped.recipes.single { it.name == name }.id

private fun ingredient(name: String) = shipped.ingredients.single { it.name == name }.id

private val negroni = drink("Negroni")
private val daiquiri = drink("Daiquiri")

private fun shippedPresenter(preferences: FakeRecipePreferencesRepository = FakeRecipePreferencesRepository()) =
  CatalogPresenter(
    SharedCatalog(CatalogRepository(FixtureLoader.shipped()), RecordingDiagnostics()),
    FakePantryRepository(),
    preferences,
    openLink = {},
  )

/** The filter sheet and what it does to the list: every event of the data model but the list search. */
class CatalogFilterPresenterTest {

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.awaitLoaded(
    expected: (CatalogScreen.State.Loaded) -> Boolean = { true },
  ) = awaitState<CatalogScreen.State.Loaded>(expected)

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.openSheet(): CatalogScreen.State.Loaded {
    awaitLoaded().eventSink(CatalogScreen.Event.FiltersOpened)
    return awaitLoaded { it.sheet != null }
  }

  private fun CatalogScreen.State.Loaded.liquor(name: String) = eventSink(CatalogScreen.Event.LiquorChoiceToggled(name))

  private fun CatalogScreen.State.Loaded.choose(name: String) =
    eventSink(CatalogScreen.Event.IngredientChoiceToggled(ingredient(name)))

  private fun CatalogScreen.State.Loaded.show() = eventSink(CatalogScreen.Event.ShowTapped)

  private fun CatalogScreen.State.Loaded.search(query: String) =
    eventSink(CatalogScreen.Event.IngredientQueryChanged(query))

  @Test
  fun `the sheet opens with the filters that are on and offers what the drinks use`() = runTest {
    shippedPresenter().test {
      val sheet = openSheet().sheet!!
      assertEquals(RecipeFilter(), sheet.choices)
      assertEquals("", sheet.query)
      assertEquals(10, sheet.liquors.size)
      assertEquals(134, sheet.ingredients.size)
      assertEquals(shipped.recipes.size, sheet.shownCount)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `choices change the number on Show and leave the list alone until Show`() = runTest {
    shippedPresenter().test {
      openSheet().liquor("Whiskey")
      val one = awaitLoaded { it.sheet?.shownCount == 14 }
      assertEquals(shipped.recipes.size, one.recipes.size)
      assertEquals(RecipeFilter(), one.filter)

      one.liquor("Gin")
      awaitLoaded { it.sheet?.shownCount == 41 }.choose("Lemon juice")
      val three = awaitLoaded { it.sheet?.shownCount == 19 }
      three.show()
      val shown = awaitLoaded { it.sheet == null }
      assertEquals(19, shown.recipes.size)
      assertEquals(shipped.recipes.size, shown.total)
      assertEquals(3, shown.filter.count)
      assertEquals(1, shown.listRestarts)
      assertNull(shown.nothingListed)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `Cancel drops the choices`() = runTest {
    shippedPresenter().test {
      openSheet().liquor("Gin")
      awaitLoaded { it.sheet?.choices?.isOn == true }.eventSink(CatalogScreen.Event.SheetDismissed)
      val closed = awaitLoaded { it.sheet == null }
      assertEquals(RecipeFilter(), closed.filter)
      assertEquals(shipped.recipes.size, closed.recipes.size)
      assertEquals(0, closed.listRestarts)
      closed.eventSink(CatalogScreen.Event.FiltersOpened)
      assertEquals(RecipeFilter(), awaitLoaded { it.sheet != null }.sheet?.choices)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `Clear all chooses nothing, keeps the sheet and its search, and waits for Show`() = runTest {
    shippedPresenter().test {
      openSheet().liquor("Gin")
      awaitLoaded { it.sheet?.choices?.isOn == true }.show()
      awaitLoaded { it.filter.isOn && it.sheet == null }.eventSink(CatalogScreen.Event.FiltersOpened)
      awaitLoaded { it.sheet != null }.search("rum")
      awaitLoaded { it.sheet?.query == "rum" }.eventSink(CatalogScreen.Event.ChoicesCleared)
      val cleared = awaitLoaded { it.sheet?.choices?.isOn == false }
      assertEquals("rum", cleared.sheet?.query)
      assertTrue(cleared.filter.isOn)
      cleared.show()
      assertEquals(shipped.recipes.size, awaitLoaded { !it.filter.isOn }.recipes.size)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `Clear filters lists everything again`() = runTest {
    shippedPresenter().test {
      openSheet().liquor("Gin")
      awaitLoaded { it.sheet?.choices?.isOn == true }.show()
      awaitLoaded { it.filter.isOn }.eventSink(CatalogScreen.Event.FiltersCleared)
      val cleared = awaitLoaded { !it.filter.isOn }
      assertEquals(shipped.recipes.size, cleared.recipes.size)
      assertEquals(2, cleared.listRestarts)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `filters that list nothing say so`() = runTest {
    shippedPresenter().test {
      val open = openSheet()
      open.choose("Campari")
      open.choose("Lime juice")
      open.choose("Mezcal")
      awaitLoaded { it.sheet?.shownCount == 0 }.show()
      val none = awaitLoaded { it.sheet == null }
      assertTrue(none.recipes.isEmpty())
      assertEquals(NothingListed.NO_MATCHES, none.nothingListed)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a favorite that changes while the sheet is open changes the number on Show`() = runTest {
    shippedPresenter().test {
      openSheet().eventSink(CatalogScreen.Event.FavoritesChoiceToggled)
      val none = awaitLoaded { it.sheet?.shownCount == 0 }
      none.eventSink(CatalogScreen.Event.FavoriteTapped(negroni))
      awaitLoaded { it.sheet?.shownCount == 1 }
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the sheet's search narrows the ingredients only, keeps what is chosen and is empty on reopening`() = runTest {
    shippedPresenter().test {
      openSheet().choose("Campari")
      val chosen = awaitLoaded { it.sheet?.choices?.isOn == true }
      val number = chosen.sheet!!.shownCount
      chosen.search("rum")
      val searched = awaitLoaded { it.sheet?.query == "rum" }.sheet!!
      assertTrue(searched.ingredients.isNotEmpty())
      assertTrue(searched.ingredients.all { "rum" in it.name.lowercase() })
      assertEquals(10, searched.liquors.size)
      assertEquals(setOf(ingredient("Campari")), searched.choices.ingredients)
      assertEquals(number, searched.shownCount)
      chosen.eventSink(CatalogScreen.Event.SheetDismissed)
      awaitLoaded { it.sheet == null }.eventSink(CatalogScreen.Event.FiltersOpened)
      val reopened = awaitLoaded { it.sheet != null }.sheet!!
      assertEquals("", reopened.query)
      assertEquals(134, reopened.ingredients.size)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `every sheet event is ignored while the sheet is closed`() = runTest {
    shippedPresenter().test {
      val loaded = awaitLoaded()
      loaded.liquor("Gin")
      loaded.choose("Campari")
      loaded.search("rum")
      loaded.eventSink(CatalogScreen.Event.FavoritesChoiceToggled)
      loaded.eventSink(CatalogScreen.Event.ChoicesCleared)
      loaded.show()
      loaded.eventSink(CatalogScreen.Event.SheetDismissed)
      loaded.eventSink(CatalogScreen.Event.FiltersOpened)
      val open = awaitLoaded { it.sheet != null }
      assertEquals(RecipeFilter(), open.filter)
      assertEquals(RecipeFilter(), open.sheet?.choices)
      assertEquals("", open.sheet?.query)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- The list's search (REC-096, REC-006) ----

  private fun CatalogScreen.State.Loaded.type(query: String) = eventSink(CatalogScreen.Event.SearchChanged(query))

  @Test
  fun `the search narrows by name, shows the count and is not a filter that is on`() = runTest {
    shippedPresenter().test {
      awaitLoaded().type("SOUR")
      val found = awaitLoaded { it.search == "SOUR" }
      assertEquals(
        listOf("New York Sour", "Pisco Sour", "Trinidad Sour", "Whiskey Sour"),
        found.recipes.map { it.name }.sorted(),
      )
      assertTrue(found.isNarrowed)
      assertEquals(0, found.filter.count)
      assertEquals(1, found.listRestarts)
      found.type("   ")
      val blank = awaitLoaded { it.search == "   " }
      assertEquals(shipped.recipes.size, blank.recipes.size)
      assertTrue(!blank.isNarrowed)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the search counts in Show, Clear all leaves it and Clear filters empties it`() = runTest {
    shippedPresenter().test {
      awaitLoaded().type("sour")
      awaitLoaded { it.search == "sour" }.eventSink(CatalogScreen.Event.FiltersOpened)
      val open = awaitLoaded { it.sheet != null }
      assertEquals(4, open.sheet?.shownCount)
      assertEquals("", open.sheet?.query)
      open.liquor("Whiskey")
      awaitLoaded { it.sheet?.choices?.isOn == true }.eventSink(CatalogScreen.Event.ChoicesCleared)
      awaitLoaded { it.sheet?.choices?.isOn == false }.liquor("Whiskey")
      awaitLoaded { it.sheet?.choices?.isOn == true }.show()
      val shown = awaitLoaded { it.filter.isOn }
      assertEquals("sour", shown.search)
      assertEquals(1, shown.filter.count)
      shown.eventSink(CatalogScreen.Event.FiltersCleared)
      val cleared = awaitLoaded { !it.isNarrowed }
      assertEquals("", cleared.search)
      assertEquals(shipped.recipes.size, cleared.recipes.size)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a search that finds nothing says so, and clearing it alone lists everything`() = runTest {
    shippedPresenter().test {
      awaitLoaded().type("campari")
      val none = awaitLoaded { it.search == "campari" }
      assertEquals(NothingListed.NO_MATCHES, none.nothingListed)
      none.eventSink(CatalogScreen.Event.FiltersCleared)
      assertEquals(shipped.recipes.size, awaitLoaded { it.search.isEmpty() }.recipes.size)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `typing closes a recipe it takes off the list beside it, and keeps one that fills the window`() = runTest {
    for (twoPanes in listOf(true, false)) {
      shippedPresenter().test {
        val first = awaitLoaded()
        if (twoPanes) first.eventSink(CatalogScreen.Event.PaneCountChanged(true))
        (if (twoPanes) awaitLoaded { it.showsTwoPanes } else first).eventSink(CatalogScreen.Event.Select(negroni))
        awaitLoaded { it.selectedRecipeId == negroni }.type("negr")
        val kept = awaitLoaded { it.search == "negr" }
        assertEquals(negroni, kept.selectedRecipeId)
        kept.type("sour")
        val after = awaitLoaded { it.search == "sour" }
        assertEquals(if (twoPanes) null else negroni, after.selectedRecipeId)
        after.type("")
        assertEquals(if (twoPanes) null else negroni, awaitLoaded { it.search.isEmpty() }.selectedRecipeId)
        cancelAndIgnoreRemainingEvents()
      }
    }
  }

  // ---- REC-026: the open recipe, when a change takes it off the list ----

  /** Opens [id] with one or two panes, chooses [liquor] and taps Show. */
  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.showWithOpen(
    id: String,
    twoPanes: Boolean,
    liquor: String,
  ): CatalogScreen.State.Loaded {
    val first = awaitLoaded()
    // One pane is what a screen starts with, and reporting it again changes nothing.
    if (twoPanes) first.eventSink(CatalogScreen.Event.PaneCountChanged(true))
    val sized = if (twoPanes) awaitLoaded { it.showsTwoPanes } else first
    sized.eventSink(CatalogScreen.Event.Select(id))
    awaitLoaded { it.selectedRecipeId == id }.eventSink(CatalogScreen.Event.FiltersOpened)
    awaitLoaded { it.sheet != null }.liquor(liquor)
    awaitLoaded { it.sheet?.choices?.isOn == true }.show()
    return awaitLoaded { it.filter.isOn && it.sheet == null }
  }

  @Test
  fun `Show closes a recipe it takes off the list beside it, and turning it off does not bring it back`() = runTest {
    shippedPresenter().test {
      val shown = showWithOpen(daiquiri, twoPanes = true, liquor = "Gin")
      assertNull(shown.selectedRecipeId)
      shown.eventSink(CatalogScreen.Event.FiltersCleared)
      assertNull(awaitLoaded { !it.filter.isOn }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `Show keeps a recipe that stays listed`() = runTest {
    shippedPresenter().test {
      assertEquals(negroni, showWithOpen(negroni, twoPanes = true, liquor = "Gin").selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `Show keeps a recipe that fills the window`() = runTest {
    shippedPresenter().test {
      val shown = showWithOpen(daiquiri, twoPanes = false, liquor = "Gin")
      assertEquals(daiquiri, shown.selectedRecipeId)
      assertEquals(daiquiri, shown.openRecipe?.recipe?.id)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `Clear filters keeps the open recipe`() = runTest {
    shippedPresenter().test {
      showWithOpen(negroni, twoPanes = true, liquor = "Gin").eventSink(CatalogScreen.Event.FiltersCleared)
      assertEquals(negroni, awaitLoaded { !it.filter.isOn }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `unfavoriting an open recipe that another filter already hid keeps it`() = runTest {
    val preferences = FakeRecipePreferencesRepository().apply { setFavorite(daiquiri, true) }
    shippedPresenter(preferences).test {
      awaitLoaded().eventSink(CatalogScreen.Event.Select(daiquiri))
      awaitLoaded { it.selectedRecipeId == daiquiri }.eventSink(CatalogScreen.Event.FiltersOpened)
      val open = awaitLoaded { it.sheet != null }
      open.eventSink(CatalogScreen.Event.FavoritesChoiceToggled)
      open.liquor("Gin")
      awaitLoaded { it.sheet?.choices?.count == 2 }.show()
      // One pane kept it open through Show; two panes then report, and the heart is removed.
      awaitLoaded { it.filter.count == 2 }.eventSink(CatalogScreen.Event.PaneCountChanged(true))
      awaitLoaded { it.showsTwoPanes }.eventSink(CatalogScreen.Event.FavoriteTapped(daiquiri))
      assertEquals(daiquiri, awaitLoaded { it.favorites.isEmpty() }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }
}

/**
 * The filters and an open sheet stay through a recreated activity and a visit to Ingredients, and are gone
 * after the process dies (REC-023). The two are simulated as [com.homebar.ingredients] does.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class CatalogFilterRestorationTest {

  @get:Rule val compose = createComposeRule()

  @Test
  fun `filters and an open sheet survive the destination leaving and are gone after process death`() {
    val presenter = shippedPresenter()
    var latest: CatalogScreen.State = CatalogScreen.State.Loading()
    var shown by mutableStateOf(true)
    val tester = StateRestorationTester(compose)
    tester.setContent {
      val holder = rememberRetainedStateHolder()
      if (shown) holder.RetainedStateProvider(Destination.RECIPES.name) { latest = presenter.present() }
    }

    fun loaded(): CatalogScreen.State.Loaded {
      compose.waitUntil(10_000) { latest is CatalogScreen.State.Loaded }
      return latest as CatalogScreen.State.Loaded
    }

    val first = loaded()
    compose.runOnIdle {
      first.eventSink(CatalogScreen.Event.SearchChanged("a"))
      first.eventSink(CatalogScreen.Event.FiltersOpened)
      first.eventSink(CatalogScreen.Event.LiquorChoiceToggled("Gin"))
      first.eventSink(CatalogScreen.Event.ShowTapped)
      first.eventSink(CatalogScreen.Event.FiltersOpened)
      first.eventSink(CatalogScreen.Event.LiquorChoiceToggled("Vodka"))
      first.eventSink(CatalogScreen.Event.IngredientQueryChanged("rum"))
    }
    compose.waitForIdle()
    val filter = loaded().filter
    val sheet = loaded().sheet!!
    assertEquals(setOf("Gin"), filter.liquors)
    assertEquals(setOf("Gin", "Vodka"), sheet.choices.liquors)

    compose.runOnIdle { shown = false }
    compose.waitForIdle()
    latest = CatalogScreen.State.Loading()
    compose.runOnIdle { shown = true }
    compose.waitForIdle()
    assertEquals(filter, loaded().filter)
    assertEquals("a", loaded().search)
    assertEquals(sheet, loaded().sheet)

    latest = CatalogScreen.State.Loading()
    tester.emulateSavedInstanceStateRestore()
    assertEquals(RecipeFilter(), loaded().filter)
    assertNull(loaded().sheet)
    assertEquals("", loaded().search)
  }
}
