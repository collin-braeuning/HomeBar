package com.homebar.ingredients

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.homebar.Destination
import com.homebar.catalog.CatalogFailure
import com.homebar.catalog.CatalogPresenter
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.RecordingDiagnostics
import com.homebar.catalog.SharedCatalog
import com.homebar.catalog.StoreOperation
import com.homebar.pantry.FakePantryRepository
import com.homebar.preferences.FakeRecipePreferencesRepository
import com.homebar.testing.awaitState
import com.homebar.testing.send
import com.slack.circuit.retained.rememberRetainedStateHolder
import com.slack.circuit.test.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

/** The three states of T043/T048, plus the ordering rule PAN-003. */
class IngredientsPresenterTest {

  private fun presenter(fixture: String) = IngredientsPresenter(
    FixtureLoader.sharedCatalog(fixture, RecordingDiagnostics()),
    FakePantryRepository(),
  )

  @Test
  fun `starts loaded when the shared load has finished`() = runTest {
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    IngredientsPresenter(catalog, FakePantryRepository()).test {
      assertTrue((awaitItem() as IngredientsScreen.State.Loaded).ingredients.isNotEmpty())
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `ingredient skips are reported once without the recipe list`() = runTest {
    val diagnostics = RecordingDiagnostics()
    val catalog = FixtureLoader.sharedCatalog("malformed-ingredient.json", diagnostics)
    IngredientsPresenter(catalog, FakePantryRepository()).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      assertTrue(awaitItem() is IngredientsScreen.State.Loaded)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf(1), diagnostics.ingredientSkips.map { it.index })
    assertEquals(listOf(listOf("category")), diagnostics.ingredientSkips.map { it.field })
    assertEquals(1, diagnostics.skips.size)
    assertTrue(diagnostics.failures.isEmpty())
  }

  @Test
  fun `a failed read is reported once without the recipe list`() = runTest {
    val diagnostics = RecordingDiagnostics()
    val catalog = FixtureLoader.sharedCatalog("not-json.json", diagnostics)
    IngredientsPresenter(catalog, FakePantryRepository()).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      assertEquals(IngredientsScreen.State.Error, awaitItem())
    }
    assertEquals(1, diagnostics.failures.size)
  }

