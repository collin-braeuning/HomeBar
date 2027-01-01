package com.homebar.catalog

import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Liquor
import com.homebar.units.DisplayUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogRepositoryTest {

  private fun loaded(name: String): CatalogLoadResult.Loaded {
    val result = FixtureLoader.load(name)
    assertTrue("expected Loaded for $name but was $result", result is CatalogLoadResult.Loaded)
    return result as CatalogLoadResult.Loaded
  }

  private fun failed(name: String) {
    val result = FixtureLoader.load(name)
    assertTrue("expected Failed for $name but was $result", result is CatalogLoadResult.Failed)
  }

  @Test
  fun `valid-minimal loads two recipes and four ingredients with no skips`() {
    val result = loaded("valid-minimal.json")
    assertEquals(2, result.recipes.size)
    assertEquals(7, result.ingredients.size)
    assertTrue(result.skips.isEmpty())
    assertTrue(result.ingredientSkips.isEmpty())
    assertTrue(!result.isEmpty)
  }

  @Test
  fun `valid-minimal decodes a null measure, a preparation and an empty steps array`() {
    val result = loaded("valid-minimal.json")
    val lime = result.recipes.flatMap { it.ingredients }.first { it.preparation == "wheel" }
    assertNull(lime.amountQuarters)
    assertNull(lime.unit)
    assertEquals("Lime", result.ingredientNames.getValue(lime.ingredientId))
    val negroni = result.recipes.first { it.name == "Negroni" }
    assertTrue(negroni.steps.isEmpty())
  }

  @Test
  fun `valid-minimal renders lines as measure name preparation`() {
    val result = loaded("valid-minimal.json")
    val daiquiri = result.recipes.first { it.name == "Daiquiri" }
    assertEquals(
      listOf("60 ml White rum", "25 ml Lime juice", "20 ml Simple syrup", "Lime wheel"),
      daiquiri.ingredients.map { it.displayText(result.ingredientNames, DisplayUnit.ML, null) },
    )
  }

  @Test
  fun `valid-minimal decodes every line shape`() {
    val negroni = loaded("valid-minimal.json").recipes.first { it.name == "Negroni" }
    assertEquals(
      listOf(
        Triple(120, LineUnit.ML, false),
        Triple(120, LineUnit.ML, false),
        Triple(120, LineUnit.ML, false),
        Triple(8, LineUnit.DASH, false),
        Triple(null, null, true),
      ),
      negroni.ingredients.map { Triple(it.amountQuarters, it.unit, it.optional) },
    )
  }

  @Test
  fun `v2-document is refused not read`() = failed("v2-document.json")

  @Test
  fun `line-fields-v3 loads two recipes and names every bad line field`() {
    val result = loaded("line-fields-v3.json")
    assertEquals(listOf("Every Shape", "Bad Optional"), result.recipes.map { it.name })
    assertEquals(listOf(false, false), result.recipes[1].ingredients.map { it.optional })
    assertEquals(listOf(2, 3, 4), result.skips.map { it.index })
    assertEquals(
      listOf(
        listOf(
          "ingredients[0].amount",
          "ingredients[1].amount",
          "ingredients[2].amount",
          "ingredients[3].amount",
        ),
        listOf("ingredients[0].unit", "ingredients[1].unit"),
        listOf("ingredients[0].measure"),
      ),
      result.skips.map { it.field },
    )
    assertTrue(result.ingredientSkips.isEmpty())
  }

  @Test
  fun `v3-document is refused not read`() = failed("v3-document.json")

  @Test
  fun `source-fields loads three recipes with their sources and names every bad source field`() {
    val result = loaded("source-fields.json")
    assertEquals(
      listOf(
        RecipeSource(
          "IBA Official Cocktails",
          "2023",
          "The Unforgettables",
          "https://iba-world.com/cocktails/all-cocktails/",
        ),
        RecipeSource("HomeBar", null, null),
        null,
      ),
      result.recipes.map { it.source },
    )
    assertEquals(listOf(3, 4, 5, 6, 7), result.skips.map { it.index })
    assertEquals(
      listOf(
        listOf("source"),
        listOf("source.name"),
        listOf("source.collection", "source.edition"),
        listOf("name"),
        listOf("source.url"),
      ),
      result.skips.map { it.field },
    )
    assertTrue(result.ingredientSkips.isEmpty())
  }

  @Test
  fun `v4-document is refused not read`() = failed("v4-document.json")

  @Test
  fun `v5-document is refused not read`() = failed("v5-document.json")

  @Test
  fun `v6-document is refused not read`() = failed("v6-document.json")

  @Test
  fun `v7-document is refused not read`() = failed("v7-document.json")

  @Test
  fun `v8-document is refused not read`() = failed("v8-document.json")

  @Test
  fun `v9-document is refused not read`() = failed("v9-document.json")

  @Test
  fun `v10-document is refused not read`() = failed("v10-document.json")

  @Test
  fun `liquors keeps each good entry, and the default color for a missing or bad one (CAT-076)`() {
    val result = loaded("liquors.json")
    assertEquals(
      listOf(
        Liquor("Whiskey", 0xFFA24A),
        Liquor("Gin", 0x45C1DE),
        Liquor("No color", Look.DEFAULT.color),
        Liquor("Bad color", Look.DEFAULT.color),
      ),
      result.liquors,
    )
  }

  @Test
  fun `liquors gives an ingredient only a listed name, and skips nothing (CAT-076)`() {
    val result = loaded("liquors.json")
    val none = listOf("No key", "Null", "Number", "Unlisted", "Wrong case", "Blank").map { it to null }
    assertEquals(
      listOf("Bourbon" to "Whiskey", "Old Tom" to "Gin") + none +
        listOf("Colorless" to "No color", "Miscolored" to "Bad color"),
      result.ingredients.map { it.name to it.liquor },
    )
    assertEquals(1, result.recipes.size)
    assertTrue(result.skips.isEmpty())
    assertTrue(result.ingredientSkips.isEmpty())
  }

  /** The rows of CAT-076 that `liquors.json` can't hold. */
  @Test
  fun `no liquors key, null or an object means no liquors (CAT-076)`() {
    for (liquors in listOf("", """"liquors": null,""", """"liquors": {"name": "Gin"},""")) {
      val document =
        """
        {"schemaVersion": 11, $liquors
         "ingredients": [{"id": "a1000000-0000-4000-8000-000000000001", "name": "Gin", "category": "spirit",
           "liquor": "Gin"}],
         "recipes": []}
        """
      val result = CatalogRepository(CatalogSource { document }, "inline.json").load() as CatalogLoadResult.Loaded
      assertTrue(liquors, result.liquors.isEmpty())
      assertEquals(liquors, listOf<String?>(null), result.ingredients.map { it.liquor })
    }
  }

  @Test
  fun `ingredient-colors reads either case and the default, and names each bad color (CAT-071)`() {
    val result = loaded("ingredient-colors.json")
    assertEquals(
      listOf("Upper" to 0xF7E36B, "Lower" to 0x9BC53D, "No color" to Look.DEFAULT.color),
      result.ingredients.map { it.name to it.color },
    )
    assertEquals((3..11).toList(), result.ingredientSkips.map { it.index })
    assertEquals(
      List(8) { listOf("color") } + listOf(listOf("category", "color")),
      result.ingredientSkips.map { it.field },
    )
    assertEquals(listOf("Three Good Colors"), result.recipes.map { it.name })
    assertEquals(listOf(listOf("ingredients[1].ingredientId")), result.skips.map { it.field })
  }

  @Test
  fun `line-choices reads alternatives, brands and grams (CAT-072, CAT-073)`() {
    val result = loaded("line-choices.json")
    val every = result.recipes.single()
    assertEquals("Every Choice", every.name)
    fun id(n: Int) = "a1000000-0000-4000-8000-00000000000$n"
    assertEquals(
      listOf(
        listOf(LineChoice(id(3), " Example "), LineChoice(id(2), "Goslings")),
        listOf(LineChoice(id(1)), LineChoice(id(2)), LineChoice(id(4))),
        listOf(LineChoice(id(1)), LineChoice(id(4)), LineChoice(id(3))),
        listOf(LineChoice(id(1))),
        listOf(LineChoice(id(1))),
        listOf(LineChoice(id(1))),
        listOf(LineChoice(id(6))),
        listOf(LineChoice(id(5))),
        listOf(LineChoice(id(1)), LineChoice(id(4)), LineChoice(id(2))),
      ),
      every.ingredients.map { it.choices },
    )
    assertEquals(
      listOf(680 to LineUnit.GRAM, 4 to LineUnit.GRAM),
      every.ingredients.subList(6, 8).map { it.amountQuarters to it.unit },
    )
  }

  @Test
  fun `line-choices counts only a true alwaysOwned (CAT-074)`() {
    val result = loaded("line-choices.json")
    assertEquals(listOf("Water"), result.ingredients.filter { it.alwaysOwned }.map { it.name })
    assertEquals(7, result.ingredients.size)
    assertEquals(listOf(listOf("category")), result.ingredientSkips.map { it.field })
  }

  @Test
  fun `line-choices names every bad alternative, brand and gram (CAT-022)`() {
    val result = loaded("line-choices.json")
    fun alternative(line: Int, n: Int, key: String = "") = "ingredients[$line].alternatives[$n]$key"
    assertEquals((1..7).toList(), result.skips.map { it.index })
    assertEquals(
      listOf(
        listOf("ingredients[0].alternatives", "ingredients[1].alternatives"),
        listOf(alternative(0, 0), alternative(0, 1)),
        (0..1).flatMap { line -> (0..1).map { alternative(line, it, ".ingredientId") } },
        listOf(alternative(0, 0, ".ingredientId"), alternative(1, 1, ".ingredientId")),
        listOf(
          "ingredients[0].brand",
          "ingredients[1].brand",
          alternative(2, 0, ".brand"),
          alternative(2, 1, ".ingredientId"),
        ),
        listOf("ingredients[0].unit", "ingredients[1].amount"),
        listOf(alternative(0, 0, ".ingredientId")),
      ),
      result.skips.map { it.field },
    )
  }

  @Test
  fun `line-choices drops what is past two alternatives, and says so for loaded recipes only (CAT-075)`() {
    val result = loaded("line-choices.json")
    val every = "b2000000-0000-4000-8000-000000000001"
    assertEquals(
      listOf(2, 8).map { DroppedAlternativesRecord(0, every, "ingredients[$it].alternatives", 3) },
      result.droppedAlternatives,
    )
  }

  @Test
  fun `look-fields loads every good look and names every bad look field`() {
    val result = loaded("look-fields.json")
    fun rocks(vararg garnish: Garnish) = Look(Glass.ROCKS, garnish.toList(), 0xE8412C)
    val cherry = Garnish(GarnishShape.CHERRY)
    fun peel(fruit: Fruit) = Garnish(GarnishShape.PEEL, fruit)
    fun slice(fruit: Fruit) = Garnish(GarnishShape.SLICE, fruit)
    val orange = slice(Fruit.ORANGE)
    assertEquals(
      listOf(
        rocks(orange),
        Look(Glass.FLUTE, emptyList(), 0xF08A2B),
        Look.DEFAULT,
        rocks(orange),
        Look(Glass.ROCKS, emptyList(), 0xE8412C, Ice.NONE),
        Look(Glass.WINE, emptyList(), 0xE8412C, Ice.CUBES),
        Look(Glass.JULEP, emptyList(), 0xE8412C, Ice.LARGE),
        Look(Glass.FLUTE, emptyList(), 0xE8412C, Ice.CRUSHED),
        rocks(),
        rocks(peel(Fruit.LEMON), peel(Fruit.LIME), peel(Fruit.ORANGE)),
        rocks(slice(Fruit.LEMON), slice(Fruit.LIME), slice(Fruit.GRAPEFRUIT)),
        rocks(peel(Fruit.GRAPEFRUIT), orange, Garnish(GarnishShape.PASSION_FRUIT)),
        rocks(cherry, Garnish(GarnishShape.PINEAPPLE), Garnish(GarnishShape.BERRY)),
        rocks(Garnish(GarnishShape.MINT), Garnish(GarnishShape.CELERY), Garnish(GarnishShape.SALT_RIM)),
        rocks(Garnish(GarnishShape.SUGAR_RIM)),
      ),
      result.recipes.map { it.look },
    )
    assertEquals((4..14).toList() + (26..38).toList(), result.skips.map { it.index })
    val look = listOf("look")
    val color = listOf("look.color")
    val all = listOf("look.color", "look.garnish", "look.glass", "look.ice")
    val list = listOf("look.garnish")
    fun items(vararg at: String) = at.map { "look.garnish$it" }
    assertEquals(
      listOf(
        look,
        look,
        listOf("look.color", "look.glass"),
        all,
        all,
        all,
        color,
        color,
        color,
        color,
        listOf("look", "name"),
        list,
        list,
        list,
        items("[0]", "[1]", "[2]"),
        items("[0].shape", "[1].shape", "[2].shape"),
        items("[0].shape"),
        items("[0].fruit", "[1].fruit", "[2].fruit"),
        items("[0].fruit"),
        items("[0].fruit", "[1].fruit"),
        items("[2]"),
        items("[1]"),
        items("[2]"),
        items("[0].fruit", "[1].fruit"),
      ),
      result.skips.map { it.field },
    )
    assertTrue(result.ingredientSkips.isEmpty())
  }

  @Test
  fun `every glass, garnish shape and fruit has its own wire value`() {
    assertEquals(
      "cocktail martini rocks highball flute wine goblet mug julep hurricane tiki".split(" "),
      Glass.entries.map { it.wire },
    )
    assertEquals(
      "peel slice cherry pineapple berry mint celery salt-rim sugar-rim passion-fruit".split(" "),
      GarnishShape.entries.map { it.wire },
    )
    assertEquals("lemon lime orange grapefruit".split(" "), Fruit.entries.map { it.wire })
    assertEquals(listOf(GarnishShape.PEEL, GarnishShape.SLICE), GarnishShape.entries.filter { it.takesFruit })
    assertEquals(16, Garnish.entries.size)
  }

  @Test
  fun `every kind of ice has its own wire value, and each glass its own ice`() {
    assertEquals("none cubes large crushed".split(" "), Ice.entries.map { it.wire })
    assertEquals(
      mapOf(
        Ice.CUBES to "rocks highball mug",
        Ice.CRUSHED to "julep",
        Ice.NONE to "cocktail martini flute wine goblet hurricane tiki",
      ),
      Glass.entries.groupBy { it.ownIce }.mapValues { (_, glasses) -> glasses.joinToString(" ") { it.wire } },
    )
  }

  @Test
  fun `the default look is a cocktail glass with no garnish in the shared neutral`() {
    assertEquals(Look(Glass.COCKTAIL, emptyList(), 0xABABB0), Look.DEFAULT)
  }

  @Test
  fun `line-fields-iba loads every new shape and names every bad line field`() {
    val result = loaded("line-fields-iba.json")
    assertEquals(listOf("Every Shape"), result.recipes.map { it.name })
    assertEquals(
      listOf(
        90 to LineUnit.ML,
        4 to LineUnit.DROP,
        2 to LineUnit.BARSPOON,
        8 to LineUnit.TEASPOON,
        4 to LineUnit.TABLESPOON,
        4 to LineUnit.SHOT,
        null to LineUnit.SPLASH,
        null to LineUnit.PINCH,
        null to LineUnit.TOP,
      ),
      result.recipes.single().ingredients.map { it.amountQuarters to it.unit },
    )
    assertEquals((1..7).toList(), result.skips.map { it.index })
    val amount = listOf("ingredients[0].amount")
    val unit = listOf("ingredients[0].unit")
    assertEquals(
      listOf(amount, amount, amount, amount, unit, unit, amount + unit),
      result.skips.map { it.field },
    )
    assertTrue(result.ingredientSkips.isEmpty())
  }

  /** Decodes one recipe whose `source` is [json]; the result is its skip's fields, or the source. */
  private fun decodeSource(json: String): Pair<List<String>?, RecipeSource?> {
    val gin = "a1000000-0000-4000-8000-000000000001"
    val document =
      """
      {"schemaVersion": 11,
       "ingredients": [{"id": "$gin", "name": "Gin", "category": "spirit"}],
       "recipes": [{"id": "1b4e28ba-2fa1-11d2-883f-0016d3cca427", "name": "One", "descriptor": "One source",
         "source": $json,
         "ingredients": [{"ingredientId": "$gin"}], "steps": [],
         "updatedAt": "2026-12-23T00:00:00Z", "deletedAt": null, "ownerId": null}]}
      """
    val result = CatalogRepository(CatalogSource { document }, "inline.json").load() as CatalogLoadResult.Loaded
    return result.skips.singleOrNull()?.field to result.recipes.singleOrNull()?.source
  }

  @Test
  fun `a source may be null, else needs a string name and string or null optional parts`() {
    assertEquals(null to null, decodeSource("null"))
    for (bad in listOf("[]", "3")) {
      assertEquals(bad, listOf("source"), decodeSource(bad).first)
    }
    for (bad in listOf("{}", """{"name": null}""", """{"name": 3}""")) {
      assertEquals(bad, listOf("source.name"), decodeSource(bad).first)
    }
    assertEquals(listOf("source.edition"), decodeSource("""{"name": "IBA", "edition": 2023}""").first)
    assertEquals(listOf("source.collection"), decodeSource("""{"name": "IBA", "collection": " "}""").first)
    assertEquals(
      RecipeSource("IBA", null, null),
      decodeSource("""{"name": "IBA", "collection": null}""").second,
    )
  }

  @Test
  fun `a source url is kept only when it is a web address`() {
    fun url(json: String) = decodeSource("""{"name": "IBA", "url": $json}""")
    val accepted =
      listOf(
        "https://iba-world.com",
        "https://iba-world.com/cocktails/all-cocktails/?page=2#top",
        "https://example.com/caf%C3%A9",
      )
    for (good in accepted) {
      assertEquals(good, good, url("\"$good\"").second?.url)
    }
    val refused =
      listOf(
        "\"http://iba-world.com\"",
        "\"iba-world.com\"",
        "\"https://\"",
        "\"https://localhost/\"",
        "\"https://iba-world.com/a b\"",
        "\"https://example.com/%zz\"",
        "\"https://iba-world.com/\\n\"",
        "\"javascript:alert(1)\"",
        "\"\"",
        "3",
      )
    for (bad in refused) {
      assertEquals(bad, listOf("source.url"), url(bad).first)
    }
    assertEquals(RecipeSource("IBA", null, null), url("null").second)
  }

  /** Decodes one Gin line carrying [keys]; the result is its skip's fields, or the decoded line. */
  private fun decodeLine(keys: String): Pair<List<String>?, RecipeIngredientLine?> {
    val gin = "a1000000-0000-4000-8000-000000000001"
    val document =
      """
      {"schemaVersion": 11,
       "ingredients": [{"id": "$gin", "name": "Gin", "category": "spirit"}],
       "recipes": [{"id": "1b4e28ba-2fa1-11d2-883f-0016d3cca427", "name": "One", "descriptor": "One line",
         "source": {"name": "HomeBar"},
         "ingredients": [{"ingredientId": "$gin"$keys}], "steps": [],
         "updatedAt": "2026-12-23T00:00:00Z", "deletedAt": null, "ownerId": null}]}
      """
    val result = CatalogRepository(CatalogSource { document }, "inline.json").load() as CatalogLoadResult.Loaded
    return result.skips.singleOrNull()?.field to result.recipes.singleOrNull()?.ingredients?.single()
  }

  @Test
  fun `amount accepts multiples of a quarter up to 10000 as its unit allows`() {
    fun quarters(amount: String, unit: String?) =
      decodeLine(""", "amount": $amount""" + (unit?.let { ""","unit": "$it"""" } ?: "")).second?.amountQuarters

    assertEquals(240, quarters("60.0", null))
    assertEquals(4, quarters("1", null))
    assertEquals(40000, quarters("10000", null))
    assertEquals(2, quarters("0.5", "ml"))
    assertEquals(90, quarters("22.50", "ml"))
    assertEquals(1, quarters("0.25", "barspoon"))
    assertEquals(3, quarters("7.5e-1", "tablespoon"))
    val notNumbers = listOf("true", "\"60\"", "[60]", "{}", "NaN", "Infinity", "-Infinity", "60d", "0x1p3", "+60")
    val badNumbers = listOf("0", "-1", "22.4", "0.3", "10000.25", "1e999999999", "1e-999999999")
    for (bad in notNumbers + badNumbers) {
      assertEquals(bad, listOf("ingredients[0].amount"), decodeLine(""", "amount": $bad""").first)
    }
  }

  @Test
  fun `each unit takes only the fractions and amounts its row allows`() {
    fun fields(keys: String) = decodeLine(keys).first
    val amount = listOf("ingredients[0].amount")
    for (unit in LineUnit.entries) {
      val wire = unit.wire
      val half = fields(""", "amount": 0.5, "unit": "$wire"""")
      val quarter = fields(""", "amount": 0.25, "unit": "$wire"""")
      val bare = fields(""", "unit": "$wire"""")
      val wantsHalf = unit in listOf(LineUnit.ML, LineUnit.BARSPOON, LineUnit.TEASPOON, LineUnit.TABLESPOON)
      val wantsQuarter = wantsHalf && unit != LineUnit.ML
      assertEquals(wire, if (wantsHalf) null else amount, half)
      assertEquals(wire, if (wantsQuarter) null else amount, quarter)
      val takesNone = unit in listOf(LineUnit.SPLASH, LineUnit.PINCH, LineUnit.TOP)
      assertEquals(wire, if (takesNone) null else listOf("ingredients[0].unit"), bare)
    }
  }

  @Test
  fun `a bad amount with a known unit reports only the amount`() {
    for (unit in listOf("ml", "teaspoon", "splash")) {
      val keys = """, "amount": "1", "unit": "$unit""""
      assertEquals(unit, listOf("ingredients[0].amount"), decodeLine(keys).first)
    }
  }

  @Test
  fun `only an unquoted true makes a line optional, and nothing else is a fault`() {
    assertEquals(true, decodeLine(""", "optional": true""").second?.optional)
    for (other in listOf("false", "null", "1", "0", "\"true\"", "\"yes\"", "[true]", "{}")) {
      val (fields, line) = decodeLine(""", "optional": $other""")
      assertNull(other, fields)
      assertEquals(other, false, line?.optional)
    }
  }

  @Test
  fun `any measure key is a fault, even null`() {
    assertEquals(listOf("ingredients[0].measure"), decodeLine(""", "measure": null""").first)
  }

  @Test
  fun `empty-catalog is the empty state not an error`() {
    val result = loaded("empty-catalog.json")
    assertTrue(result.recipes.isEmpty())
    assertTrue(result.ingredients.isEmpty())
    assertTrue(result.skips.isEmpty())
    assertTrue(result.isEmpty)
  }

  @Test
  fun `one-malformed-entry loads two recipes and records one skip`() {
    val result = loaded("one-malformed-entry.json")
    assertEquals(listOf("Daiquiri", "Negroni"), result.recipes.map { it.name })
    assertEquals(7, result.ingredients.size)
    assertEquals(1, result.skips.size)
    val skip = result.skips.single()
    assertEquals(1, skip.index)
    assertEquals("2c9e6679-7425-40de-944b-e07fc1f90ae7", skip.recipeId)
    assertEquals(listOf("ingredients"), skip.field)
    assertTrue(skip.reason.isNotEmpty())
  }

  @Test
  fun `unknown-schema-version is refused outright`() = failed("unknown-schema-version.json")

  @Test
  fun `v1-document is refused not read`() = failed("v1-document.json")

  @Test
  fun `not-json is the error state never the empty state`() = failed("not-json.json")

  @Test
  fun `missing source is the error state`() = failed("does-not-exist.json")

  @Test
  fun `dangling-reference skips the recipe and keeps every ingredient`() {
    val result = loaded("dangling-reference.json")
    assertEquals(listOf("Daiquiri"), result.recipes.map { it.name })
    assertEquals(7, result.ingredients.size)
    assertTrue(result.ingredientSkips.isEmpty())
    val skip = result.skips.single()
    assertEquals(1, skip.index)
    assertEquals("4c9e6679-7425-40de-944b-e07fc1f90ae7", skip.recipeId)
    assertEquals(listOf("ingredients[1].ingredientId"), skip.field)
  }

  @Test
  fun `malformed-ingredient cascades into every recipe that references it`() {
    val result = loaded("malformed-ingredient.json")
    assertEquals(2, result.ingredients.size)
    val ingredientSkip = result.ingredientSkips.single()
    assertEquals(1, ingredientSkip.index)
    assertEquals("a1000000-0000-4000-8000-000000000006", ingredientSkip.ingredientId)
    assertEquals(listOf("category"), ingredientSkip.field)
    // Negroni names the skipped Campari; Gin and Vermouth does not.
    assertEquals(listOf("Gin and Vermouth"), result.recipes.map { it.name })
    val recipeSkip = result.skips.single()
    assertEquals("1b4e28ba-2fa1-11d2-883f-0016d3cca427", recipeSkip.recipeId)
    assertEquals(listOf("ingredients[1].ingredientId"), recipeSkip.field)
  }

  @Test
  fun `mixed-case-ids compares identifiers case-insensitively`() {
    val result = loaded("mixed-case-ids.json")
    // The upper-case reference resolves; the case-only duplicate is skipped; ids are canonical.
    assertEquals(2, result.ingredients.size)
    assertEquals(1, result.recipes.size)
    assertTrue(result.skips.isEmpty())
    assertEquals(listOf(listOf("id")), result.ingredientSkips.map { it.field })
    assertEquals(listOf(2), result.ingredientSkips.map { it.index })
    assertTrue(result.ingredients.all { it.id == it.id.lowercase() })
  }

  @Test
  fun `multiple-failures reports every field sorted by code point`() {
    val result = loaded("multiple-failures.json")
    assertEquals(1, result.recipes.size)
    assertEquals(2, result.skips.size)
    assertEquals(
      listOf("ingredients[0].ingredientId", "ingredients[1].amount", "steps[1]"),
      result.skips[0].field,
    )
    // Code-point order: [10] sorts before [2]. Not numeric, not padded.
    assertEquals(listOf("ingredients[10].amount", "ingredients[2].amount"), result.skips[1].field)
  }

  @Test
  fun `absent-metadata-key faults on the key name and accumulates sorted`() {
    val result = loaded("absent-metadata-key.json")
    assertEquals(1, result.recipes.size)
    assertEquals(2, result.skips.size)
    assertEquals(listOf("deletedAt"), result.skips[0].field)
    assertEquals(listOf("deletedAt", "ownerId"), result.skips[1].field)
  }

  @Test
  fun `accumulation-edges keeps siblings and reports duplicates beside other faults`() {
    val result = loaded("accumulation-edges.json")
    assertEquals(2, result.ingredients.size)
    assertEquals(1, result.recipes.size)
    assertEquals(
      listOf(listOf("category", "name"), listOf("category", "id"), listOf("category")),
      result.ingredientSkips.map { it.field },
    )
    assertEquals(
      listOf(
        listOf("ingredients", "name"),
        listOf("ingredients", "name"),
        listOf("ingredients", "name"),
        listOf("descriptor", "id"),
      ),
      result.skips.map { it.field },
    )
  }

  @Test
  fun `unreferenced-ingredient loads normally`() {
    val result = loaded("unreferenced-ingredient.json")
    assertEquals(8, result.ingredients.size)
    assertEquals(1, result.recipes.size)
    assertTrue(result.skips.isEmpty())
    assertTrue(result.ingredientSkips.isEmpty())
    assertTrue(result.ingredients.any { it.name == "Orgeat" })
  }

  @Test
  fun `empty-ingredients skips every recipe and is still not an error`() {
    val result = loaded("empty-ingredients.json")
    assertTrue(result.recipes.isEmpty())
    assertTrue(result.ingredients.isEmpty())
    assertEquals(2, result.skips.size)
    // Every line names an ingredient that does not exist, so every line is reported.
    assertEquals(
      listOf(
        "ingredients[0].ingredientId",
        "ingredients[1].ingredientId",
        "ingredients[2].ingredientId",
        "ingredients[3].ingredientId",
      ),
      result.skips[0].field,
    )
    assertEquals(
      listOf("ingredients[0].ingredientId", "ingredients[1].ingredientId", "ingredients[2].ingredientId"),
      result.skips[1].field,
    )
    assertTrue(result.ingredientSkips.isEmpty())
    assertTrue(result.isEmpty)
  }

  @Test
  fun `category parsing rejects unknown values rather than defaulting`() {
    assertNull(IngredientCategory.fromWire("aperitivo"))
    assertNull(IngredientCategory.fromWire("Spirit"))
    assertEquals(
      setOf("spirit", "liqueur", "mixer", "juice", "syrup", "bitters", "garnish", "other"),
      IngredientCategory.entries.map { it.wire }.toSet(),
    )
  }

  @Test
  fun `shipped catalog decodes 105 recipes and 136 ingredients with no skips`() {
    val raw = FixtureLoader.loadShipped()
    assertTrue("expected Loaded but was $raw", raw is CatalogLoadResult.Loaded)
    val result = raw as CatalogLoadResult.Loaded
    assertEquals(105, result.recipes.size)
    assertEquals(136, result.ingredients.size)
    assertTrue("unexpected skips: ${result.skips}", result.skips.isEmpty())
    assertTrue("unexpected skips: ${result.ingredientSkips}", result.ingredientSkips.isEmpty())
  }

  @Test
  fun `every shipped recipe is sourced to the IBA alone`() {
    val result = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    fun iba(edition: String) =
      RecipeSource("IBA Official Cocktails", edition, null, "https://iba-world.com/cocktails/all-cocktails/")
    assertEquals(mapOf(iba("2023") to 90, iba("2026") to 15), result.recipes.groupingBy { it.source }.eachCount())
  }

  @Test
  fun `shipped catalog renders its line strings with no gaps`() {
    val result = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    val rendered =
      result.recipes.flatMap { r -> r.ingredients.map { it.displayText(result.ingredientNames, DisplayUnit.ML, null) } }
    assertTrue("45 ml Bourbon or Rye whiskey" in rendered)
    assertTrue("Orange peel" in rendered)
    assertTrue("1 Sugar cube" in rendered)
    assertTrue("6 Mint leaves" in rendered)
    assertTrue(rendered.none { "null" in it || it.startsWith(" ") || it.endsWith(" ") || "  " in it })
  }
}
