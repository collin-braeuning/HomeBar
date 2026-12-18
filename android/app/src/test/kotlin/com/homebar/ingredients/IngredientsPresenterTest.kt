package com.homebar.ingredients

import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.FixtureLoader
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
import org.junit.Assert.assertTrue
import org.junit.Test

/** The three states of T043/T048, plus the ordering rule of `filtering.md#ordering`. */
class IngredientsPresenterTest {

  private fun presenter(fixture: String) =
    IngredientsPresenter(CatalogRepository(FixtureLoader.fixtures(), fixture))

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
    IngredientsPresenter(CatalogRepository(CatalogSource { doc.toString() }, "inline.json")).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      names = (awaitItem() as IngredientsScreen.State.Loaded).ingredients.map { it.name }
    }
    return names
  }
}
