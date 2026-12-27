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

/** The open recipe (REC-031 to REC-058): unit, favorite, quantity, source, ownership and status. */
class OpenRecipePresenterTest {

  private val daiquiri = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
  private val negroni = "1b4e28ba-2fa1-11d2-883f-0016d3cca427"
  private val gin = "a1000000-0000-4000-8000-000000000001"

  private fun presenter(
    fixture: String = "valid-minimal.json",
    pantry: PantryRepository = FakePantryRepository(),
    preferences: RecipePreferencesRepository = FakeRecipePreferencesRepository(),
    openLink: (String) -> Unit = {},
    startRecipeId: String? = null,
    startQuantity: Int = 1,
    catalog: SharedCatalog = FixtureLoader.sharedCatalog(fixture, RecordingDiagnostics()),
  ) = CatalogPresenter(
    catalog,
    pantry,
    preferences,
    openLink,
    startRecipeId,
    startQuantity = startQuantity,
  )

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.awaitLoaded(
    expected: (CatalogScreen.State.Loaded) -> Boolean = { true },
  ) = awaitState<CatalogScreen.State.Loaded>(expected)

  /** Selects [id] and waits for it to be the open recipe. */
  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.open(id: String): CatalogScreen.State.Loaded {
    awaitLoaded().eventSink(CatalogScreen.Event.Select(id))
    return awaitLoaded { it.openRecipe?.recipe?.id == id }
  }

  private val CatalogScreen.State.Loaded.recipe: OpenRecipe get() = openRecipe!!

  private val CatalogScreen.State.Loaded.isFavorite: Boolean get() = recipe.recipe.id in favorites

