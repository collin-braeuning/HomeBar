package com.homebar.scenario

import com.homebar.Destination
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.RecipeFilter
import com.homebar.preferences.RecipePreferences
import com.homebar.units.DisplayUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioContractTest {

  private val daiquiri = "7b9f5e2c-1f4a-4c7e-9a3d-2b6c8e1f0a11"

  private val ios =
    """"ios": {"width": 402, "height": 874, "scale": 3, "horizontalSizeClass": "compact", "device": "i"}"""

  private fun android(width: Int, height: Int, density: String) =
    """"android": {"width": $width, "height": $height, "density": "$density", "device": "a"}"""

  private val sizeClasses =
    mapOf(
      "compact" to "{$ios, ${android(411, 914, "xxhdpi")}}",
      "expanded" to "{$ios, ${android(1280, 800, "hdpi")}}",
      "tablet-wide" to "{${android(1440, 810, "xhdpi")}}",
      "foldable-square" to "{${android(802, 802, "420dpi")}}",
      "foldable-wide" to "{${android(1024, 768, "420dpi")}}",
      "foldable-closed" to "{${android(480, 768, "420dpi")}}",
    )

  private fun sizes(classes: Map<String, String> = sizeClasses) =
    classes.entries.joinToString(prefix = "{", postfix = "}") { (key, value) -> """"$key": $value""" }

  private fun parseSizes(classes: Map<String, String>) =
    ScenarioContract.parse("""{"schemaVersion": 8, "sizes": ${sizes(classes)}, "scenarios": []}""")

  /** A version 8 contract holding one scenario with [keys] added to it. */
  private fun contract(keys: String = "", destination: String = "recipes") = ScenarioContract.parse(
    """
    {"schemaVersion": 8,
     "sizes": ${sizes()},
     "scenarios": [{"id": "s", "screen": "recipe-list", "destination": "$destination"
                    ${if (keys.isEmpty()) "" else ", $keys"}}]}
    """,
  )

  private fun inputs(keys: String) = contract(keys).let {
    ScenarioLoader.inputs(it.scenarios.single(), it, FixtureLoader.shipped(), FixtureLoader.fixtures())
  }

  @Test
  fun `a schema version other than 8 is refused`() {
    for (version in listOf(1, 2, 3, 4, 5, 6, 7, 9)) {
      val error =
        assertThrows(ScenarioContractException::class.java) {
          ScenarioContract.parse("""{"schemaVersion": $version}""")
        }
      assertEquals("Unknown scenario schemaVersion $version", error.message)
    }
  }

  @Test
  fun `the Android only sizes are read with their values`() {
    val sizes = parseSizes(sizeClasses).sizes
    assertEquals(AndroidWindowSize(1440, 810, "xhdpi"), sizes[SizeKey.TABLET_WIDE])
    assertEquals(AndroidWindowSize(802, 802, "420dpi"), sizes[SizeKey.FOLDABLE_SQUARE])
    assertEquals(AndroidWindowSize(1024, 768, "420dpi"), sizes[SizeKey.FOLDABLE_WIDE])
    assertEquals(AndroidWindowSize(480, 768, "420dpi"), sizes[SizeKey.FOLDABLE_CLOSED])
  }

  @Test
  fun `a scenario has an Android only size only by naming it`() {
    assertEquals(listOf(SizeKey.COMPACT, SizeKey.EXPANDED), contract().scenarios.single().sizes)
    assertEquals(
      listOf(SizeKey.TABLET_WIDE, SizeKey.FOLDABLE_SQUARE, SizeKey.FOLDABLE_WIDE, SizeKey.FOLDABLE_CLOSED),
      contract(""""sizes": ["tablet-wide", "foldable-square", "foldable-wide", "foldable-closed"]""")
        .scenarios.single().sizes,
    )
  }

  @Test
  fun `a size class with the wrong platforms fails`() {
    for (key in listOf("tablet-wide", "foldable-square", "foldable-wide", "foldable-closed")) {
      assertThrows(key, ScenarioContractException::class.java) {
        parseSizes(sizeClasses + (key to "{$ios, ${android(802, 802, "420dpi")}}"))
      }
    }
    for (key in listOf("compact", "expanded")) {
      for (value in listOf("{$ios}", "{${android(411, 914, "xxhdpi")}}")) {
        assertThrows("$key $value", ScenarioContractException::class.java) {
          parseSizes(sizeClasses + (key to value))
        }
      }
    }
  }

  @Test
  fun `a missing or extra size class fails`() {
    for (key in sizeClasses.keys) {
      assertThrows(key, ScenarioContractException::class.java) { parseSizes(sizeClasses - key) }
    }
    assertThrows(ScenarioContractException::class.java) {
      parseSizes(sizeClasses + ("medium" to "{${android(700, 800, "hdpi")}}"))
    }
  }

  @Test
  fun `the settings screen and destination are read, and start there`() {
    val contract =
      ScenarioContract.parse(
        """
        {"schemaVersion": 8,
         "sizes": ${sizes()},
         "scenarios": [{"id": "settings", "screen": "settings", "destination": "settings"}]}
        """,
      )
    val scenario = contract.scenarios.single()

    assertEquals(ScenarioScreen.SETTINGS, scenario.screen)
    assertEquals(
      Destination.SETTINGS,
      ScenarioLoader.inputs(scenario, contract, FixtureLoader.shipped(), FixtureLoader.fixtures()).startDestination,
    )
  }

  @Test
  fun `the appearance is read, and is light when left out`() {
    fun appearance(keys: String, destination: String = "recipes") =
      contract(keys, destination).scenarios.single().appearance

    assertEquals(Appearance.LIGHT, appearance(""))
    assertEquals(Appearance.LIGHT, appearance(""""appearance": "light""""))
    assertEquals(Appearance.DARK, appearance(""""appearance": "dark""""))
    assertEquals(Appearance.DARK, appearance(""""appearance": "dark"""", "ingredients"))
  }

  @Test
  fun `any other appearance fails`() {
    for (value in listOf("\"auto\"", "\"Dark\"", "\"\"", "null", "true", "1", "[\"dark\"]", "{}")) {
      assertThrows(value, ScenarioContractException::class.java) { contract(""""appearance": $value""") }
    }
  }

  @Test
  fun `the preference keys default to nothing saved and the whole list`() {
    val inputs = inputs("")
    assertEquals(RecipePreferences(), inputs.preferences.current())
    assertEquals(RecipeFilter(), inputs.initialFilter)
    assertNull(inputs.initialSheetQuery)
  }

  @Test
  fun `the preference keys become exactly the store and the starting filter`() {
    val id = shippedRecipeId
    val inputs = inputs(""""favorites": ["$id"], "unit": "parts", "recipeFilter": { "favoritesOnly": true }""")
    assertEquals(RecipePreferences(setOf(id), DisplayUnit.PARTS), inputs.preferences.current())
    assertEquals(RecipeFilter(favoritesOnly = true), inputs.initialFilter)
  }

  @Test
  fun `a quantity seeds the opened recipe and is 1 when left out`() {
    val open = """"openRecipe": "$shippedRecipeId""""
    assertEquals(1, inputs("").initialQuantity)
    assertEquals(1, inputs(open).initialQuantity)
    assertEquals(4, inputs("""$open, "quantity": 4""").initialQuantity)
  }

  @Test
  fun `a quantity out of range, of the wrong type or with no open recipe fails`() {
    val open = """"openRecipe": "$daiquiri""""
    val bad =
      listOf("0", "5", "-1", "1.5", "\"2\"", "null", "true").map { """$open, "quantity": $it""" } +
        """"quantity": 2"""
    for (keys in bad) {
      assertThrows(keys, ScenarioContractException::class.java) { contract(keys) }
    }
  }

  @Test
  fun `a duplicate, a wrong type or an unknown unit fails`() {
    val bad =
      listOf(
        """"favorites": ["$daiquiri", "$daiquiri"]""",
        """"favorites": "$daiquiri"""",
        """"favorites": [1]""",
        """"favorites": null""",
        """"unit": "cl"""",
        """"unit": 1""",
        """"unit": null""",
        """"favoritesOnly": true""",
        """"recipeFilter": null""",
        """"recipeFilter": { "favoritesOnly": "true" }""",
        """"recipeFilter": { "favoritesOnly": 1 }""",
        """"recipeFilter": { "liquors": "Gin" }""",
        """"recipeFilter": { "ingredients": [1] }""",
        """"recipeFilter": { "search": null }""",
        """"recipeFilter": { "sort": "name" }""",
        """"filterSheet": true""",
        """"filterSheet": { "query": 1 }""",
        """"filterSheet": { "open": true }""",
        """"filterSheet": {}, "openRecipe": "$daiquiri"""",
      )
    for (keys in bad) {
      assertThrows(keys, ScenarioContractException::class.java) { contract(keys) }
    }
  }

  @Test
  fun `the preference keys are only valid on the recipes destination`() {
    assertThrows(ScenarioContractException::class.java) { contract(""""favorites": []""", "settings") }
    for (keys in listOf(""""favorites": []""", """"unit": "oz"""", """"recipeFilter": {}""", """"filterSheet": {}""")) {
      assertThrows(keys, ScenarioContractException::class.java) { contract(keys, "ingredients") }
    }
  }

  @Test
  fun `a liquor, ingredient, search and open sheet become what the presenter starts with`() {
    val loaded = CatalogRepository(FixtureLoader.shipped()).load() as CatalogLoadResult.Loaded
    val ingredient = loaded.ingredients.first().id
    val filter = """{ "liquors": ["Gin"], "ingredients": ["${ingredient.uppercase()}"], "search": "sour" }"""
    val inputs = inputs(""""recipeFilter": $filter, "filterSheet": { "query": "rum" }""")
    assertEquals(RecipeFilter(liquors = setOf("Gin"), ingredients = setOf(ingredient)), inputs.initialFilter)
    assertEquals("rum", inputs.initialSheetQuery)
    assertEquals("sour", inputs.initialSearch)
  }

  @Test
  fun `a liquor or ingredient the catalog lacks fails with the scenario id`() {
    for (filter in listOf(""""liquors": ["Grappa"]""", """"ingredients": ["00000000-0000-4000-8000-000000000000"]""")) {
      assertThrows(filter, ScenarioContractException::class.java) { inputs(""""recipeFilter": { $filter }""") }
    }
  }

  @Test
  fun `a favorite the catalog lacks fails with the scenario id`() {
    val error =
      assertThrows(ScenarioContractException::class.java) {
        inputs(""""favorites": ["00000000-0000-4000-8000-000000000000"]""")
      }
    assertTrue(error.message!!.contains("'s'"))
  }

  private val shippedRecipeId by lazy {
    (FixtureLoader.loadShipped() as CatalogLoadResult.Loaded).recipes.first().id
  }
}
