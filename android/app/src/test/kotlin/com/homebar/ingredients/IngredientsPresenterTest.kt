package com.homebar.ingredients

import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.FixtureLoader
import com.homebar.pantry.FakePantryRepository
import com.slack.circuit.test.test
import java.io.File
import java.util.Locale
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
import org.junit.Test

/** The three states of T043/T048, plus the ordering rule of `filtering.md#ordering`. */
class IngredientsPresenterTest {

  private fun presenter(fixture: String) =
    IngredientsPresenter(CatalogRepository(FixtureLoader.fixtures(), fixture), FakePantryRepository())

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
      expected.indexOf("Crème de Cassis") < expected.indexOf("Creme Fraiche")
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
      put("schemaVersion", 2)
      put("ingredients", JsonArray(ingredients))
      put("recipes", JsonArray(emptyList()))
    }
    var names: List<String> = emptyList()
    IngredientsPresenter(CatalogRepository(CatalogSource { doc.toString() }, "inline.json"), FakePantryRepository()).test {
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
    override fun catalogFailed(reason: String) {}
    override fun orphanedPantry(count: Int) { orphans += count }
  }

  private fun presenter(pantry: FakePantryRepository, diagnostics: com.homebar.catalog.Diagnostics = RecordingDiagnostics()) =
    IngredientsPresenter(CatalogRepository(FixtureLoader.fixtures(), "valid-minimal.json"), pantry, diagnostics)

  @Test
  fun `tapping a row marks it owned and tapping again unmarks it`() = runTest {
    val pantry = FakePantryRepository()
    presenter(pantry).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      var state = awaitItem() as IngredientsScreen.State.Loaded
      val first = state.ingredients.first().id
      state.eventSink(IngredientsScreen.Event.ToggleOwned(first))
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
      assertTrue(first in state.owned)
      state.eventSink(IngredientsScreen.Event.ToggleOwned(first))
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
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
      state.eventSink(IngredientsScreen.Event.QueryChanged("lime"))
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
      assertTrue(state.ingredients.all { "lime" in it.name.lowercase() })
      state.eventSink(IngredientsScreen.Event.CategoryToggled(IngredientCategory.GARNISH))
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
      assertTrue(state.ingredients.all { it.category == IngredientCategory.GARNISH })
      state.eventSink(IngredientsScreen.Event.ClearFilters)
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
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
      state.eventSink(IngredientsScreen.Event.QueryChanged("zzzz"))
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
      assertEquals(IngredientsScreen.Emptiness.NO_MATCHES, state.emptiness)
      state.eventSink(IngredientsScreen.Event.ClearFilters)
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
      state.eventSink(IngredientsScreen.Event.OwnedOnlyChanged(true))
      state = expectMostRecentItem() as IngredientsScreen.State.Loaded
      assertEquals(IngredientsScreen.Emptiness.BAR_IS_EMPTY, state.emptiness)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `P13 a mark for an ingredient the catalog lacks is hidden, kept and reported`() = runTest {
    val ghost = "deadbeef-0000-4000-8000-000000000000"
    val pantry = FakePantryRepository(setOf(ghost))
    val diagnostics = RecordingDiagnostics()
    presenter(pantry, diagnostics).test {
      awaitItem()
      val state = expectMostRecentItem().let { if (it is IngredientsScreen.State.Loaded) it else awaitItem() as IngredientsScreen.State.Loaded }
      assertTrue(state.ingredients.none { it.id == ghost })
      assertTrue(ghost in pantry.owned())
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf(1), diagnostics.orphans.distinct())
  }
}