  @Test
  fun `a known id opens the recipe`() = runTest {
    presenter().test {
      val loaded = open(daiquiri)
      assertEquals("Daiquiri", loaded.recipe.recipe.name)
      // The name on a line comes from the resolved catalog entry, never from the line.
      assertEquals(
        listOf("60 ml White rum", "25 ml Lime juice", "20 ml Simple syrup", "Lime wheel"),
        loaded.recipe.recipe.ingredients.map { it.displayText(loaded.ingredientNames, DisplayUnit.ML, null) },
      )
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the recipe's whole source reaches the state`() = runTest {
    presenter().test {
      assertEquals(
        RecipeSource("IBA Official Cocktails", "2023", "The Unforgettables"),
        open(negroni).recipe.recipe.source,
      )
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `tapping the source opens exactly the recipe's address, once`() = runTest {
    val opened = mutableListOf<String>()
    presenter("source-fields.json", openLink = { opened += it }).test {
      open(negroni).eventSink(CatalogScreen.Event.SourceTapped)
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
    presenter("source-fields.json", openLink = { opened += it }).test {
      open(recipeId).eventSink(CatalogScreen.Event.SourceTapped)
      assertEquals(emptyList<String>(), opened)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- REC-033 to REC-035: per-line ownership and the status line ----

  /** Never emits: the owned set genuinely has not arrived yet. */
  private class NeverEmittingPantryRepository : PantryRepository {
    override fun observeOwned(): Flow<Set<String>> = flow { }

    override suspend fun owned(): Set<String> = error("not used")

    override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean = error("not used")
  }

  @Test
  fun `the pantry unread shows no ownership on any line`() = runTest {
    presenter(pantry = NeverEmittingPantryRepository()).test {
      val loaded = open(daiquiri)
      assertNull(loaded.recipe.owned)
      assertNull(loaded.recipe.group)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `owning every required ingredient reaches the ready group with the marked line unowned`() = runTest {
    // valid-minimal.json's Negroni: Gin, Campari and Sweet vermouth are required; its Lime line
    // is marked optional, so Ready does not require owning it.
    val ginId = "a1000000-0000-4000-8000-000000000005"
    val campari = "a1000000-0000-4000-8000-000000000006"
    val sweetVermouth = "a1000000-0000-4000-8000-000000000007"
    val lime = "a1000000-0000-4000-8000-000000000004"
    val pantry = FakePantryRepository(setOf(ginId, campari, sweetVermouth))
    presenter(pantry = pantry).test {
      awaitLoaded { it.match != null }.eventSink(CatalogScreen.Event.Select(negroni))
      val open = awaitLoaded { it.openRecipe?.group != null }.recipe
      assertEquals(setOf(ginId, campari, sweetVermouth), open.owned)
      assertEquals(listOf(lime), open.recipe.ingredients.filter(MatchPolicy::isOptional).map { it.ingredientId })
      assertEquals(MatchGroup.READY, open.group)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- REC-041, REC-042: the display unit ----

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.awaitUnit(unit: DisplayUnit) =
    awaitLoaded { it.unit == unit && it.openRecipe != null }

  private fun CatalogScreen.State.Loaded.choose(unit: DisplayUnit) =
    eventSink(CatalogScreen.Event.UnitChosen(unit))

  @Test
  fun `the unit is oz before any choice, and choosing ml writes once`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter(preferences = preferences).test {
      val loaded = open(daiquiri)
      assertEquals(DisplayUnit.OZ, loaded.unit)
      assertTrue(loaded.recipe.showsUnitControl)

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
    presenter(preferences = preferences).test {
      val opened = open(daiquiri)
      assertEquals(DisplayUnit.ML, opened.unit)
      opened.choose(DisplayUnit.ML)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf("unit ml"), preferences.dao.writes)
  }

  @Test
  fun `two quick choices leave the last, even before the first is shown`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setUnit(DisplayUnit.ML)
    presenter(preferences = preferences).test {
      val loaded = open(daiquiri)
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
    presenter(preferences = preferences).test {
      open(daiquiri).choose(DisplayUnit.ML)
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
    presenter(preferences = preferences, startRecipeId = daiquiri).test {
      awaitUnit(DisplayUnit.PARTS)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the first loaded state is already in the saved unit`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setUnit(DisplayUnit.ML)
    preferences.observe().first() // read once, as an earlier observation has by now
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    presenter(preferences = preferences, catalog = catalog).test {
      assertEquals(DisplayUnit.ML, (awaitItem() as CatalogScreen.State.Loaded).unit)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a choice made after the first read failed still shows`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.dao.readFailure = IllegalStateException("disk")
    presenter(preferences = preferences).test {
      val loaded = open(daiquiri)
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
    presenter(preferences = preferences).test {
      assertEquals(DisplayUnit.OZ, open(daiquiri).unit)
      cancelAndIgnoreRemainingEvents()
    }
  }

  private fun inline(line: String, name: String): SharedCatalog {
    val document =
      """
      {"schemaVersion": 5,
       "ingredients": [{"id": "$gin", "name": "Gin", "category": "spirit"}],
       "recipes": [{"id": "$negroni", "name": "$name", "descriptor": "No volumes",
         "source": {"name": "HomeBar"},
         "ingredients": [$line],
         "steps": [], "updatedAt": "2026-12-23T00:00:00Z", "deletedAt": null, "ownerId": null}]}
      """
    return SharedCatalog(CatalogRepository(CatalogSource { document }, "inline.json"), RecordingDiagnostics())
  }

  @Test
  fun `a recipe with no volume lines offers no unit control`() = runTest {
    val lines =
      """{"ingredientId": "$gin", "amount": 2, "unit": "dash"}, {"ingredientId": "$gin", "amount": 8}"""
    presenter(catalog = inline(lines, "Counted")).test {
      assertFalse(open(negroni).recipe.showsUnitControl)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `choosing ml on one recipe changes the list and the next recipe opened`() = runTest {
    presenter().test {
      open(daiquiri).choose(DisplayUnit.ML)
      val chosen = awaitUnit(DisplayUnit.ML)
      chosen.eventSink(CatalogScreen.Event.Select(negroni))
      assertEquals(DisplayUnit.ML, awaitLoaded { it.selectedRecipeId == negroni }.unit)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- REC-044 to REC-048: the quantity ----

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.awaitQuantity(quantity: Int) =
    awaitLoaded { it.openRecipe?.quantity == quantity }

  private fun CatalogScreen.State.Loaded.increase() = eventSink(CatalogScreen.Event.QuantityIncreased)

  private fun CatalogScreen.State.Loaded.decrease() = eventSink(CatalogScreen.Event.QuantityDecreased)

  @Test
  fun `a recipe opens at one drink, which cannot be decreased`() = runTest {
    presenter().test {
      val open = open(daiquiri).recipe
      assertEquals(1, open.quantity)
      assertTrue(open.showsQuantityControl)
      assertFalse(open.canDecrease)
      assertTrue(open.canIncrease)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the quantity goes up to 4 and down to 1, and no further`() = runTest {
    presenter().test {
      var state = open(daiquiri)
      for (quantity in 2..4) {
        state.increase()
        state = awaitQuantity(quantity)
      }
      assertTrue(state.recipe.canDecrease)
      assertFalse(state.recipe.canIncrease)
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
    presenter().test {
      open(daiquiri).increase()
      awaitQuantity(2).choose(DisplayUnit.ML)
      val inMillilitres = awaitUnit(DisplayUnit.ML)
      assertEquals(2, inMillilitres.recipe.quantity)
      inMillilitres.tapHeart()
      assertEquals(2, awaitFavorite(true).recipe.quantity)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a start quantity seeds the recipe and is held within 1 to 4`() = runTest {
    for ((given, shown) in listOf(3 to 3, 0 to 1, 9 to 4)) {
      presenter(startRecipeId = daiquiri, startQuantity = given).test {
        assertEquals(shown, awaitLoaded { it.openRecipe != null }.recipe.quantity)
        cancelAndIgnoreRemainingEvents()
      }
    }
  }

  @Test
  fun `a recipe with no amounts offers no quantity control, and one with counts does`() = runTest {
    for ((amount, shows) in listOf("" to false, """, "amount": 8""" to true)) {
      presenter(catalog = inline("""{"ingredientId": "$gin"$amount}""", "Inline")).test {
        val open = open(negroni).recipe
        assertEquals(shows, open.showsQuantityControl)
        assertFalse(open.showsUnitControl)
        cancelAndIgnoreRemainingEvents()
      }
    }
  }

  // ---- REC-038: the favorite on the recipe ----

  private fun CatalogScreen.State.Loaded.tapHeart() =
    eventSink(CatalogScreen.Event.FavoriteTapped(recipe.recipe.id))

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.awaitFavorite(favorite: Boolean) =
    awaitLoaded { it.openRecipe != null && it.isFavorite == favorite }

  @Test
  fun `the recipe's heart changes the favorite at once and writes once`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter(preferences = preferences).test {
      val loaded = open(daiquiri)
      assertFalse(loaded.isFavorite)
      loaded.tapHeart()
      awaitFavorite(true)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf("favorite $daiquiri"), preferences.dao.writes)
  }

  @Test
  fun `two quick taps on the recipe's heart end where they started`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter(preferences = preferences).test {
      val loaded = open(daiquiri)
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
    presenter(preferences = preferences).test {
      open(daiquiri).tapHeart()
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
    presenter(preferences = preferences).test {
      val opened = open(daiquiri)
      assertTrue(opened.isFavorite)
      opened.tapHeart()
      awaitFavorite(false)
      preferences.dao.writeFailure = null
      preferences.setUnit(DisplayUnit.PARTS)

      assertFalse(awaitUnit(DisplayUnit.PARTS).isFavorite)
      assertEquals(setOf(daiquiri), preferences.favorites())
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the first loaded state already knows the favorite, and unfavoriting keeps the recipe open`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    preferences.setFavorite(daiquiri, true)
    preferences.observe().first()
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    presenter(preferences = preferences, catalog = catalog).test {
      val first = awaitItem() as CatalogScreen.State.Loaded
      assertTrue(daiquiri in first.favorites)
      first.eventSink(CatalogScreen.Event.Select(daiquiri))
      awaitFavorite(true).tapHeart()
      assertEquals("Daiquiri", awaitFavorite(false).recipe.recipe.name)
      cancelAndIgnoreRemainingEvents()
    }
  }
}
