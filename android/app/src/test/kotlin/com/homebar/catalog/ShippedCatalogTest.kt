package com.homebar.catalog

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.IngredientsPresenter
import com.homebar.ingredients.IngredientsScreen
import com.homebar.ingredients.Liquor
import com.homebar.ingredients.filtered
import com.homebar.match.MatchEngine
import com.homebar.pantry.OwnerIdentity
import com.homebar.pantry.PantryDatabase
import com.homebar.pantry.RoomPantryRepository
import com.homebar.preferences.RecipePreferencesDatabase
import com.homebar.preferences.RoomRecipePreferencesRepository
import com.homebar.testing.awaitState
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import com.slack.circuit.test.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.text.Normalizer
import java.util.Locale

/** The drinks with one garnish among [SEVERAL]. */
private val PASSION = setOf("Don's Special Daiquiri", "Passion Fruit Martini")

/** 024's table of garnishes. */
private val SEVERAL =
  mapOf(
    "Americano" to "orange slice, lemon peel",
    "Barracuda" to "pineapple, cherry, mint",
    "Bloody Mary" to "celery, lemon slice",
    "Boulevardier" to "orange peel, lemon peel",
    "Bramble" to "berry, lemon slice",
    "Brandy Crusta" to "sugar-rim, orange peel",
    "Casino" to "cherry, lemon peel",
    "Champagne Cocktail" to "cherry, orange peel",
    "Don's Special Daiquiri" to "passion-fruit",
    "Grand Margarita" to "salt-rim, lime slice",
    "IBA Tiki" to "pineapple, orange slice, lime slice",
    "John Collins" to "lemon slice, cherry",
    "Mai Tai" to "mint, pineapple, lime peel",
    "Missionary's Downfall" to "mint, pineapple",
    "Mojito" to "mint, lime slice",
    "New York Sour" to "cherry, lemon peel",
    "Passion Fruit Martini" to "passion-fruit",
    "Piña Colada" to "pineapple, cherry",
    "Russian Spring Punch" to "berry, lemon slice",
    "Sea Breeze" to "cherry, orange peel",
    "Sherry Cobbler" to "berry, orange slice, lemon slice",
    "Singapore Sling" to "pineapple, cherry",
    "Suffering Bastard" to "mint, orange slice",
    "Three Dots and a Dash" to "cherry, pineapple",
    "Tuxedo" to "cherry, lemon peel",
    "Vieux Carré" to "cherry, orange peel",
  )

/** 015's table: each kind of spirit and its ingredients. */
private val LIQUORS =
  mapOf(
    "Absinthe" to "Absinthe, Pernod",
    "Brandy" to "Brandy, Calvados, Cognac, Grappa, Pisco",
    "Cachaça" to "Cachaça",
    "Dark rum" to "Aged rum, Blackstrap rum, Dark rum, Demerara rum, Gold rum, Jamaican rum, Overproof rum",
    "Gin" to "Gin, Old Tom gin",
    "Light rum" to "Cuban aguardiente, Rhum agricole, White rum",
    "Mezcal" to "Mezcal",
    "Tequila" to "Tequila blanco, Tequila reposado",
    "Vodka" to "Vanilla vodka, Vodka, Vodka citron",
    "Whiskey" to "Blended Scotch, Bourbon, Irish whiskey, Islay Scotch, Rye whiskey",
  )

