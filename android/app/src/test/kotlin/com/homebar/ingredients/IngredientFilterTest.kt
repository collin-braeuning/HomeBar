package com.homebar.ingredients

import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.FixtureLoader
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Every case in `filter-cases.json`, in order (contracts/filtering.md, "Fixtures"). iOS asserts the
 * same file, so the two platforms agree on every visible list. [turkishLocale] runs the whole table
 * again with the process locale forced to Turkish, because every case passes under English whether
 * or not step 4 was implemented correctly.
 */
class IngredientFilterTest {
  private val root: JsonObject =
    Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "filter-cases.json").readText()).jsonObject

  private val ingredients =
    root["ingredients"]!!.jsonArray
      .map { it.jsonObject }
      .map {
        Ingredient(
          it["id"]!!.jsonPrimitive.content,
          it["name"]!!.jsonPrimitive.content,
          IngredientCategory.fromWire(it["category"]!!.jsonPrimitive.content)!!,
        )
      }
      .inDisplayOrder()

  private fun ids(pantry: JsonObject, key: String) = pantry[key]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()

  private fun runAllCases() {
    val cases = root["cases"]!!.jsonArray
    assertEquals(26, cases.size)
    for (c in cases.map { it.jsonObject }) {
      val name = c["name"]!!.jsonPrimitive.content
      val criteria =
        FilterCriteria(
          query = c["query"]!!.jsonPrimitive.content,
          categories = c["categories"]!!
            .jsonArray
            .map { IngredientCategory.fromWire(it.jsonPrimitive.content)!! }
            .toSet(),
          ownedOnly = c["ownedOnly"]!!.jsonPrimitive.boolean,
        )
      val pantry = (c["pantryOverride"] ?: root["pantry"]!!).jsonObject
      // Soft-deleted ingredients are owned-then-unmarked, so ownership is "owned minus deleted".
      val owned = (ids(pantry, "owned") - ids(pantry, "softDeleted").toSet()).toSet()
      val expected = c["expectedNames"]!!.jsonArray.map { it.jsonPrimitive.content }
      assertEquals(name, expected, ingredients.filtered(criteria, owned).map { it.name })
    }
  }

  @Test fun `every shared filter case yields exactly the listed names in order`() = runAllCases()

  @Test
  fun turkishLocale() {
    val original = Locale.getDefault()
    Locale.setDefault(Locale.forLanguageTag("tr-TR"))
    try {
      runAllCases()
    } finally {
      Locale.setDefault(original)
    }
  }

  @Test
  fun `a query that normalises to nothing is not an active criterion`() {
    assertFalse(FilterCriteria(query = "   ").isActive)
    assertTrue(FilterCriteria(query = "a").isActive)
    assertTrue(FilterCriteria(ownedOnly = true).isActive)
    assertTrue(FilterCriteria(categories = setOf(IngredientCategory.SPIRIT)).isActive)
  }

  /**
   * T104, SC-004. A claim about what ships, so it runs over the real `catalog.json` and not the
   * fixture set: every ingredient is found by any substring of its own normalised name, and typing
   * its name one character at a time only ever narrows the list, with no submit step because the
   * filter is a pure function of the criteria.
   */
  @Test
  fun `every shipped ingredient is reachable by substrings of its own name`() {
    val shipped = FixtureLoader.loadShipped()
    assertTrue("expected Loaded but was $shipped", shipped is CatalogLoadResult.Loaded)
    val all = (shipped as CatalogLoadResult.Loaded).ingredients.inDisplayOrder()
    assertTrue(all.isNotEmpty())
    for (ingredient in all) {
      val normalised = normalizeIngredientName(ingredient.name)
      for (start in normalised.indices) {
        for (end in start + 1..normalised.length) {
          val needle = normalised.substring(start, end)
          if (needle.isBlank()) continue
          val hits = all.filtered(FilterCriteria(query = needle), emptySet())
          assertTrue("\"$needle\" must find ${ingredient.name}", ingredient in hits)
        }
      }
    }
  }

  @Test
  fun `typing a shipped name one character at a time narrows at each keystroke`() {
    val all = (FixtureLoader.loadShipped() as CatalogLoadResult.Loaded).ingredients.inDisplayOrder()
    for (ingredient in all) {
      var previous = all
      for (typed in 1..ingredient.name.length) {
        val query = ingredient.name.take(typed)
        if (normalizeIngredientName(query).isEmpty()) continue
        val shown = all.filtered(FilterCriteria(query = query), emptySet())
        assertTrue("\"$query\" must still show ${ingredient.name}", ingredient in shown)
        // Narrowing, never widening: the list after a keystroke is a subset of the one before.
        assertTrue("\"$query\" widened the list", previous.containsAll(shown))
        previous = shown
      }
    }
  }
}
