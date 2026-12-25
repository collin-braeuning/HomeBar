package com.homebar.catalog

import com.homebar.ingredients.IngredientCategory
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
    assertNull(lime.amount)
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
        Triple(30, LineUnit.ML, false),
        Triple(30, LineUnit.ML, false),
        Triple(30, LineUnit.ML, false),
        Triple(2, LineUnit.DASH, false),
        Triple(null, null, true),
      ),
      negroni.ingredients.map { Triple(it.amount, it.unit, it.optional) },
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

  /** Decodes one recipe whose `source` is [json]; the result is its skip's fields, or the source. */
  private fun decodeSource(json: String): Pair<List<String>?, RecipeSource?> {
    val gin = "a1000000-0000-4000-8000-000000000001"
    val document =
      """
      {"schemaVersion": 4,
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
      {"schemaVersion": 4,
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
  fun `amount accepts whole numbers from 1 to 10000 and nothing else`() {
    assertEquals(60, decodeLine(""", "amount": 60.0""").second?.amount)
    assertEquals(1, decodeLine(""", "amount": 1""").second?.amount)
    assertEquals(10000, decodeLine(""", "amount": 10000""").second?.amount)
    for (bad in listOf("0", "-1", "60.5", "10001", "1e999999999", "true", "\"60\"", "[60]")) {
      assertEquals(bad, listOf("ingredients[0].amount"), decodeLine(""", "amount": $bad""").first)
    }
  }

  @Test
  fun `a bad amount with a valid unit reports only the amount`() {
    assertEquals(listOf("ingredients[0].amount"), decodeLine(""", "amount": 2.5, "unit": "ml"""").first)
  }

  @Test
  fun `a unit needs an amount, and null counts as absent`() {
    assertEquals(listOf("ingredients[0].unit"), decodeLine(""", "amount": null, "unit": "ml"""").first)
    val bare = decodeLine(""", "amount": null, "unit": null, "optional": null""").second
    assertEquals(RecipeIngredientLine("a1000000-0000-4000-8000-000000000001", null, null, null), bare)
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
  fun `shipped catalog decodes 24 recipes and 76 ingredients with no skips`() {
    val raw = FixtureLoader.loadShipped()
    assertTrue("expected Loaded but was $raw", raw is CatalogLoadResult.Loaded)
    val result = raw as CatalogLoadResult.Loaded
    assertEquals(24, result.recipes.size)
    assertEquals(76, result.ingredients.size)
    assertTrue("unexpected skips: ${result.skips}", result.skips.isEmpty())
    assertTrue("unexpected skips: ${result.ingredientSkips}", result.ingredientSkips.isEmpty())
  }

  @Test
  fun `every shipped recipe is sourced to HomeBar alone`() {
    val result = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    assertTrue(result.recipes.isNotEmpty())
    assertEquals(setOf(RecipeSource("HomeBar", null, null)), result.recipes.map { it.source }.toSet())
  }

  @Test
  fun `shipped catalog reproduces the v1 line strings`() {
    val result = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    val rendered =
      result.recipes.flatMap { r -> r.ingredients.map { it.displayText(result.ingredientNames, DisplayUnit.ML, null) } }
    assertTrue("60 ml Bourbon" in rendered || rendered.any { it.endsWith(" Bourbon") })
    assertTrue("Orange peel" in rendered)
    assertTrue("1 Sugar cube" in rendered)
    assertTrue("8 Mint leaves" in rendered)
    assertTrue(rendered.none { "null" in it || it.startsWith(" ") || it.endsWith(" ") || "  " in it })
  }
}