  @Test
  fun `one failed read fails every reader and is reported once`() = runTest {
    val diagnostics = RecordingDiagnostics()
    val catalog = FixtureLoader.sharedCatalog("not-json.json", diagnostics)
    CatalogPresenter(
      catalog,
      FakePantryRepository(),
      FakeRecipePreferencesRepository(),
      openLink = {},
    ).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
    }
    IngredientsPresenter(catalog, FakePantryRepository()).test {
      assertEquals(IngredientsScreen.State.Error, awaitItem())
    }
    assertEquals(1, diagnostics.failures.size)
  }

  @Test
  fun `populated catalog reaches the loaded state in name order`() = runTest {
    presenter("valid-minimal.json").test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      val loaded = awaitItem() as IngredientsScreen.State.Loaded
      assertTrue(loaded.ingredients.isNotEmpty())
      val names = loaded.ingredients.map { normalizeIngredientName(it.name) }
      assertEquals(names.sorted(), names)
    }
  }

  @Test
  fun `a search and a category kept from before the load apply when the ingredients arrive`() = runTest {
    // "m" alone matches more than spirits, and spirits alone more than "m", so both have to apply.
    val kept = FilterCriteria(query = "m", categories = setOf(IngredientCategory.SPIRIT))
    IngredientsPresenter(
      FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics()),
      FakePantryRepository(),
      initialCriteria = kept,
    ).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      val loaded = awaitItem() as IngredientsScreen.State.Loaded
      assertEquals(kept, loaded.criteria)
      assertEquals(listOf("White rum"), loaded.ingredients.map { it.name })
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a catalog with no ingredients reaches the empty state not the error state`() = runTest {
    presenter("empty-catalog.json").test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      assertEquals(IngredientsScreen.State.Empty, awaitItem())
    }
  }

  @Test
  fun `an unreadable catalog reaches the error state`() = runTest {
    presenter("does-not-exist.json").test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      assertEquals(IngredientsScreen.State.Error, awaitItem())
    }
  }

  @Test
  fun `invalid JSON reaches the error state`() = runTest {
    presenter("not-json.json").test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      assertEquals(IngredientsScreen.State.Error, awaitItem())
    }
  }

  @Test
  fun `ordering is by normalised name, so an accented name sorts as its plain form`() = runTest {
    // Crème de Cassis precedes Creme Fraiche only because "creme de cassis" < "creme fraiche"
    // once the accent is gone. Ordered by raw name, the accented è (U+00E8) would sort last.
    val cases = filterCases()
    val expected = cases["cases"]!!.jsonArray.first { it.jsonObject["name"]!!.jsonPrimitive.content == "empty-query" }
      .jsonObject["expectedNames"]!!.jsonArray.map { it.jsonPrimitive.content }
    // Shuffled input, so the order asserted is the presenter's and not the file's.
    val shuffled = cases["ingredients"]!!.jsonArray.reversed()
    assertEquals(expected, orderedNames(shuffled))
    assertTrue(
      expected.indexOf("Crème de Cassis") < expected.indexOf("Creme Fraiche"),
    )
  }

  @Test
  fun `ordering does not follow the process locale`() = runTest {
    // Under tr_TR a locale-aware collator or lowercase() would reorder dotted and dotless i.
    val original = Locale.getDefault()
    Locale.setDefault(Locale.forLanguageTag("tr-TR"))
    try {
      val cases = filterCases()
      val expected = cases["cases"]!!.jsonArray.first { it.jsonObject["name"]!!.jsonPrimitive.content == "empty-query" }
        .jsonObject["expectedNames"]!!.jsonArray.map { it.jsonPrimitive.content }
      assertEquals(expected, orderedNames(cases["ingredients"]!!.jsonArray.reversed()))
    } finally {
      Locale.setDefault(original)
    }
  }

  private fun filterCases(): JsonObject =
    Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "filter-cases.json").readText()).jsonObject

  private suspend fun orderedNames(ingredients: List<kotlinx.serialization.json.JsonElement>): List<String> {
    val doc = buildJsonObject {
      put("schemaVersion", 11)
      put("ingredients", JsonArray(ingredients))
      put("recipes", JsonArray(emptyList()))
    }
    var names: List<String> = emptyList()
    val catalog =
      SharedCatalog(
        CatalogRepository(CatalogSource { doc.toString() }, "inline.json"),
        RecordingDiagnostics(),
      )
    IngredientsPresenter(catalog, FakePantryRepository()).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      names = (awaitItem() as IngredientsScreen.State.Loaded).ingredients.map { it.name }
    }
    return names
  }
}

/** US2/US3 transitions at the state layer, against a fake pantry (T068, T085). */
class IngredientsPantryPresenterTest {
  private class RecordingDiagnostics : com.homebar.catalog.Diagnostics {
    val orphans = mutableListOf<Int>()
    override fun recipeSkipped(record: com.homebar.catalog.SkipRecord) {}
    override fun ingredientSkipped(record: com.homebar.catalog.IngredientSkipRecord) {}
    override fun catalogFailed(failure: CatalogFailure) {}
    val failures = mutableListOf<Pair<StoreOperation, String>>()

    /** Completed by the first report of each kind: reports come from effects, after the state. */
    val orphansReported = CompletableDeferred<Unit>()
    val failureReported = CompletableDeferred<Unit>()
    override fun orphanedPantry(count: Int) {
      orphans += count
      orphansReported.complete(Unit)
    }
    override fun pantryFailed(operation: StoreOperation, errorType: String) {
      failures += operation to errorType
      failureReported.complete(Unit)
    }
  }

  private fun presenter(
    pantry: FakePantryRepository,
    diagnostics: com.homebar.catalog.Diagnostics = RecordingDiagnostics(),
  ) = IngredientsPresenter(
    FixtureLoader.sharedCatalog("valid-minimal.json", diagnostics),
    pantry,
    diagnostics,
  )

  @Test
  fun `tapping a row marks it owned and tapping again unmarks it`() = runTest {
    val pantry = FakePantryRepository()
    presenter(pantry).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val first = state.ingredients.first().id
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(first)) { first in it.owned }
      assertTrue(first in state.owned)
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(first)) { first !in it.owned }
      assertFalse(first in state.owned)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf(true, false), pantry.writes.map { it.second })
  }

  @Test
  fun `filters narrow, compose as an intersection and clear`() = runTest {
    presenter(FakePantryRepository()).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val all = state.ingredients
      state = send(state.eventSink, IngredientsScreen.Event.QueryChanged("lime")) { it.criteria.query == "lime" }
      assertTrue(state.ingredients.all { "lime" in it.name.lowercase() })
      state =
        send(state.eventSink, IngredientsScreen.Event.CategoryToggled(IngredientCategory.GARNISH)) {
          IngredientCategory.GARNISH in it.criteria.categories
        }
      assertTrue(state.ingredients.all { it.category == IngredientCategory.GARNISH })
      state = send(state.eventSink, IngredientsScreen.Event.ClearFilters) { it.criteria == FilterCriteria() }
      assertEquals(FilterCriteria(), state.criteria)
      assertEquals(all, state.ingredients)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `nothing matched and an empty bar are different messages`() = runTest {
    presenter(FakePantryRepository()).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      state = send(state.eventSink, IngredientsScreen.Event.QueryChanged("zzzz")) { it.criteria.query == "zzzz" }
      assertEquals(IngredientsScreen.Emptiness.NO_MATCHES, state.emptiness)
      state = send(state.eventSink, IngredientsScreen.Event.ClearFilters) { it.criteria == FilterCriteria() }
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      assertEquals(IngredientsScreen.Emptiness.BAR_IS_EMPTY, state.emptiness)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `an owned-only filter over an empty pantry is the empty bar, and is not no matches`() = runTest {
    // T105, PAN-012, PAN-017: the fifth presentation. Owned-only with nothing owned is BAR_IS_EMPTY; the same
    // filter once something is owned, but a query that matches none of it, is NO_MATCHES.
    val pantry = FakePantryRepository()
    presenter(pantry).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      assertTrue(state.ingredients.isEmpty())
      assertEquals(IngredientsScreen.Emptiness.BAR_IS_EMPTY, state.emptiness)

      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(false)) { !it.criteria.ownedOnly }
      assertEquals(null, state.emptiness)
      val first = state.ingredients.first().id
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(first)) { first in it.owned }
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      state = send(state.eventSink, IngredientsScreen.Event.QueryChanged("zzzz")) { it.criteria.query == "zzzz" }
      assertEquals(IngredientsScreen.Emptiness.NO_MATCHES, state.emptiness)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `two taps while the first write is in flight end not owned`() = runTest {
    // The second tap's target comes from the first tap's, not from the composed set, which has not
    // recomposed between the two calls. Taken from the composed set both would say "owned".
    val pantry = FakePantryRepository().apply { writeGate = kotlinx.coroutines.CompletableDeferred() }
    presenter(pantry).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val first = state.ingredients.first().id
      val sink = state.eventSink
      sink(IngredientsScreen.Event.ToggleOwned(first))
      sink(IngredientsScreen.Event.ToggleOwned(first))
      // The taps may cancel out before a recomposition, so wait on a filter sent after them.
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      assertFalse(first in state.owned)
      assertEquals(false, pantry.writes.last().second)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a landed write keeps the row owned until the store agrees, then follows the store`() = runTest {
    val pantry = FakePantryRepository().apply { applyWrites = false }
    presenter(pantry).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val first = state.ingredients.first().id
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(first)) { first in it.owned }
      testScheduler.advanceUntilIdle()
      // The write has returned and nothing has been emitted: a later state still has the row owned.
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      assertTrue(first in state.owned)
      pantry.emit(setOf(first))
      pantry.awaitObserved(setOf(first))
      // Two more states, so the effect that drops the override has run before the store changes.
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(false)) { !it.criteria.ownedOnly }
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      // The store agreed, so the override is gone and the store now decides.
      pantry.emit(emptySet())
      state = awaitState { first !in it.owned }
      assertFalse(first in state.owned)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `two taps that each complete with no emission still end not owned`() = runTest {
    val pantry = FakePantryRepository().apply { applyWrites = false }
    presenter(pantry).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val first = state.ingredients.first().id
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(first)) { first in it.owned }
      testScheduler.advanceUntilIdle()
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(first)) { first !in it.owned }
      assertFalse(first in state.owned)
      assertEquals(listOf(true, false), pantry.writes.map { it.second })
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `owned-only over marks for unknown ingredients alone is the empty bar`() = runTest {
    val ghost = "deadbeef-0000-4000-8000-000000000000"
    presenter(FakePantryRepository(setOf(ghost))).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      assertTrue(state.ingredients.isEmpty())
      assertTrue(state.owned.isEmpty())
      assertEquals(IngredientsScreen.Emptiness.BAR_IS_EMPTY, state.emptiness)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `an always-owned ingredient is never listed, found or counted, and a mark for it is no orphan`() = runTest {
    val water = "00000000-0000-4000-8000-000000000001"
    val gin = "00000000-0000-4000-8000-000000000002"
    val document = """{"schemaVersion":11,"recipes":[],"ingredients":[
      {"id":"$water","name":"Water","category":"other","alwaysOwned":true},
      {"id":"$gin","name":"Gin","category":"spirit"}]}"""
    val pantry = FakePantryRepository(setOf(water))
    val diagnostics = RecordingDiagnostics()
    val catalog = SharedCatalog(CatalogRepository(CatalogSource { document }), diagnostics)
    IngredientsPresenter(catalog, pantry, diagnostics).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      assertEquals(listOf(gin), state.ingredients.map { it.id })
      assertEquals(1, state.total)
      state = send(state.eventSink, IngredientsScreen.Event.QueryChanged("water")) { it.criteria.query == "water" }
      assertTrue(state.ingredients.isEmpty())
      state = send(state.eventSink, IngredientsScreen.Event.ClearFilters) { it.criteria == FilterCriteria() }
      state =
        send(state.eventSink, IngredientsScreen.Event.CategoryToggled(IngredientCategory.OTHER)) {
          IngredientCategory.OTHER in it.criteria.categories
        }
      assertTrue(state.ingredients.isEmpty())
      state = send(state.eventSink, IngredientsScreen.Event.ClearFilters) { it.criteria == FilterCriteria() }
      state = send(state.eventSink, IngredientsScreen.Event.OwnedOnlyChanged(true)) { it.criteria.ownedOnly }
      assertTrue(state.owned.isEmpty())
      assertEquals(IngredientsScreen.Emptiness.BAR_IS_EMPTY, state.emptiness)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(emptyList<Int>(), diagnostics.orphans)
    assertEquals(setOf(water), pantry.owned())
  }

  private suspend fun firstCatalogId(): String = (
    CatalogRepository(FixtureLoader.fixtures(), "valid-minimal.json").load()
      as com.homebar.catalog.CatalogLoadResult.Loaded
    )
    .ingredients.first().id

  @Test
  fun `a failed write reports it and the ingredient returns to the store's state`() = runTest {
    // Gated so the tap is seen before the write fails; otherwise the two can cancel out unseen.
    val gate = CompletableDeferred<Unit>()
    val pantry =
      FakePantryRepository().apply {
        writeFailure = IllegalStateException("disk full")
        writeGate = gate
      }
    val diagnostics = RecordingDiagnostics()
    presenter(pantry, diagnostics).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val first = state.ingredients.first().id
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(first)) { first in it.owned }
      gate.complete(Unit)
      state = awaitState { first !in it.owned }
      assertTrue(state.owned.isEmpty())
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf(StoreOperation.WRITE to "IllegalStateException"), diagnostics.failures)
  }

  @Test
  fun `a failed write clears only its own ingredient`() = runTest {
    val pantry = FakePantryRepository()
    val diagnostics = RecordingDiagnostics()
    presenter(pantry, diagnostics).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val (a, b) = state.ingredients.take(2).map { it.id }
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(a)) { a in it.owned }
      assertTrue(a in state.owned)
      val gate = CompletableDeferred<Unit>()
      pantry.writeGate = gate
      pantry.writeFailure = IllegalStateException("disk full")
      state = send(state.eventSink, IngredientsScreen.Event.ToggleOwned(b)) { b in it.owned }
      gate.complete(Unit)
      state = awaitState { b !in it.owned }
      assertTrue(a in state.owned)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a failed observation reports it and keeps the last owned set`() = runTest {
    val owned = firstCatalogId()
    val pantry = FakePantryRepository(setOf(owned)).apply { observeFailure = java.io.IOException("gone") }
    val diagnostics = RecordingDiagnostics()
    presenter(pantry, diagnostics).test {
      awaitItem()
      var state = awaitItem() as IngredientsScreen.State.Loaded
      while (owned !in state.owned) state = awaitItem() as IngredientsScreen.State.Loaded
      diagnostics.failureReported.await()
      assertEquals(setOf(owned), state.owned)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf(StoreOperation.OBSERVE to "IOException"), diagnostics.failures)
  }

  @Test
  fun `P13 a mark for an ingredient the catalog lacks is hidden, kept and reported`() = runTest {
    val ghost = "deadbeef-0000-4000-8000-000000000000"
    val pantry = FakePantryRepository(setOf(ghost))
    val diagnostics = RecordingDiagnostics()
    presenter(pantry, diagnostics).test {
      awaitItem()
      val state = awaitItem() as IngredientsScreen.State.Loaded
      diagnostics.orphansReported.await()
      assertTrue(state.ingredients.none { it.id == ghost })
      assertTrue(ghost in pantry.owned())
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf(1), diagnostics.orphans)
  }
}

/**
 * T097, PAN-034, closing audit item F. Filters are kept while the destination is away and are gone
 * after the process dies.
 *
 * The manifest declares most configuration changes as handled, so a real rotation, fold or resize
 * never recreates the activity and never reaches this code. Two things are simulated instead:
 *
 * 1. The destination leaving composition and returning (the case a rotation-safe retained value
 *    alone does not cover), by hiding and re-showing a [RetainedStateHolder] entry keyed as
 *    RootUi keys it.
 * 2. Process death and a cold start, by [StateRestorationTester.emulateSavedInstanceStateRestore],
 *    which disposes the composition and rebuilds it from saved instance state only. Retained state
 *    does not cross it, so the criteria must be back to defaults. This is the part that holds
 *    Android to iOS's behaviour; a `rememberSaveable` criteria would fail it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class IngredientsFilterRestorationTest {

  @get:Rule val compose = createComposeRule()

  @Test
  fun `filters survive the destination leaving and are gone after process death`() {
    val presenter =
      IngredientsPresenter(
        FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics()),
        FakePantryRepository(),
      )
    var latest: IngredientsScreen.State = IngredientsScreen.State.Loading
    var shown by mutableStateOf(true)
    val tester = StateRestorationTester(compose)
    tester.setContent {
      val holder = rememberRetainedStateHolder()
      if (shown) holder.RetainedStateProvider(Destination.INGREDIENTS.name) { latest = presenter.present() }
    }
    compose.waitUntil(10_000) { latest is IngredientsScreen.State.Loaded }

    compose.runOnIdle {
      val sink = (latest as IngredientsScreen.State.Loaded).eventSink
      sink(IngredientsScreen.Event.QueryChanged("lime"))
      sink(IngredientsScreen.Event.CategoryToggled(IngredientCategory.GARNISH))
      sink(IngredientsScreen.Event.OwnedOnlyChanged(true))
    }
    compose.waitForIdle()
    val expected =
      FilterCriteria(query = "lime", categories = setOf(IngredientCategory.GARNISH), ownedOnly = true)
    assertEquals(expected, (latest as IngredientsScreen.State.Loaded).criteria)

    // The destination leaves composition and comes back: the filters are still applied.
    compose.runOnIdle { shown = false }
    compose.waitForIdle()
    latest = IngredientsScreen.State.Loading
    compose.runOnIdle { shown = true }
    compose.waitForIdle()
    compose.waitUntil(10_000) { latest is IngredientsScreen.State.Loaded }
    assertEquals(expected, (latest as IngredientsScreen.State.Loaded).criteria)

    // Process death: only saved instance state comes back, and the criteria are not in it.
    latest = IngredientsScreen.State.Loading
    tester.emulateSavedInstanceStateRestore()
    compose.waitUntil(10_000) { latest is IngredientsScreen.State.Loaded }
    assertEquals(FilterCriteria(), (latest as IngredientsScreen.State.Loaded).criteria)
  }
}
