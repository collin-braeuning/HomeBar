package com.homebar.catalog

import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Liquor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.Instant
import java.util.Locale

/** The shared cases for what the filters list (`recipe-filter-cases.json`). */
class RecipeFilterTest {
  private val root = Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "recipe-filter-cases.json").readText())
    .jsonObject

  private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

  private fun JsonObject.flag(key: String) = get(key)?.jsonPrimitive?.boolean ?: false

  private fun JsonObject.names(key: String) = (get(key) as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()

  private fun JsonObject.objects(key: String) = getValue(key).jsonArray.map { it.jsonObject }

  private val liquors =
    root.objects("liquors").map { Liquor(it.text("name"), it.text("color").removePrefix("#").toInt(16)) }

  private val ingredients =
    root.objects("ingredients").map {
      Ingredient(
        it.text("id"),
        it.text("name"),
        IngredientCategory.fromWire(it.text("category"))!!,
        alwaysOwned = it.flag("alwaysOwned"),
        liquor = it["liquor"]?.jsonPrimitive?.content,
      )
    }

  /** A name with no entry stands for an ingredient the catalog lacks. */
  private fun idOf(name: String) = ingredients.firstOrNull { it.name == name }?.id ?: "no such ingredient: $name"

  private val drinks =
    root.objects("drinks").map { drink ->
      Recipe(
        drink.text("id"),
        drink.text("name"),
        descriptor = "",
        source = null,
        drink.objects("lines").map { line ->
          RecipeIngredientLine(
            idOf(line.text("ingredient")),
            amountQuarters = null,
            unit = null,
            preparation = null,
            optional = line.flag("optional"),
            alternatives = line.names("alternatives").map { LineChoice(idOf(it), null) },
          )
        },
        steps = emptyList(),
        updatedAt = Instant.EPOCH,
        deletedAt = null,
        ownerId = null,
      )
    }

  private val liquorOf = ingredients.mapNotNull { i -> i.liquor?.let { i.id to it } }.toMap()

  private fun favoritesNamed(names: List<String>) = drinks.filter { it.name in names }.mapTo(HashSet()) { it.id }

  private fun check() {
    val offered = root.getValue("offered").jsonObject
    assertEquals(offered.names("liquors"), offeredLiquors(drinks, ingredients, liquors).map { it.name })
    assertEquals(offered.names("ingredients"), offeredIngredients(drinks, ingredients).map { it.name })

    for (case in root.objects("cases")) {
      val name = case.text("name")
      val spec = case.getValue("filter").jsonObject
      val filter =
        RecipeFilter(
          spec.flag("favoritesOnly"),
          spec.names("liquors").toSet(),
          spec.names("ingredients").mapTo(HashSet(), ::idOf),
        )
      val search = spec["search"]?.jsonPrimitive?.content.orEmpty()
      val favorites = favoritesNamed((if ("favorites" in case) case else root).names("favorites"))
      val listed = drinks.filter { it.isListed(filter, search, favorites, liquorOf) }
      assertEquals(name, case.names("expected"), listed.map { it.name })
      if (listed.isEmpty()) {
        val message =
          when (nothingListed(filter, drinks, favorites)) {
            NothingListed.NO_FAVORITES -> "noFavorites"
            NothingListed.NO_MATCHES -> "noMatches"
          }
        assertEquals(name, case.text("nothing"), message)
      }
    }
  }

  @Test
  fun `the shared cases`() = check()

  @Test
  fun `the shared cases under a Turkish locale`() {
    val original = Locale.getDefault()
    try {
      Locale.setDefault(Locale.forLanguageTag("tr-TR"))
      check()
    } finally {
      Locale.setDefault(original)
    }
  }
}
