package com.homebar.catalog

import java.io.IOException
import java.time.format.DateTimeParseException
import java.time.Instant
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * Loads the bundled catalog.
 *
 * Catalog-level problems (unreadable, not JSON, unknown schemaVersion) yield
 * [CatalogLoadResult.Failed]. Entry-level problems skip the entry and record a [SkipRecord].
 * Validation is hand-written over the JSON tree so each skip names the failing field.
 *
 * TODO(ANDROID_DI_MECHANISM): constructor injection only until research R1 is settled.
 */
class CatalogRepository(
  private val source: CatalogSource,
  private val sourceName: String = DEFAULT_SOURCE_NAME,
) {

  fun load(): CatalogLoadResult {
    val text =
      try {
        source.read(sourceName)
      } catch (e: IOException) {
        return CatalogLoadResult.Failed("Could not read $sourceName: ${e.message}")
      }

    val root =
      try {
        Json.parseToJsonElement(text)
      } catch (e: SerializationException) {
        return CatalogLoadResult.Failed("Not valid JSON: ${e.message}")
      }
    if (root !is JsonObject) return CatalogLoadResult.Failed("Top-level value is not an object")

    // Version gate first (FR-017): refuse before looking at the recipes array.
    val versionElement = root["schemaVersion"]
    val version =
      (versionElement as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
        ?: return CatalogLoadResult.Failed("schemaVersion missing or not an integer")
    if (version != SUPPORTED_SCHEMA_VERSION) {
      return CatalogLoadResult.Failed("Unknown schemaVersion $version")
    }

    val entries =
      root["recipes"] as? JsonArray ?: return CatalogLoadResult.Failed("recipes missing or not an array")

    val recipes = mutableListOf<Recipe>()
    val skips = mutableListOf<SkipRecord>()
    val seenIds = mutableSetOf<String>()

    entries.forEachIndexed { index, element ->
      try {
        val recipe = decodeRecipe(element)
        if (!seenIds.add(recipe.id)) throw InvalidEntry("id", "duplicate id")
        recipes += recipe
      } catch (e: InvalidEntry) {
        val id = ((element as? JsonObject)?.get("id") as? JsonPrimitive)?.takeIf { it.isString }?.content
        skips += SkipRecord(index = index, recipeId = id, field = e.field, reason = e.reason)
      }
    }
    return CatalogLoadResult.Loaded(recipes, skips)
  }

  private class InvalidEntry(val field: String, val reason: String) : Exception("$field: $reason")

  private fun decodeRecipe(element: JsonElement): Recipe {
    if (element !is JsonObject) throw InvalidEntry("recipe", "entry is not an object")

    // Field order matters for parity: a recipe that breaks several rules reports the
    // first one hit, so iOS and Android must check in the same order or the same
    // document yields different SkipRecords on each platform.
    val id = uuid(element, "id", nullable = false)!!
    val name = nonEmptyString(element, "name")
    val descriptor = nonEmptyString(element, "descriptor")

    val ingredientsArray =
      element["ingredients"] as? JsonArray
        ?: throw InvalidEntry("ingredients", "missing or not an array")
    if (ingredientsArray.isEmpty()) throw InvalidEntry("ingredients", "must contain at least one entry")
    val ingredients = ingredientsArray.mapIndexed { i, e -> decodeIngredient(e, i) }

    val stepsArray =
      element["steps"] as? JsonArray ?: throw InvalidEntry("steps", "missing or not an array")
    val steps =
      stepsArray.mapIndexed { i, e ->
        val s = (e as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (s.isNullOrEmpty()) throw InvalidEntry("steps[$i]", "must be a non-empty string")
        s
      }

    val updatedAt = timestamp(element, "updatedAt", nullable = false)!!
    val deletedAt = timestamp(element, "deletedAt", nullable = true)
    val ownerId = uuid(element, "ownerId", nullable = true)

    return Recipe(id, name, descriptor, ingredients, steps, updatedAt, deletedAt, ownerId)
  }

  // Failures inside an ingredient name the exact path — `ingredients[2].measure`, not a
  // bare `ingredients` — so a diagnostic points at the entry to fix. iOS emits the same
  // paths; the convention is part of the contract, not a platform detail.
  private fun decodeIngredient(element: JsonElement, i: Int): IngredientEntry {
    val prefix = "ingredients[$i]"
    if (element !is JsonObject) throw InvalidEntry(prefix, "not an object")
    val name =
      (element["name"] as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
        ?: throw InvalidEntry("$prefix.name", "must be a non-empty string")
    // The schema requires the `measure` key on every entry; null is how a garnish says
    // "no measure". A missing key is malformed, not an implicit null.
    val measure =
      when (val m = element["measure"]) {
        null -> throw InvalidEntry("$prefix.measure", "key is missing")
        JsonNull -> null
        is JsonPrimitive ->
          if (m.isString && m.content.isNotEmpty()) m.content
          else throw InvalidEntry("$prefix.measure", "must be a non-empty string or null")
        else -> throw InvalidEntry("$prefix.measure", "must be a string or null")
      }
    return IngredientEntry(name, measure)
  }

  private fun nonEmptyString(obj: JsonObject, key: String): String =
    (obj[key] as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
      ?: throw InvalidEntry(key, "must be a non-empty string")

  private fun uuid(obj: JsonObject, key: String, nullable: Boolean): String? {
    val value = obj[key]
    if (value == JsonNull && nullable) return null
    val s =
      (value as? JsonPrimitive)?.takeIf { it.isString }?.content
        ?: throw InvalidEntry(key, if (nullable) "must be a UUID string or null" else "must be a UUID string")
    if (!UUID_PATTERN.matches(s)) throw InvalidEntry(key, "not a UUID")
    return s
  }

  private fun timestamp(obj: JsonObject, key: String, nullable: Boolean): Instant? {
    val value = obj[key]
    if (value == JsonNull && nullable) return null
    val s =
      (value as? JsonPrimitive)?.takeIf { it.isString }?.content
        ?: throw InvalidEntry(key, "must be an ISO 8601 timestamp string")
    return try {
      Instant.parse(s)
    } catch (e: DateTimeParseException) {
      throw InvalidEntry(key, "not an ISO 8601 UTC timestamp: ${e.message}")
    }
  }

  companion object {
    const val DEFAULT_SOURCE_NAME = "recipes.json"
    const val SUPPORTED_SCHEMA_VERSION = 1
    private val UUID_PATTERN =
      Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
  }
}
