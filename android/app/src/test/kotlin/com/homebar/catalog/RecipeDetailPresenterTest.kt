package com.homebar.catalog

import com.homebar.match.MatchGroup
import com.homebar.match.MatchPolicy
import com.homebar.pantry.FakePantryRepository
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.FakeRecipePreferencesRepository
import com.homebar.preferences.InMemoryRecipePreferencesRepository
import com.homebar.preferences.RecipePreferences
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.testing.awaitState
import com.homebar.units.DisplayUnit
import com.slack.circuit.test.CircuitReceiveTurbine
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    pantry: PantryRepository = FakePantryRepository(),
    preferences: RecipePreferencesRepository = FakeRecipePreferencesRepository(),
    openLink: (String) -> Unit = {},
  ) =
    RecipeDetailPresenter(
      recipeId,
      FixtureLoader.sharedCatalog(fixture, RecordingDiagnostics()),
      pantry,
      preferences,
      navigator,
      openLink,
    )

  @Test
  fun `starts loaded when the shared load has finished`() = runTest {
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    RecipeDetailPresenter(
      daiquiri,
      catalog,
      FakePantryRepository(),
      FakeRecipePreferencesRepository(),
      FakeNavigator(CatalogScreen, RecipeDetailScreen(daiquiri)),
      openLink = {},
    )
      .test {
        assertEquals("Daiquiri", (awaitItem() as RecipeDetailScreen.State.Loaded).recipe.name)
        cancelAndIgnoreRemainingEvents() // the owned set may arrive as a second Loaded
      }
  }

  @Test
  fun `a skipped recipe is unavailable and adds no report`() = runTest {
    val diagnostics = RecordingDiagnostics()
    val catalog = FixtureLoader.sharedCatalog("one-malformed-entry.json", diagnostics)
    CatalogPresenter(
      catalog,
      FakePantryRepository(),
      FakeRecipePreferencesRepository(),
      FakeNavigator(CatalogScreen),
    ).test {
      assertEquals(CatalogScreen.State.Loading, awaitItem())
      assertTrue(awaitItem() is CatalogScreen.State.Loaded)
    }
    RecipeDetailPresenter(
      skippedBroken,
      catalog,
      FakePantryRepository(),
      FakeRecipePreferencesRepository(),
      FakeNavigator(CatalogScreen, RecipeDetailScreen(skippedBroken)),
      openLink = {},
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
        loaded.recipe.ingredients.map { it.displayText(loaded.ingredientNames, DisplayUnit.ML, null) },
      )
    }
  }

  @Test
  fun `the recipe's whole source reaches detail state`() = runTest {
    presenter("1b4e28ba-2fa1-11d2-883f-0016d3cca427").test {
      assertEquals(
        RecipeSource("IBA Official Cocktails", "2023", "The Unforgettables"),
        awaitState<RecipeDetailScreen.State.Loaded>().recipe.source,
      )
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `tapping the source opens exactly the recipe's address, once`() = runTest {
    val opened = mutableListOf<String>()
    presenter("1b4e28ba-2fa1-11d2-883f-0016d3cca427", "source-fields.json", openLink = { opened += it }).test {
      awaitState<RecipeDetailScreen.State.Loaded>().eventSink(RecipeDetailScreen.Event.SourceTapped)
      assertEquals(listOf("https://iba-world.com/cocktails/all-cocktails/"), opened)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a source with no address opens nothing`() =
    runTest { assertTapOpensNothing("2b4e28ba-2fa1-11d2-883f-0016d3cca427") }

  @Test
  fun `a recipe with no source opens nothing`() =
    runTest { assertTapOpensNothing("3b4e28ba-2fa1-11d2-883f-0016d3cca427") }

  private suspend fun assertTapOpensNothing(recipeId: String) {
    val opened = mutableListOf<String>()
    presenter(recipeId, "source-fields.json", openLink = { opened += it }).test {
      awaitState<RecipeDetailScreen.State.Loaded>().eventSink(RecipeDetailScreen.Event.SourceTapped)
      assertEquals(emptyList<String>(), opened)
      cancelAndIgnoreRemainingEvents()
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

  // ---- REC-033 to REC-035: per-line ownership and the status line ----

  /** Never emits: unlike [FakePantryRepository], whose hot `MutableStateFlow` has a value the
   * instant collection starts, this represents the owned set genuinely not having arrived yet. */
  private class NeverEmittingPantryRepository : PantryRepository {
    override fun observeOwned(): Flow<Set<String>> = flow { }

    override suspend fun owned(): Set<String> = error("not used")

    override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean = error("not used")
  }

  @Test
  fun `the pantry unread shows no ownership on any line`() = runTest {
    presenter(daiquiri, pantry = NeverEmittingPantryRepository()).test {
      awaitItem()
      val loaded = awaitItem() as RecipeDetailScreen.State.Loaded
      assertEquals(null, loaded.owned)
      assertEquals(null, loaded.group)
    }
  }

  @Test
  fun `owning every required ingredient reaches the ready group with the marked line unowned`() = runTest {
    // valid-minimal.json's Negroni: Gin, Campari and Sweet vermouth are required; its Lime line
    // is marked optional, so Ready does not require owning it.
    val gin = "a1000000-0000-4000-8000-000000000005"
    val campari = "a1000000-0000-4000-8000-000000000006"
    val sweetVermouth = "a1000000-0000-4000-8000-000000000007"
    val lime = "a1000000-0000-4000-8000-000000000004"
    val pantry = FakePantryRepository(setOf(gin, campari, sweetVermouth))
    presenter("1b4e28ba-2fa1-11d2-883f-0016d3cca427", pantry = pantry).test {
      awaitItem() // Loading
      val loaded = awaitItem() as RecipeDetailScreen.State.Loaded
      assertEquals(setOf(gin, campari, sweetVermouth), loaded.owned)
      assertEquals(
        listOf(lime),
        loaded.recipe.ingredients.filter(MatchPolicy::isOptional).map { it.ingredientId },
      )
      assertEquals(MatchGroup.READY, loaded.group)
    }
  }

  // ---- REC-041, REC-042: the display unit (008 US2) ----

  private suspend fun CircuitReceiveTurbine<RecipeDetailScreen.State>.awaitUnit(unit: DisplayUnit) =
    awaitState<RecipeDetailScreen.State.Loaded> { it.unit == unit }

  private fun RecipeDetailScreen.State.Loaded.choose(unit: DisplayUnit) =
    eventSink(RecipeDetailScreen.Event.UnitChosen(unit))

  @Test
  fun `the unit is oz before any choice, and choosing ml writes once`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter(daiquiri, preferences = preferences).test {
      val loaded = awaitState<RecipeDetailScreen.State.Loaded>()
      assertEquals(DisplayUnit.OZ, loaded.unit)
      assertTrue(loaded.showsUnitControl)

      loaded.choose(DisplayUnit.ML)
      awaitUnit(DisplayUnit.ML)
      assertEquals(listOf("unit ml"), preferences.dao.writes)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `choosing the saved unit again writes nothing`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setUnit(DisplayUnit.ML)
    presenter(daiquiri, preferences = preferences).test {
      awaitUnit(DisplayUnit.ML).choose(DisplayUnit.ML)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf("unit ml"), preferences.dao.writes)
  }

  @Test
  fun `two quick choices leave the last, even before the first is shown`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setUnit(DisplayUnit.ML)
    presenter(daiquiri, preferences = preferences).test {
      val loaded = awaitState<RecipeDetailScreen.State.Loaded>()
      // Both from the same state: the second choice is the unit that state still shows.
      loaded.choose(DisplayUnit.OZ)
      loaded.choose(DisplayUnit.ML)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(DisplayUnit.ML, preferences.unit())
    assertEquals(listOf("unit ml", "unit oz", "unit ml"), preferences.dao.writes)
  }

  @Test
  fun `a failed write keeps the chosen unit, also after a favorite is saved`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    val gate = CompletableDeferred<Unit>().also { preferences.dao.gates.add(it) }
    presenter(daiquiri, preferences = preferences).test {
      awaitState<RecipeDetailScreen.State.Loaded>().choose(DisplayUnit.ML)
      awaitUnit(DisplayUnit.ML)

      gate.completeExceptionally(IllegalStateException("disk"))
      // Returns only once the failed write has been dealt with.
      preferences.setFavorite(daiquiri, true)

      assertEquals(DisplayUnit.ML, awaitFavorite(true).unit)
      assertEquals(DisplayUnit.ML, preferences.current()?.unit)
      assertNull(preferences.unit())
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the unit is restored from what was saved`() = runTest {
    val preferences = InMemoryRecipePreferencesRepository(RecipePreferences(unit = DisplayUnit.PARTS))
    presenter(daiquiri, preferences = preferences).test {
      awaitUnit(DisplayUnit.PARTS)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the first loaded state is already in the saved unit`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setUnit(DisplayUnit.ML)
    preferences.observe().first() // read once, as the list's observation has by now
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    RecipeDetailPresenter(
      daiquiri,
      catalog,
      FakePantryRepository(),
      preferences,
      FakeNavigator(CatalogScreen, RecipeDetailScreen(daiquiri)),
      openLink = {},
    )
      .test {
        assertEquals(DisplayUnit.ML, (awaitItem() as RecipeDetailScreen.State.Loaded).unit)
        cancelAndIgnoreRemainingEvents()
      }
  }

  @Test
  fun `a choice made after the first read failed still shows`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.dao.readFailure = IllegalStateException("disk")
    presenter(daiquiri, preferences = preferences).test {
      val loaded = awaitState<RecipeDetailScreen.State.Loaded>()
      preferences.dao.readFailure = null
      loaded.choose(DisplayUnit.ML)
      awaitUnit(DisplayUnit.ML)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a store that cannot be read leaves the recipe in oz`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.dao.readFailure = IllegalStateException("disk")
    presenter(daiquiri, preferences = preferences).test {
      assertEquals(DisplayUnit.OZ, awaitState<RecipeDetailScreen.State.Loaded>().unit)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a recipe with no volume lines offers no unit control`() = runTest {
    val gin = "a1000000-0000-4000-8000-000000000001"
    val recipe = "1b4e28ba-2fa1-11d2-883f-0016d3cca427"
    val document =
      """
      {"schemaVersion": 5,
       "ingredients": [{"id": "$gin", "name": "Gin", "category": "spirit"}],
       "recipes": [{"id": "$recipe", "name": "Counted", "descriptor": "No volumes",
         "source": {"name": "HomeBar"},
         "ingredients": [{"ingredientId": "$gin", "amount": 2, "unit": "dash"},
                         {"ingredientId": "$gin", "amount": 8}],
         "steps": [], "updatedAt": "2026-12-23T00:00:00Z", "deletedAt": null, "ownerId": null}]}
      """
    val catalog =
      SharedCatalog(CatalogRepository(CatalogSource { document }, "inline.json"), RecordingDiagnostics())
    RecipeDetailPresenter(
      recipe,
      catalog,
      FakePantryRepository(),
      FakeRecipePreferencesRepository(),
      FakeNavigator(CatalogScreen, RecipeDetailScreen(recipe)),
      openLink = {},
    )
      .test {
        assertFalse(awaitState<RecipeDetailScreen.State.Loaded>().showsUnitControl)
        cancelAndIgnoreRemainingEvents()
      }
  }

  @Test
  fun `choosing ml on one recipe changes the list and the next recipe opened`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter(daiquiri, preferences = preferences).test {
      awaitState<RecipeDetailScreen.State.Loaded>().choose(DisplayUnit.ML)
      awaitUnit(DisplayUnit.ML)
      cancelAndIgnoreRemainingEvents()
    }
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    CatalogPresenter(catalog, FakePantryRepository(), preferences, FakeNavigator(CatalogScreen)).test {
      awaitState<CatalogScreen.State.Loaded> { it.unit == DisplayUnit.ML }
      cancelAndIgnoreRemainingEvents()
    }
    presenter("1b4e28ba-2fa1-11d2-883f-0016d3cca427", preferences = preferences).test {
      awaitUnit(DisplayUnit.ML)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- REC-044 to REC-048: the quantity (014) ----

  private suspend fun CircuitReceiveTurbine<RecipeDetailScreen.State>.awaitQuantity(quantity: Int) =
    awaitState<RecipeDetailScreen.State.Loaded> { it.quantity == quantity }

  private fun RecipeDetailScreen.State.Loaded.increase() = eventSink(RecipeDetailScreen.Event.QuantityIncreased)

  private fun RecipeDetailScreen.State.Loaded.decrease() = eventSink(RecipeDetailScreen.Event.QuantityDecreased)

  private fun seededPresenter(initialQuantity: Int) = RecipeDetailPresenter(
    daiquiri,
    FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics()),
    FakePantryRepository(),
    FakeRecipePreferencesRepository(),
    FakeNavigator(CatalogScreen, RecipeDetailScreen(daiquiri)),
    openLink = {},
    initialQuantity = initialQuantity,
  )

  @Test
  fun `a recipe opens at one drink, which cannot be decreased`() = runTest {
    presenter(daiquiri).test {
      val loaded = awaitState<RecipeDetailScreen.State.Loaded>()
      assertEquals(1, loaded.quantity)
      assertTrue(loaded.showsQuantityControl)
      assertFalse(loaded.canDecrease)
      assertTrue(loaded.canIncrease)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the quantity goes up to 4 and down to 1, and no further`() = runTest {
    presenter(daiquiri).test {
      var state = awaitState<RecipeDetailScreen.State.Loaded>()
      for (quantity in 2..4) {
        state.increase()
        state = awaitQuantity(quantity)
      }
      assertTrue(state.canDecrease)
      assertFalse(state.canIncrease)
      // Past the bound, then one step back: 3 shows the extra tap was not counted.
      state.increase()
      state.decrease()
      state = awaitQuantity(3)
      for (quantity in 2 downTo 1) {
        state.decrease()
        state = awaitQuantity(quantity)
      }
      state.decrease()
      state.increase()
      awaitQuantity(2)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `choosing a unit and tapping the heart keep the quantity`() = runTest {
    presenter(daiquiri).test {
      awaitState<RecipeDetailScreen.State.Loaded>().increase()
      awaitQuantity(2).choose(DisplayUnit.ML)
      val inMillilitres = awaitUnit(DisplayUnit.ML)
      assertEquals(2, inMillilitres.quantity)
      inMillilitres.tapHeart()
      assertEquals(2, awaitFavorite(true).quantity)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `an initial quantity seeds the detail and is held within 1 to 4`() = runTest {
    for ((given, shown) in listOf(3 to 3, 0 to 1, 9 to 4)) {
      seededPresenter(given).test {
        assertEquals(shown, awaitState<RecipeDetailScreen.State.Loaded>().quantity)
        cancelAndIgnoreRemainingEvents()
      }
    }
  }

  @Test
  fun `a recipe with no amounts offers no quantity control, and one with counts does`() = runTest {
    val gin = "a1000000-0000-4000-8000-000000000001"
    val recipe = "1b4e28ba-2fa1-11d2-883f-0016d3cca427"
    for ((line, shows) in listOf("" to false, """, "amount": 8""" to true)) {
      val document =
        """
        {"schemaVersion": 5,
         "ingredients": [{"id": "$gin", "name": "Gin", "category": "spirit"}],
         "recipes": [{"id": "$recipe", "name": "Inline", "descriptor": "No volumes",
           "source": {"name": "HomeBar"},
           "ingredients": [{"ingredientId": "$gin"$line}],
           "steps": [], "updatedAt": "2026-12-23T00:00:00Z", "deletedAt": null, "ownerId": null}]}
        """
      val catalog =
        SharedCatalog(CatalogRepository(CatalogSource { document }, "inline.json"), RecordingDiagnostics())
      RecipeDetailPresenter(
        recipe,
        catalog,
        FakePantryRepository(),
        FakeRecipePreferencesRepository(),
        FakeNavigator(CatalogScreen, RecipeDetailScreen(recipe)),
        openLink = {},
      )
        .test {
          val loaded = awaitState<RecipeDetailScreen.State.Loaded>()
          assertEquals(shows, loaded.showsQuantityControl)
          assertFalse(loaded.showsUnitControl)
          cancelAndIgnoreRemainingEvents()
        }
    }
  }

  // ---- REC-038: the favorite on detail (008 US3) ----

  private fun RecipeDetailScreen.State.Loaded.tapHeart() = eventSink(RecipeDetailScreen.Event.FavoriteTapped)

  private suspend fun CircuitReceiveTurbine<RecipeDetailScreen.State>.awaitFavorite(favorite: Boolean) =
    awaitState<RecipeDetailScreen.State.Loaded> { it.isFavorite == favorite }

  @Test
  fun `the heart on detail changes the favorite at once and writes once`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter(daiquiri, preferences = preferences).test {
      val loaded = awaitState<RecipeDetailScreen.State.Loaded>()
      assertFalse(loaded.isFavorite)
      loaded.tapHeart()
      awaitFavorite(true)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf("favorite $daiquiri"), preferences.dao.writes)
  }

  @Test
  fun `two quick taps on the detail heart end where they started`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter(daiquiri, preferences = preferences).test {
      val loaded = awaitState<RecipeDetailScreen.State.Loaded>()
      loaded.tapHeart()
      loaded.tapHeart()
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(emptySet<String>(), preferences.favorites())
  }

  @Test
  fun `a failed favorite write keeps the heart, also after the unit is saved`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    val gate = CompletableDeferred<Unit>().also { preferences.dao.gates.add(it) }
    presenter(daiquiri, preferences = preferences).test {
      awaitState<RecipeDetailScreen.State.Loaded>().tapHeart()
      awaitFavorite(true)

      gate.completeExceptionally(IllegalStateException("disk"))
      preferences.setUnit(DisplayUnit.PARTS)

      assertTrue(awaitUnit(DisplayUnit.PARTS).isFavorite)
      assertEquals(emptySet<String>(), preferences.favorites())
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a failed unfavorite write keeps the heart off`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setFavorite(daiquiri, true)
    preferences.dao.writeFailure = IllegalStateException("disk")
    presenter(daiquiri, preferences = preferences).test {
      awaitFavorite(true).tapHeart()
      awaitFavorite(false)
      preferences.dao.writeFailure = null
      preferences.setUnit(DisplayUnit.PARTS)

      assertFalse(awaitUnit(DisplayUnit.PARTS).isFavorite)
      assertEquals(setOf(daiquiri), preferences.favorites())
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the first loaded state already knows the favorite, and unfavoriting stays on the recipe`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setFavorite(daiquiri, true)
    preferences.observe().first()
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    val navigator = FakeNavigator(CatalogScreen, RecipeDetailScreen(daiquiri))
    RecipeDetailPresenter(daiquiri, catalog, FakePantryRepository(), preferences, navigator, openLink = {}).test {
      val first = awaitItem() as RecipeDetailScreen.State.Loaded
      assertTrue(first.isFavorite)
      first.tapHeart()
      assertEquals("Daiquiri", awaitFavorite(false).recipe.name)
      navigator.expectNoPopEvents()
      cancelAndIgnoreRemainingEvents()
    }
  }
}