/**
 * 010 and 022 over what ships: the catalog itself (CAT-045 to CAT-054), its recipes as the specs'
 * stories state them, and what a person marked before the update (CAT-027, CAT-049, PAN-048, REC-066).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShippedCatalogTest {
  private val context: Context = ApplicationProvider.getApplicationContext()
  private val owner = OwnerIdentity { "00000000-0000-4000-8000-0000000000aa" }
  private val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded

  private fun sharedCatalog() = SharedCatalog(CatalogRepository(FixtureLoader.shipped()), RecordingDiagnostics())

  private fun recipe(name: String) =
    shipped.recipes.single { it.name.replace('‘', '\'').replace('’', '\'').equals(name, ignoreCase = true) }

  private fun id(name: String) = shipped.ingredients.single { it.name == name }.id

  // ---- the catalog (CAT-045, CAT-046, CAT-047, CAT-054) ----

  @Test
  fun `105 recipes and 136 ingredients load with no skips`() {
    assertEquals(105, shipped.recipes.size)
    assertEquals(136, shipped.ingredients.size)
    assertTrue("${shipped.skips}", shipped.skips.isEmpty())
    assertTrue("${shipped.ingredientSkips}", shipped.ingredientSkips.isEmpty())
    val gone = setOf("Gin and Tonic", "Gimlet", "Tom Collins")
    assertTrue(shipped.recipes.none { it.name in gone })
  }

  /** 028 SC-001: the 73 lines with a choice, and no other, can be settled by any of them. */
  @Test
  fun `73 lines in 56 drinks have a choice, and either one makes the drink ready`() {
    val withChoice = shipped.recipes.filter { r -> r.ingredients.any { it.alternatives.isNotEmpty() } }
    assertEquals(56, withChoice.size)
    assertEquals(73, withChoice.sumOf { r -> r.ingredients.count { it.alternatives.isNotEmpty() } })
    for (recipe in withChoice) {
      val required = recipe.ingredients.filterNot { it.optional }
      for (line in required.filter { it.alternatives.isNotEmpty() }) {
        for (choice in line.choices) {
          val owned = (required - line).map { it.ingredientId }.toSet() + choice.ingredientId
          val outcome = MatchEngine.match(shipped.ingredients, shipped.recipes, owned)
          assertTrue("${recipe.name} with ${choice.ingredientId}", outcome.ready.any { it.recipeId == recipe.id })
        }
      }
    }
  }

  // ---- brands (028 user story 3) ----

  @Test
  fun `exactly the spec's 21 lines in 18 drinks name a brand`() {
    val actual = shipped.recipes.flatMap { recipe ->
      recipe.ingredients.flatMap { line ->
        line.choices.mapNotNull { choice ->
          val ingredient = shipped.ingredientNames.getValue(choice.ingredientId)
          choice.brand?.let { Triple(recipe.name, ingredient, it) }
        }
      }
    }
    val expected = BRANDS.flatMap { (drinks, ingredient, brand) ->
      drinks.split(", ").map { Triple(recipe(it).name, ingredient, brand) }
    }
    assertEquals(21, expected.size)
    assertEquals(18, expected.map { it.first }.toSet().size)
    assertEquals(expected.sortedBy { it.toString() }, actual.sortedBy { it.toString() })
  }

  /** FR-019, SC-004: a brand is words on a line, and matching never reads it. */
  @Test
  fun `removing every brand changes no match result`() {
    val plain = shipped.recipes.map { recipe ->
      recipe.copy(
        ingredients = recipe.ingredients.map { line ->
          line.copy(brand = null, alternatives = line.alternatives.map { it.copy(brand = null) })
        },
      )
    }
    val all = shipped.ingredients.map { it.id }.toSet()
    // An empty bar, a full one, each bottle alone, and everything but each bottle.
    for (owned in listOf(emptySet<String>(), all) + all.map { setOf(it) } + all.map { all - it }) {
      assertEquals(
        MatchEngine.match(shipped.ingredients, shipped.recipes, owned),
        MatchEngine.match(shipped.ingredients, plain, owned),
      )
    }
  }

  @Test
  fun `the 15 are sourced to edition 2026 and the other 90 to 2023, with one link and no collection`() {
    fun iba(edition: String) = RecipeSource(
      "IBA Official Cocktails",
      edition,
      null,
      "https://iba-world.com/cocktails/all-cocktails/",
    )
    for (recipe in shipped.recipes) {
      assertEquals(recipe.name, iba(if (recipe.name in ADDED) "2026" else "2023"), recipe.source)
    }
    assertEquals(ADDED.keys, shipped.recipes.filter { it.source?.edition == "2026" }.map { it.name }.toSet())
    assertEquals("Source: IBA Official Cocktails (2026)", recipe("Garibaldi").source?.displayText("Source"))
  }

  @Test
  fun `every recipe has a look of its own`() {
    assertEquals(emptyList<String>(), shipped.recipes.filter { it.look == Look.DEFAULT }.map { it.name })
    val orange = Garnish(GarnishShape.SLICE, Fruit.ORANGE)
    val lemonPeel = Garnish(GarnishShape.PEEL, Fruit.LEMON)
    assertEquals(Look(Glass.ROCKS, listOf(orange, lemonPeel), 0xE8412C), recipe("Americano").look)
    assertEquals(listOf(orange, Garnish(GarnishShape.CHERRY)), recipe("Old Fashioned").look.garnish)
  }

  /** FR-014: the drinks of 024's table, their garnishes in order, and the Bloody Mary's glass (FR-020). */
  @Test
  fun `the 26 drinks show the garnishes of 024`() {
    val shown = SEVERAL.keys.associateWith { name ->
      recipe(name).look.garnish.joinToString { listOfNotNull(it.fruit?.wire, it.shape.wire).joinToString(" ") }
    }
    assertEquals(SEVERAL, shown)
    // Old Fashioned and Whiskey Sour had two before, and the passion fruit drinks have one.
    val several = SEVERAL.keys - PASSION + "Old Fashioned" + "Whiskey Sour"
    assertEquals(several, shipped.recipes.filter { it.look.garnish.size > 1 }.map { it.name }.toSet())
    assertEquals(Glass.HIGHBALL, recipe("Bloody Mary").look.glass)
    assertEquals(Ice.NONE, recipe("Bloody Mary").look.ice)
    assertEquals(listOf(Garnish(GarnishShape.PINEAPPLE)), recipe("Jungle Bird").look.garnish)
  }

  @Test
  fun `the 14 drinks have the ice their steps name, and the others their glass's own`() {
    val changed = shipped.recipes.filter { it.look.ice != it.look.glass.ownIce }.associate { it.name to it.look.ice }
    val none = listOf("Bloody Mary", "Gin Fizz", "Irish Coffee", "Ramos Fizz", "Sazerac")
    val crushed = listOf(
      "Bramble",
      "Caipirinha",
      "Canchanchara",
      "Chartreuse Swizzle",
      "Don's Special Daiquiri",
      "IBA Tiki",
      "Three Dots and a Dash",
      "Zombie",
    )
    assertEquals(
      none.associateWith { Ice.NONE } + ("Spritz" to Ice.CUBES) + crushed.associateWith { Ice.CRUSHED },
      changed,
    )
  }

  @Test
  fun `no shipped preparation or step says zest (CAT-048)`() {
    val saying =
      shipped.recipes.filter { recipe ->
        (recipe.ingredients.mapNotNull { it.preparation } + recipe.steps).any { it.contains("zest", ignoreCase = true) }
      }
    assertEquals(emptyList<String>(), saying.map { it.name })
  }

  @Test
  fun `every ingredient has a color of its own, not the default, unless everybody has it (CAT-071)`() {
    val plain = shipped.ingredients.filter { it.color == Look.DEFAULT.color }.map { it.name }
    assertEquals(shipped.ingredients.filter { it.alwaysOwned }.map { it.name }, plain)
  }

  // ---- measured water and ice (028 user story 2) ----

  @Test
  fun `Water and Cracked ice are the only ingredients everybody has, and 134 are listed`() {
    assertEquals(listOf("Cracked ice", "Water"), shipped.ingredients.filter { it.alwaysOwned }.map { it.name }.sorted())
    assertEquals(134, shipped.ingredients.count { !it.alwaysOwned })
  }

  @Test
  fun `the four drinks measure their water or ice, at any quantity`() {
    val expected = mapOf(
      "Canchanchara" to listOf("50 ml Water", "150 ml Water"),
      "Mint Julep" to listOf("2 teaspoons Water", "6 teaspoons Water"),
      "Old Fashioned" to listOf("2 dashes Water", "6 dashes Water"),
      "Zombie" to listOf("170 g Cracked ice", "510 g Cracked ice"),
    )
    val water = shipped.ingredients.filter { it.alwaysOwned }.map { it.id }.toSet()
    val found = shipped.recipes.mapNotNull { recipe ->
      val line = recipe.ingredients.singleOrNull { it.ingredientId in water } ?: return@mapNotNull null
      val base = MeasureFormatter.base(recipe.ingredients)
      recipe.name to listOf(1, 3).map { line.displayText(shipped.ingredientNames, DisplayUnit.ML, base, it) }
    }.toMap()
    assertEquals(expected, found)
  }

  @Test
  fun `no shipped step measures water or ice per drink`() {
    val saying = shipped.recipes.filter { recipe -> recipe.steps.any { "per drink" in it } }
    assertEquals(emptyList<String>(), saying.map { it.name })
  }

  /** CAT-076, and 015's table of kinds of spirit. */
  @Test
  fun `ten liquors, and every spirit is the one 015 gives it`() {
    assertEquals(
      listOf(
        Liquor("Absinthe", 0xC3E455),
        Liquor("Brandy", 0xFF9E74),
        Liquor("Cachaça", 0x4DC3E6),
        Liquor("Dark rum", 0xEB8E68),
        Liquor("Gin", 0x45C1DE),
        Liquor("Light rum", 0x5BBDEB),
        Liquor("Mezcal", 0x90A8EA),
        Liquor("Tequila", 0xF7D06A),
        Liquor("Vodka", 0x78B4FA),
        Liquor("Whiskey", 0xFFA24A),
      ),
      shipped.liquors,
    )
    val expected = LIQUORS.flatMap { (liquor, names) -> names.split(", ").map { it to liquor } }.toMap()
    assertEquals(31, expected.size)
    assertEquals(expected, shipped.ingredients.mapNotNull { i -> i.liquor?.let { i.name to it } }.toMap())
    assertEquals(
      expected.keys,
      shipped.ingredients.filter { it.category == IngredientCategory.SPIRIT }.map { it.name }.toSet(),
    )
  }

  @Test
  fun `the eight juices have eight colors`() {
    val juices = shipped.ingredients.filter { it.category == IngredientCategory.JUICE }
    assertEquals(8, juices.size)
    assertEquals(8, juices.map { it.color }.toSet().size)
  }

  @Test
  fun `recipes are listed A to Z, ignoring case and accents`() {
    fun key(name: String) = Normalizer.normalize(name, Normalizer.Form.NFD)
      .replace(Regex("\\p{Mn}"), "")
      .uppercase(Locale.ROOT)
      .lowercase(Locale.ROOT)
    val names = shipped.recipes.map { it.name }
    assertEquals(names.sortedBy(::key), names)
    // The case the rule is for: by code point alone, ñ would sort after s.
    assertTrue(names.indexOf("Piña Colada") in 0 until names.indexOf("Pisco Sour"))
  }

  @Test
  fun `the bundled notices hold the dataset's MIT notice and the non-affiliation line`() {
    val text = File(FixtureLoader.shippedAssetsDir, "third-party-notices.txt").readText()
    val parts = listOf(
      "rasmusab/iba-cocktails",
      "MIT License",
      "Copyright (c) 2023 Rasmus Bååth",
      "Permission is hereby granted, free of charge",
      "The above copyright notice and this permission notice shall be included",
      "THE SOFTWARE IS PROVIDED \"AS IS\"",
      "HomeBar is not affiliated with or endorsed by the International Bartenders Association.",
    )
    for (part in parts) {
      assertTrue(part, part in text)
    }
  }

  @Test
  fun `the plurals the shipped catalog makes are exactly the approved ones (UNT-031)`() {
    val plurals = sortedSetOf<String>()
    for (line in shipped.recipes.flatMap { it.ingredients }) {
      if (line.unit != null || line.amountQuarters == null) continue
      val name = shipped.ingredientNames.getValue(line.ingredientId)
      val written = listOfNotNull(name, line.preparation).joinToString(" ")
      for (quantity in 1..2) {
        // The line without its number.
        val words = line.displayText(shipped.ingredientNames, DisplayUnit.OZ, base = null, quantity = quantity)
          .substringAfter(' ')
        if (words != written) plurals += words
      }
    }
    val file = File(FixtureLoader.fixturesDir, "units/shipped-plurals.json")
    val approved = Json.parseToJsonElement(file.readText()).jsonObject.getValue("plurals").jsonArray
    assertEquals(approved.map { it.jsonPrimitive.content }, plurals.toList())
  }

  // ---- user story 1's recipes ----

  /** The recipe's lines as detail shows them in [unit]. */
  private fun lines(name: String, unit: DisplayUnit): List<String> {
    val lines = recipe(name).ingredients
    val base = MeasureFormatter.base(lines)
    return lines.map { it.displayText(shipped.ingredientNames, unit, base) }
  }

  @Test
  fun `the Old Fashioned has its lines, optional garnishes, rye in the steps and its source`() {
    val oldFashioned = recipe("Old Fashioned")
    assertEquals(
      listOf(
        "45 ml Bourbon or Rye whiskey",
        "1 Sugar cube",
        "2 dashes Angostura bitters",
        "2 dashes Water",
        "Orange slice",
        "Cocktail cherry",
      ),
      lines("Old Fashioned", DisplayUnit.ML),
    )
    assertEquals(listOf(false, false, false, false, true, true), oldFashioned.ingredients.map { it.optional })
    assertTrue(oldFashioned.steps.any { "rye" in it })
    assertEquals("Source: IBA Official Cocktails (2023)", oldFashioned.source?.displayText("Source"))
  }

  @Test
  fun `the Espresso Martini ends with 3 optional coffee beans, the same in every unit`() {
    for (unit in DisplayUnit.entries) {
      assertEquals("3 Coffee beans", lines("Espresso Martini", unit).last())
    }
    assertEquals(
      listOf(false, false, false, false, true),
      recipe("Espresso Martini").ingredients.map { it.optional },
    )
  }

  @Test
  fun `the Suffering Bastard lists Cognac and names brandy in a step`() {
    val drink = recipe("Suffering Bastard")
    assertTrue(drink.ingredients.any { it.ingredientId == id("Cognac") })
    assertTrue(drink.steps.any { "brandy" in it })
  }

  @Test
  fun `the Last Word's four 22-and-a-half ml lines are three quarters of an ounce, and one part, each`() {
    val names = listOf("Gin", "Green Chartreuse", "Maraschino liqueur", "Lime juice")
    assertEquals(names.map { "22.5 ml $it" }, lines("Last Word", DisplayUnit.ML))
    assertEquals(names.map { "\u00BE oz $it" }, lines("Last Word", DisplayUnit.OZ))
    assertEquals(names.map { "1 part $it" }, lines("Last Word", DisplayUnit.PARTS))
  }

  @Test
  fun `the Tuxedo's barspoons read the same in every unit`() {
    for (unit in DisplayUnit.entries) {
      val shown = lines("Tuxedo", unit)
      assertTrue("$unit $shown", "\u00BD barspoon Maraschino liqueur" in shown)
      assertTrue("$unit $shown", "\u00BC barspoon Absinthe" in shown)
    }
  }

  @Test
  fun `the Mojito tops with soda in every unit`() {
    for (unit in DisplayUnit.entries) {
      val shown = lines("Mojito", unit)
      assertTrue("$unit $shown", "Top with Soda water" in shown)
    }
  }

  // ---- the 15 drinks and 13 ingredients of 022 ----

  @Test
  fun `each of the 15 has the spec's lines in ml, in order, with its optional marks`() {
    fun shown(text: String, optional: Boolean) = if (optional) "$text (optional)" else text
    assertEquals(15, ADDED.size)
    val expected = ADDED.mapValues { (_, lines) -> lines.map { shown(it.shown, it.optional) } }
    val actual = ADDED.keys.associateWith { name ->
      val optional = shipped.recipes.singleOrNull { it.name == name }?.ingredients?.map { it.optional }
      optional?.let { lines(name, DisplayUnit.ML).zip(it, ::shown) }
    }
    assertEquals(expected, actual)
  }

  @Test
  fun `the 13 new ingredients are in the spec's categories`() {
    val actual = shipped.ingredients.filter { it.name in NEW_INGREDIENTS }.associate { it.name to it.category }
    assertEquals(NEW_INGREDIENTS, actual)
  }

  @Test
  fun `searching passion finds the four passion fruit ingredients`() {
    val found = shipped.ingredients.filtered(FilterCriteria(query = "passion"), owned = emptySet())
    assertEquals(
      listOf("Passion fruit", "Passion fruit liqueur", "Passion fruit purée", "Passion fruit syrup"),
      found.map { it.name }.sorted(),
    )
  }

  // ---- matching (user story 2) ----

  private fun match(owned: Set<String>) = MatchEngine.match(shipped.ingredients, shipped.recipes, owned)

  @Test
  fun `each of the 15 is ready with its required ingredients, and not with any one missing`() {
    for ((name, lines) in ADDED) {
      val drink = recipe(name)
      val required = lines.filterNot { it.optional }.map { id(it.ingredient) }.toSet()
      assertTrue(name, match(required).ready.any { it.recipeId == drink.id })
      for (absent in required) {
        val result = match(required - absent)
        assertFalse(name, result.ready.any { it.recipeId == drink.id })
        val choices = drink.ingredients.first { it.ingredientId == absent }.choices.map { it.ingredientId }
        assertEquals(name, listOf(choices), result.resultFor(drink.id)!!.second.missing)
      }
    }
  }

  @Test
  fun `Campari and Orange juice make the Garibaldi ready`() {
    val owned = setOf(id("Campari"), id("Orange juice"))
    assertTrue(match(owned).ready.any { it.recipeId == recipe("Garibaldi").id })
  }

  @Test
  fun `Cachaça and Sweet vermouth leave the Rabo de Galo missing only Cynar`() {
    val drink = recipe("Rabo de Galo")
    val result = match(setOf(id("Cachaça"), id("Sweet vermouth")))
    assertEquals(listOf(listOf(id("Cynar"))), result.resultFor(drink.id)!!.second.missing)
  }

  @Test
  fun `Bourbon, Sugar and Angostura bitters make the Old Fashioned ready`() {
    val owned = setOf(id("Bourbon"), id("Sugar"), id("Angostura bitters"))
    assertTrue(match(owned).ready.any { it.recipeId == recipe("Old Fashioned").id })
  }

  @Test
  fun `owning Triple sec counts that line as owned in the Margarita, White Lady and Sidecar`() {
    val tripleSec = id("Triple sec")
    for (name in listOf("Margarita", "White Lady", "Sidecar")) {
      val drink = recipe(name)
      assertTrue(name, drink.ingredients.any { it.ingredientId == tripleSec && !it.optional })

      val without = match(emptySet()).resultFor(drink.id)!!.second.missing
      val with = match(setOf(tripleSec)).resultFor(drink.id)!!.second.missing
      val settled = without.filter { tripleSec in it }
      assertEquals(name, 1, settled.size)
      assertEquals(name, without - settled.toSet(), with)
    }
  }

  @Test
  fun `Triple sec settles the Cosmopolitan's Cointreau line`() {
    val drink = recipe("Cosmopolitan")
    val without = match(emptySet()).resultFor(drink.id)!!.second.missing
    val with = match(setOf(id("Triple sec"))).resultFor(drink.id)!!.second.missing
    val cointreau = listOf(id("Cointreau"), id("Triple sec"))
    assertTrue(cointreau in without)
    assertEquals(without - setOf(cointreau), with)
  }

  // ---- what was marked before the update (CAT-049, PAN-048, PAN-049, REC-066) ----

  @Test
  fun `69 carried-over marks show, and Tonic water's is hidden, kept and reported once`() = runTest {
    assertEquals(69, CARRIED_OVER_IDS.toSet().size)
    val database = PantryDatabase.inMemory(context)
    val pantry = RoomPantryRepository.forDatabase(database, owner) { 1_000L }
    for (ingredient in CARRIED_OVER_IDS + TONIC_WATER_ID) {
      pantry.setOwned(ingredient, true)
    }

    val orphans = mutableListOf<Int>()
    val reported = CompletableDeferred<Unit>()
    val diagnostics = object : Diagnostics {
      override fun recipeSkipped(record: SkipRecord) {}
      override fun ingredientSkipped(record: IngredientSkipRecord) {}
      override fun catalogFailed(failure: CatalogFailure) {}
      override fun orphanedPantry(count: Int) {
        orphans += count
        reported.complete(Unit)
      }
    }
    IngredientsPresenter(sharedCatalog(), pantry, diagnostics).test {
      val loaded = awaitState<IngredientsScreen.State.Loaded> { it.owned.size == 69 }
      assertEquals(134, loaded.ingredients.size)
      assertTrue(loaded.ingredients.none { it.alwaysOwned })
      assertEquals(CARRIED_OVER_IDS.toSet(), loaded.owned)
      assertTrue(loaded.ingredients.none { it.id == TONIC_WATER_ID })
      reported.await()

      loaded.eventSink(IngredientsScreen.Event.OwnedOnlyChanged(true))
      val ownedOnly = awaitState<IngredientsScreen.State.Loaded> { it.criteria.ownedOnly }
      assertEquals(CARRIED_OVER_IDS.toSet(), ownedOnly.ingredients.map { it.id }.toSet())
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf(1), orphans)
    assertEquals(CARRIED_OVER_IDS.toSet() + TONIC_WATER_ID, pantry.owned())
    database.close()
  }

  @Test
  fun `the Daiquiri's favorite still shows, and the Gimlet's is ignored and kept`() = runBlocking {
    val database = RecipePreferencesDatabase.inMemory(context)
    val preferences = RoomRecipePreferencesRepository(database.dao(), owner) { 1_000L }
    preferences.setFavorite(DAIQUIRI_ID, true)
    preferences.setFavorite(GIMLET_ID, true)

    val pantryDatabase = PantryDatabase.inMemory(context)
    val pantry = RoomPantryRepository.forDatabase(pantryDatabase, owner) { 1_000L }
    CatalogPresenter(sharedCatalog(), pantry, preferences, openLink = {}).test {
      val loaded = awaitState<CatalogScreen.State.Loaded> { it.favorites.isNotEmpty() }
      loaded.eventSink(CatalogScreen.Event.FiltersOpened)
      loaded.eventSink(CatalogScreen.Event.FavoritesChoiceToggled)
      loaded.eventSink(CatalogScreen.Event.ShowTapped)
      val filtered = awaitState<CatalogScreen.State.Loaded> { it.filter.favoritesOnly }
      assertEquals(listOf("Daiquiri"), filtered.recipes.map { it.name })
      cancelAndIgnoreRemainingEvents()
    }

    val records = preferences.favoriteRecords()
    assertEquals(setOf(DAIQUIRI_ID, GIMLET_ID), records.map { it.recipeId }.toSet())
    for (record in records) {
      assertNull(record.recipeId, record.deletedAt)
    }
    assertFalse(shipped.recipes.any { it.id == GIMLET_ID })
    database.close()
    pantryDatabase.close()
  }

  private fun listedWith(liquors: Set<String> = emptySet(), ingredients: Set<String> = emptySet()): List<Recipe> {
    val filter = RecipeFilter(liquors = liquors, ingredients = ingredients)
    return shipped.recipes.filter { it.isListed(filter, "", emptySet(), shipped.liquorOf) }
  }

  @Test
  fun `each liquor lists the drinks of the spec's table`() {
    val expected =
      mapOf(
        "Absinthe" to 6,
        "Brandy" to 16,
        "Cachaça" to 2,
        "Dark rum" to 11,
        "Gin" to 27,
        "Light rum" to 15,
        "Mezcal" to 2,
        "Tequila" to 6,
        "Vodka" to 14,
        "Whiskey" to 14,
      )
    assertEquals(
      expected.keys.toList(),
      offeredLiquors(shipped.recipes, shipped.ingredients, shipped.liquors).map { it.name },
    )
    assertEquals(expected, expected.keys.associateWith { listedWith(setOf(it)).size })
    assertEquals(41, listedWith(setOf("Whiskey", "Gin")).size)
    val lemon = shipped.ingredients.single { it.name == "Lemon juice" }.id
    assertEquals(19, listedWith(setOf("Whiskey", "Gin"), setOf(lemon)).size)
  }

  @Test
  fun `every ingredient of a line with a choice finds its drink, and the sheet offers 134`() {
    val offered = offeredIngredients(shipped.recipes, shipped.ingredients).mapTo(HashSet()) { it.id }
    assertEquals(134, offered.size)
    val lines =
      shipped.recipes.flatMap { recipe -> recipe.ingredients.filter { it.choices.size > 1 }.map { recipe to it } }
    assertEquals(73, lines.size)
    for ((recipe, line) in lines) {
      for (choice in line.choices) {
        if (choice.ingredientId !in offered) continue
        assertTrue(recipe.name, recipe in listedWith(ingredients = setOf(choice.ingredientId)))
      }
    }
  }

  /** One line of the spec's tables: its ingredient, and what detail shows in ml. */
  private data class Line(val ingredient: String, val shown: String, val optional: Boolean = false)

  private companion object {
    /** The spec's brands table: drinks, ingredient, brand. */
    val BRANDS = listOf(
      Triple(
        "Aviation, Brandy Crusta, Casino, Hemingway Special, IBA Tiki, Illegal, Last Word, Mary Pickford, Tuxedo",
        "Maraschino liqueur",
        "Luxardo",
      ),
      Triple("Cuba Libre", "Cola", "Coca-Cola"),
      Triple("Dark 'n' Stormy", "Dark rum", "Goslings"),
      Triple("Espresso Martini", "Coffee liqueur", "Kahlúa"),
      Triple("IBA Tiki", "White rum", "Havana Club Profundo"),
      Triple("IBA Tiki", "Dark rum", "Havana Club Smoky"),
      Triple("IBA Tiki", "Hazelnut liqueur", "Frangelico"),
      Triple("Moscow Mule", "Vodka", "Smirnoff"),
      Triple("Penicillin", "Islay Scotch", "Lagavulin 16"),
      Triple("Rabo de Galo", "Sweet vermouth", "Cinzano Rosso"),
      Triple("Remember the Maine", "Cherry liqueur", "Luxardo"),
      Triple("Spicy Fifty", "Honey", "Monin"),
      Triple("Three Dots and a Dash", "Allspice dram", "St. Elizabeth"),
    )

    /** The 15 drinks of 022, copied from the spec's table and not from the catalog. */
    val ADDED = mapOf(
      "Cardinale" to listOf(
        Line("Gin", "40 ml Gin"),
        Line("Dry vermouth", "20 ml Dry vermouth"),
        Line("Campari", "10 ml Campari"),
        Line("Lemon", "Lemon twist", optional = true),
      ),
      "Chartreuse Swizzle" to listOf(
        Line("Green Chartreuse", "45 ml Green Chartreuse"),
        Line("Pineapple juice", "30 ml Pineapple juice"),
        Line("Lime juice", "22.5 ml Lime juice"),
        Line("Falernum", "15 ml Falernum"),
        Line("Mint", "Mint leaves", optional = true),
        Line("Nutmeg", "Nutmeg", optional = true),
      ),
      "Don's Special Daiquiri" to listOf(
        Line("Jamaican rum", "30 ml Jamaican rum or Dark rum"),
        Line("White rum", "15 ml White rum"),
        Line("Passion fruit syrup", "15 ml Passion fruit syrup"),
        Line("Lime juice", "15 ml Lime juice"),
        Line("Honey", "15 ml Honey syrup"),
        Line("Passion fruit", "Passion fruit half", optional = true),
      ),
      "Garibaldi" to listOf(
        Line("Campari", "45 ml Campari"),
        Line("Orange juice", "120 ml Orange juice"),
        Line("Orange", "Orange wedge", optional = true),
      ),
      "Gin Basil Smash" to listOf(
        Line("Gin", "60 ml Gin"),
        Line("Lemon juice", "22.5 ml Lemon juice"),
        Line("Simple syrup", "22.5 ml Simple syrup or Demerara syrup"),
        Line("Basil", "10 Basil leaves"),
      ),
      "Grand Margarita" to listOf(
        Line("Tequila blanco", "45 ml Tequila blanco"),
        Line("Grand Marnier", "30 ml Grand Marnier"),
        Line("Lime juice", "15 ml Lime juice"),
        Line("Salt", "Salt rim", optional = true),
        Line("Lime", "Lime slice", optional = true),
      ),
      "IBA Tiki" to listOf(
        Line("White rum", "30 ml White rum"),
        Line("Dark rum", "30 ml Dark rum"),
        Line("Amaretto", "15 ml Amaretto"),
        Line("Hazelnut liqueur", "5 ml Hazelnut liqueur"),
        Line("Maraschino liqueur", "5 drops Maraschino liqueur"),
        Line("Passion fruit purée", "30 ml Passion fruit purée"),
        Line("Pineapple juice", "90 ml Pineapple juice"),
        Line("Lime juice", "30 ml Lime juice"),
        Line("Fresh ginger", "1 Fresh ginger slice"),
        Line("Orange", "Orange slice", optional = true),
        Line("Lime", "Lime slice", optional = true),
        Line("Pineapple", "Pineapple slice", optional = true),
      ),
      "Jungle Bird" to listOf(
        Line("Blackstrap rum", "45 ml Blackstrap rum or Dark rum"),
        Line("Campari", "22.5 ml Campari"),
        Line("Pineapple juice", "45 ml Pineapple juice"),
        Line("Lime juice", "15 ml Lime juice"),
        Line("Demerara syrup", "15 ml Demerara syrup or Simple syrup"),
        Line("Pineapple", "Pineapple wedge", optional = true),
      ),
      "Missionary's Downfall" to listOf(
        Line("White rum", "30 ml White rum"),
        Line("Peach brandy", "15 ml Peach brandy or Peach schnapps"),
        Line("Lime juice", "15 ml Lime juice"),
        Line("Honey", "30 ml Honey syrup"),
        Line("Mint", "10 Mint leaves"),
        Line("Pineapple", "3 Pineapple chunks"),
        Line("Mint", "Mint sprig", optional = true),
        Line("Pineapple", "Pineapple slice", optional = true),
      ),
      "Passion Fruit Martini" to listOf(
        Line("Vanilla vodka", "50 ml Vanilla vodka"),
        Line("Passion fruit liqueur", "20 ml Passion fruit liqueur"),
        Line("Passion fruit purée", "50 ml Passion fruit purée"),
        Line("Vanilla sugar", "2 barspoons Vanilla sugar"),
        Line("Champagne", "50 ml Champagne or Prosecco"),
        Line("Passion fruit", "Passion fruit half", optional = true),
      ),
      "Pisco Punch" to listOf(
        Line("Pisco", "60 ml Pisco"),
        Line("Pineapple juice", "22.5 ml Pineapple juice"),
        Line("Simple syrup", "15 ml Simple syrup or Demerara syrup"),
        Line("Lemon juice", "15 ml Lemon juice"),
        Line("Dry white wine", "30 ml Dry white wine"),
        Line("Cloves", "3 Cloves"),
      ),
      "Rabo de Galo" to listOf(
        Line("Cachaça", "60 ml Cachaça"),
        Line("Sweet vermouth", "20 ml Sweet vermouth"),
        Line("Cynar", "15 ml Cynar"),
        Line("Angostura bitters", "2 drops Angostura bitters", optional = true),
        Line("Orange", "Orange twist", optional = true),
      ),
      "Remember the Maine" to listOf(
        Line("Rye whiskey", "60 ml Rye whiskey or Bourbon"),
        Line("Sweet vermouth", "22.5 ml Sweet vermouth"),
        Line("Cherry liqueur", "15 ml Cherry liqueur"),
        Line("Absinthe", "7.5 ml Absinthe"),
        Line("Lemon", "Lemon twist", optional = true),
      ),
      "Sherry Cobbler" to listOf(
        Line("Amontillado sherry", "45 ml Amontillado sherry"),
        Line("Palo Cortado sherry", "45 ml Palo Cortado sherry"),
        Line("Sugar", "1 teaspoon Sugar"),
        Line("Orange", "Orange half wheel"),
        Line("Lemon", "Lemon half wheel"),
        Line("Raspberries", "Raspberries", optional = true),
        Line("Blackberries", "Blackberries", optional = true),
        Line("Orange", "Orange slice", optional = true),
        Line("Lemon", "Lemon slice", optional = true),
      ),
      "Three Dots and a Dash" to listOf(
        Line("Rhum agricole", "45 ml Rhum agricole"),
        Line("Aged rum", "15 ml Aged rum or Gold rum"),
        Line("Falernum", "7.5 ml Falernum"),
        Line("Allspice dram", "7.5 ml Allspice dram"),
        Line("Lime juice", "15 ml Lime juice"),
        Line("Orange juice", "15 ml Orange juice"),
        Line("Honey", "15 ml Honey syrup"),
        Line("Angostura bitters", "2 dashes Angostura bitters"),
        Line("Cocktail cherry", "3 Cocktail cherries", optional = true),
        Line("Pineapple", "Pineapple chunk", optional = true),
      ),
    )

    /** The 13 ingredients of 022 and their categories, copied from the spec's table. */
    val NEW_INGREDIENTS = mapOf(
      "Allspice dram" to IngredientCategory.LIQUEUR,
      "Amontillado sherry" to IngredientCategory.OTHER,
      "Basil" to IngredientCategory.GARNISH,
      "Blackstrap rum" to IngredientCategory.SPIRIT,
      "Cloves" to IngredientCategory.OTHER,
      "Cynar" to IngredientCategory.LIQUEUR,
      "Hazelnut liqueur" to IngredientCategory.LIQUEUR,
      "Palo Cortado sherry" to IngredientCategory.OTHER,
      "Passion fruit" to IngredientCategory.GARNISH,
      "Passion fruit liqueur" to IngredientCategory.LIQUEUR,
      "Passion fruit purée" to IngredientCategory.OTHER,
      "Passion fruit syrup" to IngredientCategory.SYRUP,
      "Vanilla sugar" to IngredientCategory.SYRUP,
    )

    // Ids from the 24-drink catalog that shipped before this one, written out so a changed id fails
    // here rather than silently dropping someone's mark.
    const val DAIQUIRI_ID = "a120cb1f-fbef-5ba3-b501-b31bb9d74e35"
    const val GIMLET_ID = "e2affdef-611c-572b-b967-d9eacca704ab"

    /** Left the catalog: no IBA recipe uses it. */
    const val TONIC_WATER_ID = "7df30b64-c50f-4a0b-8efb-9bdeeaa24076"

    /** The ids of the 76 earlier ingredients that are still in the catalog. */
    val CARRIED_OVER_IDS = listOf(
      "f939fb8f-42d6-482e-9e08-7e54649983a2", // Absinthe
      "d8d0c100-960d-4d8f-88d2-6b61544aa080", // Agave nectar
      "f684c4f6-f496-4a50-9af2-8fa09c9cb981", // Aged rum
      "f64c17c8-79ae-46fb-be22-e19faa5b6783", // Amaretto
      "05f59dd6-534e-4e41-9244-64fe5fd97720", // Amaro Nonino
      "60344cbd-2857-4d4b-ae7c-4e3397b55dc1", // Angostura bitters
      "770be849-b429-4082-9d03-ff5e6a19c39c", // Aperol
      "92ddc671-3fbc-4c27-bb0a-901e4f9dd0c0", // Bénédictine
      "21db647b-6e67-420a-a939-2e5f5ec7350b", // Blended Scotch
      "4fbae725-76a6-445e-bdc1-9a0db7955b12", // Bourbon
      "a588f78b-cb2c-4b34-ae00-22f3b6a8f0c7", // Cachaça
      "3e09cb42-d7bc-4fb0-a925-0f5e1f50ffed", // Campari
      "e99dd788-14d1-41cf-8ec6-7e56ae4c066c", // Candied ginger
      "8f22b791-f484-4215-aa77-b752e42de9d6", // Champagne
      "e34a1744-6309-49f2-af12-acfd6f406581", // Cocktail cherry
      "6e4a37bf-ef05-4d49-ad84-9fe904fd3146", // Coconut cream
      "bb2ca551-9dfa-4c38-973a-d4078662a590", // Coffee beans
      "ca2a67ca-57b6-419e-aa1e-3013cc7cf245", // Coffee liqueur
      "43fc9bfe-4340-499f-a5f1-f0818da77b79", // Cognac
      "c1b12eab-5b79-47ce-95d2-732474b0d901", // Cola
      "b93a5f6f-a1a5-4084-b953-85801e34c713", // Cranberry juice
      "c1b4109a-580e-4299-ae82-76a339510fbf", // Crème de cassis
      "69d64f88-8755-487d-b8f8-2ff42a874f10", // Dark rum
      "b92cd406-4038-4029-bfee-8fa3e578c73f", // Dry vermouth
      "a68a8c91-c7bc-48a9-9608-9213e8a513a3", // Egg white
      "b8154d49-8520-4d10-9577-027dc6a6f1b6", // Espresso
      "4322ecb0-fd68-4ca3-aa02-96f541c89533", // Fernet-Branca
      "53d507a1-cdef-4a04-a562-6172337bd457", // Gin
      "30e57998-bbed-4ab3-92f2-6eaeade1c8ba", // Ginger ale
      "07710100-5a7f-4243-9741-9ce0d6acac68", // Ginger beer
      "3452dc17-a7c5-4b7e-a612-402a8999f0d2", // Grapefruit juice
      "9cffa8dc-8576-4a04-9640-cc0df96eeb2f", // Green Chartreuse
      "42265c14-e734-433a-af4a-645cb8e83e74", // Grenadine
      "9c74f9b1-0679-4995-83cb-b94d2115e2f3", // Heavy cream
      "209dabf8-9a94-4ba3-9174-0d0950f87e04", // Honey
      "648f751c-7253-451c-afad-653f3b0c5a4d", // Irish whiskey
      "47c83174-0e4e-41fe-9c60-399a1bb3358a", // Islay Scotch
      "2ff6743c-5765-4791-b586-18976a455b7f", // Lemon
      "e95ef1e0-8a0f-438b-80d3-79f912a1aa67", // Lemon juice
      "1bc8732c-5a2a-4bb2-8be0-37852da9e5fc", // Lime
      "b7835c30-799d-45a6-b569-f11b31578a7f", // Lime juice
      "e282a167-cc8d-4cbb-a120-7757be445eed", // Maraschino liqueur
      "4f4b8e8a-eea8-4677-b5ea-fdea63835e7b", // Mezcal
      "dc4519c0-404a-41fb-a07b-0fc1f32c5550", // Mint
      "41230f9b-61be-4ce5-9b38-2e0c48331eab", // Nutmeg
      "c7b8362a-a185-4520-ba01-aa5d6cee84f5", // Orange
      "383414fc-281a-4b7a-bc0e-ab22a5f7b14b", // Orange bitters
      "35ae99f8-cebd-4863-b8b0-9bee7070da78", // Orange curaçao
      "016a2a9e-c522-4ae9-a1f9-4c065e936770", // Orange juice
      "6846a473-2711-4c0e-87e2-c9ad8a8a4a74", // Orgeat
      "6ec2f7ae-5dbb-462f-af77-7014274ebaf1", // Overproof rum
      "711ff4fb-503d-4a15-87f1-00342d6fcf1e", // Peychaud's bitters
      "da09b8c5-563c-4bac-8eb8-620ce5e1e766", // Pineapple juice
      "a5ab1f3c-15aa-4ac8-ae05-5f2dc4f565dd", // Pisco
      "880b2dcf-6729-421f-968b-12b548d73586", // Prosecco
      "1c848b47-e16f-4dd7-ae6f-e08f0d958528", // Rye whiskey
      "ef292b7d-8f9d-4852-87f3-04d0bd600b33", // Salt
      "a0da79f5-65ca-4411-8921-c5945855f7e6", // Simple syrup
      "7cac63c6-72ed-4ead-ac1b-daba1089c0c7", // Soda water
      "a253e190-e39a-49b1-a4e1-5663f1ccbea2", // Sugar
      "007b8303-18c9-4eac-ba05-c46dde25d2f0", // Sweet vermouth
      "f288333e-54ce-4634-b9ff-c11215ea6d53", // Tequila blanco
      "686dc046-18f0-4d38-acb5-6ebe3a51bae9", // Tequila reposado
      "125db636-67d2-42dc-a1fe-54f8ca84305d", // Tomato juice
      "c6322f52-12f6-403e-aeb3-a889437750eb", // Triple sec
      "637120a6-3026-4e36-bfa3-705e21ace3c7", // Vodka
      "d383ff19-44cf-4c44-918d-8cd32e43e57a", // Vodka citron
      "86059626-55b4-4073-b9ff-6f5790324323", // White rum
      "15c79864-2a75-4c12-835c-fd0f4307aa16", // Yellow Chartreuse
    )
  }
}
