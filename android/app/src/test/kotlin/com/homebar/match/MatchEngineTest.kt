package com.homebar.match

import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.LineChoice
import com.homebar.catalog.LineUnit
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.catalog.RecipeSource
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.Instant

/**
 * Runs every case of the shared match fixture (constitution Principle V). One test per case id,
 * named with the id, so `scripts/verify-match-coverage.py` and the test report both show it.
 * The fixture is read from `specs/` directly; there is no copy to drift.
 */
class MatchEngineTest {

  @Test fun `empty-pantry`() = assertCase("empty-pantry")

  @Test fun `all-owned`() = assertCase("all-owned")

  @Test fun `optional-garnish-does-not-block`() = assertCase("optional-garnish-does-not-block")

  @Test fun `garnish-category-required-line`() = assertCase("garnish-category-required-line")

  @Test fun `one-away-ordered-by-unlock-score`() = assertCase("one-away-ordered-by-unlock-score")

  @Test fun `one-away-tie-broken-by-missing-name`() = assertCase("one-away-tie-broken-by-missing-name")

  @Test fun `duplicate-line-counts-once`() = assertCase("duplicate-line-counts-once")

  @Test fun `owned-ids-compare-case-insensitively`() = assertCase("owned-ids-compare-case-insensitively")

  @Test fun `unknown-and-unreferenced-owned-ids-ignored`() = assertCase("unknown-and-unreferenced-owned-ids-ignored")

  @Test fun `next-bottles-capped-at-three`() = assertCase("next-bottles-capped-at-three")

  @Test fun `every-required-owned-no-garnish`() = assertCase("every-required-owned-no-garnish")

  @Test fun `unmarked-garnish-blocks`() = assertCase("unmarked-garnish-blocks")

  @Test fun `unmarked-garnish-owned-is-ready`() = assertCase("unmarked-garnish-owned-is-ready")

  @Test fun `marked-line-with-measure-is-optional`() = assertCase("marked-line-with-measure-is-optional")

  @Test fun `same-ingredient-optional-and-required-is-required`() = assertCase(
    "same-ingredient-optional-and-required-is-required",
  )

  @Test fun `either-choice-owned`() = assertCase("either-choice-owned")

  @Test fun `other-choice-owned`() = assertCase("other-choice-owned")

  @Test fun `unowned-choice-counts-once`() = assertCase("unowned-choice-counts-once")

  @Test fun `two-choices-missing`() = assertCase("two-choices-missing")

  @Test fun `same-choices-on-two-lines`() = assertCase("same-choices-on-two-lines")

  @Test fun `need-inside-another`() = assertCase("need-inside-another")

  @Test fun `optional-choice`() = assertCase("optional-choice")

  @Test fun `unlock-score-with-choice`() = assertCase("unlock-score-with-choice")

  @Test fun `next-bottle-skipped-for-twin`() = assertCase("next-bottle-skipped-for-twin")

  @Test fun `next-bottle-kept-when-no-one-bottle-covers-it`() = assertCase(
    "next-bottle-kept-when-no-one-bottle-covers-it",
  )

  @Test fun `one-bottle-settles-two-needs`() = assertCase("one-bottle-settles-two-needs")

  @Test fun `water-never-missing`() = assertCase("water-never-missing")

  @Test fun `only-always-owned-lines`() = assertCase("only-always-owned-lines")

  @Test fun `stray-water-mark`() = assertCase("stray-water-mark")

  @Test fun `choice-with-always-owned`() = assertCase("choice-with-always-owned")

  @Test
  fun `the fixture is match contract version 4`() {
    assertEquals(4, fixture.version)
  }

  @Test
  fun `the shipped Margarita is ready without its salt rim`() = assertReadyWithout("Margarita", "Salt")

  @Test
  fun `the shipped Lemon Drop Martini is ready without its sugar rim`() =
    assertReadyWithout("Lemon Drop Martini", "Sugar")

  /** Owns everything the shipped [recipeName] requires, but not its [rim]. */
  private fun assertReadyWithout(recipeName: String, rim: String) {
    val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    val recipe = shipped.recipes.single { it.name == recipeName }
    val rimId = shipped.ingredients.single { it.name == rim }.id
    val owned = recipe.ingredients.map { it.ingredientId }.toSet() - rimId

    val outcome = MatchEngine.match(shipped.ingredients, shipped.recipes, owned)

    val result = outcome.ready.single { it.recipeId == recipe.id }
    assertEquals(listOf(listOf(rimId)), result.optionalMissing)
  }

  private fun assertCase(id: String) {
    val case = fixture.cases.single { it.str("id") == id }
    val owned = case.array("owned").map { it.jsonPrimitive.content }.toSet()
    val recipes = case["recipes"]?.let { decodeRecipes(case.array("recipes")) } ?: fixture.recipes
    val outcome = MatchEngine.match(fixture.ingredients, recipes, owned)
    val expected = case.getValue("expected").jsonObject

    for ((key, group) in GROUPS) {
      assertEquals(
        "$id: group $key",
        expected.array(key).map { describeExpected(it.jsonObject, key) },
        outcome.group(group).map { describe(it, recipes) },
      )
    }
    assertEquals(
      "$id: nextBottles",
      expected.array("nextBottles").map {
        val o = it.jsonObject
        "${o.str("ingredient")} ready=${o.int("readyUnlocks")} closer=${o.int("recipesCloser")}"
      },
      outcome.nextBottles.map {
        "${ingredientName(it.ingredientId)} ready=${it.readyUnlocks} closer=${it.recipesCloser}"
      },
    )
  }

  private fun describeExpected(o: JsonObject, key: String): String {
    val score = if (key == "oneAway" || key == "twoAway") o.int("unlockScore") else 0
    return listOf(
      o.str("recipe"),
      o.str("tier"),
      o.array("missing").joinToString(",") { need -> need.jsonArray.joinToString("/") { it.jsonPrimitive.content } },
      o.array("optionalMissing").joinToString(",") { need ->
        need.jsonArray.joinToString("/") { it.jsonPrimitive.content }
      },
      "score=$score",
    ).joinToString(" | ")
  }

  private fun describe(r: MatchResult, recipes: List<Recipe>): String = listOf(
    recipes.single { it.id == r.recipeId }.name,
    TIER_WIRE.getValue(r.tier),
    r.missing.joinToString(",", transform = ::needNames),
    r.optionalMissing.joinToString(",", transform = ::needNames),
    "score=${r.unlockScore}",
  ).joinToString(" | ")

  private fun needNames(need: Need) = need.joinToString("/", transform = ::ingredientName)

  private fun ingredientName(id: String) = fixture.ingredients.single { it.id == id }.name

  private class Fixture(
    val version: Int,
    val ingredients: List<Ingredient>,
    val recipes: List<Recipe>,
    val cases: List<JsonObject>,
  )

  private companion object {
    val GROUPS = listOf(
      "ready" to MatchGroup.READY,
      "oneAway" to MatchGroup.ONE_AWAY,
      "twoAway" to MatchGroup.TWO_AWAY,
      "notYet" to MatchGroup.NOT_YET,
    )
    val TIER_WIRE = mapOf(
      MatchTier.READY to "ready",
      MatchTier.MISSING_ONE to "missingOne",
      MatchTier.UNAVAILABLE to "unavailable",
    )

    fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content
    fun JsonObject.int(key: String) = getValue(key).jsonPrimitive.int
    fun JsonObject.array(key: String): JsonArray = getValue(key).jsonArray

    fun decodeRecipes(entries: JsonArray): List<Recipe> = entries.map {
      val o = it.jsonObject
      Recipe(
        id = o.str("id"),
        name = o.str("name"),
        descriptor = "",
        source = RecipeSource("HomeBar", null, null),
        ingredients = o.array("ingredients").map { line ->
          val l = line.jsonObject
          RecipeIngredientLine(
            ingredientId = l.str("ingredientId"),
            amountQuarters = l["amount"]?.jsonPrimitive?.int?.times(4),
            unit = l["unit"]?.jsonPrimitive?.content?.let { wire -> LineUnit.entries.single { it.wire == wire } },
            preparation = l["preparation"]?.jsonPrimitive?.content,
            optional = l["optional"]?.jsonPrimitive?.boolean ?: false,
            alternatives = l["alternatives"]?.jsonArray.orEmpty().map { a ->
              LineChoice(a.jsonObject.str("ingredientId"))
            },
          )
        },
        steps = emptyList(),
        updatedAt = Instant.EPOCH,
        deletedAt = null,
        ownerId = null,
      )
    }

    // Gradle runs unit tests from the module directory (android/app), as FixtureLoader notes.
    val fixture: Fixture by lazy {
      val moduleDir = File(System.getProperty("user.dir") ?: error("user.dir is unset"))
      val file = File(moduleDir, "../../specs/contracts/fixtures/match/match-cases.json").canonicalFile
      val root = Json.parseToJsonElement(file.readText()).jsonObject
      val catalog = root.getValue("catalog").jsonObject
      val ingredients = catalog.array("ingredients").map {
        val o = it.jsonObject
        Ingredient(
          id = o.str("id"),
          name = o.str("name"),
          category = IngredientCategory.fromWire(o.str("category")) ?: error("bad category in fixture"),
          alwaysOwned = o["alwaysOwned"]?.jsonPrimitive?.boolean ?: false,
        )
      }
      val recipes = decodeRecipes(catalog.array("recipes"))
      Fixture(root.int("matchContractVersion"), ingredients, recipes, root.array("cases").map { it.jsonObject })
    }
  }
}
