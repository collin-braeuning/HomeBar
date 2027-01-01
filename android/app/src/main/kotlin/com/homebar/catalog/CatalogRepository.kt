package com.homebar.catalog

import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Liquor
import com.homebar.ingredients.normalizeIngredientName
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Loads the bundled catalog.
 *
 * Catalog-level problems (unreadable, not JSON, unknown schemaVersion) yield
 * [CatalogLoadResult.Failed]. Entry-level problems skip the entry and record a [SkipRecord].
 * Validation is hand-written over the JSON tree so each skip names the failing field.
 *
 * TODO(ANDROID_DI_MECHANISM): constructor injection only until research R1 is settled.
 */
class CatalogRepository(private val source: CatalogSource, private val sourceName: String = DEFAULT_SOURCE_NAME) {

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

    // Version gate first (CAT-006): refuse before looking at the recipes array.
    val versionElement = root["schemaVersion"]
    val version =
      (versionElement as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
        ?: return CatalogLoadResult.Failed("schemaVersion missing or not an integer")
    if (version != SUPPORTED_SCHEMA_VERSION) {
      return CatalogLoadResult.Failed("Unknown schemaVersion $version")
    }

    val ingredientEntries =
      root["ingredients"] as? JsonArray
        ?: return CatalogLoadResult.Failed("ingredients missing or not an array")
    val recipeEntries =
      root["recipes"] as? JsonArray ?: return CatalogLoadResult.Failed("recipes missing or not an array")

    val liquors = decodeLiquors(root["liquors"])
    val liquorNames = liquors.mapTo(HashSet()) { it.name }

    // Ingredients first: recipes resolve their lines against what actually loaded, so a
    // skipped ingredient cascades into every recipe that names it.
    val ingredients = mutableListOf<Ingredient>()
    val ingredientSkips = mutableListOf<IngredientSkipRecord>()
    val seenIngredientIds = mutableSetOf<String>()
    val seenIngredientNames = mutableSetOf<String>()

    ingredientEntries.forEachIndexed { index, element ->
      try {
        // Reserved only by an entry that loads: a malformed entry never consumes an id or
        // name, though a duplicate is still reported alongside its other faults.
        val ingredient = decodeIngredient(element, seenIngredientIds, seenIngredientNames, liquorNames)
        seenIngredientIds += ingredient.id
        seenIngredientNames += normalizeIngredientName(ingredient.name)
        ingredients += ingredient
      } catch (e: InvalidEntry) {
        val id = ((element as? JsonObject)?.get("id") as? JsonPrimitive)?.takeIf { it.isString }?.content
        ingredientSkips += IngredientSkipRecord(index, id, e.fields, e.reason)
      }
    }
    val knownIngredientIds = ingredients.mapTo(HashSet()) { it.id }

    val recipes = mutableListOf<Recipe>()
    val skips = mutableListOf<SkipRecord>()
    val seenIds = mutableSetOf<String>()
    val dropped = mutableListOf<DroppedAlternativesRecord>()

    recipeEntries.forEachIndexed { index, element ->
      try {
        val recipe = decodeRecipe(element, knownIngredientIds, seenIds)
        seenIds += recipe.id
        recipes += recipe
        // Only now: a skipped recipe reports no dropped alternatives.
        dropped += droppedAlternatives(element as JsonObject, index)
      } catch (e: InvalidEntry) {
        val id = ((element as? JsonObject)?.get("id") as? JsonPrimitive)?.takeIf { it.isString }?.content
        skips += SkipRecord(index = index, recipeId = id, field = e.fields, reason = e.reason)
      }
    }
    return CatalogLoadResult.Loaded(recipes, skips, ingredients, ingredientSkips, dropped, liquors)
  }

  /**
   * The kinds of spirit (CAT-076). Nothing here is a fault: they only filter, so a bad entry is left
   * out rather than costing anyone a drink.
   */
  private fun decodeLiquors(value: JsonElement?): List<Liquor> = (value as? JsonArray).orEmpty()
    .mapNotNull { element ->
      val entry = element as? JsonObject ?: return@mapNotNull null
      val name = string(entry["name"])?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
      Liquor(name, colorValue(entry["color"]) ?: Look.DEFAULT.color)
    }
    .distinctBy { it.name }

  /** The lines of a recipe that loaded which held more alternatives than are read (CAT-075). */
  private fun droppedAlternatives(recipe: JsonObject, index: Int): List<DroppedAlternativesRecord> {
    val id = (recipe["id"] as JsonPrimitive).content
    return (recipe["ingredients"] as JsonArray).mapIndexedNotNull { i, line ->
      val count = ((line as JsonObject)["alternatives"] as? JsonArray)?.size ?: 0
      if (count <= RecipeIngredientLine.MAX_ALTERNATIVES) return@mapIndexedNotNull null
      DroppedAlternativesRecord(index, id, "ingredients[$i].alternatives", count)
    }
  }

  /**
   * Collects every failure of one entry. [InvalidEntry.fields] is sorted with plain `sorted()`:
   * code-point order, no collator, so `ingredients[10]` precedes `ingredients[2]` on both
   * platforms. Do not pad or sort numerically; that order is the contract.
   */
  private class Faults {
    private val found = mutableListOf<Pair<String, String>>()

    fun add(field: String, reason: String) {
      found += field to reason
    }

    fun throwIfAny() {
      if (found.isEmpty()) return
      val fields = found.map { it.first }.distinct().sorted()
      val reason = fields.joinToString("; ") { f -> "$f: ${found.first { it.first == f }.second}" }
      throw InvalidEntry(fields, reason)
    }
  }

  private class InvalidEntry(val fields: List<String>, val reason: String) : Exception("$fields: $reason")

  private fun decodeIngredient(
    element: JsonElement,
    seenIds: Set<String>,
    seenNames: Set<String>,
    liquorNames: Set<String>,
  ): Ingredient {
    if (element !is JsonObject) throw InvalidEntry(listOf("ingredient"), "entry is not an object")
    val faults = Faults()
    val id = uuid(element, "id", faults)
    val name = nonEmptyString(element, "name", faults)
    // A name of only whitespace normalises to nothing and could never be searched for.
    if (name != null && normalizeIngredientName(name).isEmpty()) faults.add("name", "must not be blank")
    val wire = (element["category"] as? JsonPrimitive)?.takeIf { it.isString }?.content
    val category = wire?.let(IngredientCategory::fromWire)
    if (category == null) faults.add("category", "not one of the eight known categories: $wire")
    // An absent color is the default, which is not a fault; a null one is (CAT-071).
    val color = element["color"]?.let { hexColor(it, "color", faults) } ?: Look.DEFAULT.color
    if (id != null && id in seenIds) faults.add("id", "duplicate id")
    if (name != null && normalizeIngredientName(name) in seenNames) {
      faults.add("name", "duplicates another ingredient after normalisation")
    }
    faults.throwIfAny()
    val liquor = string(element["liquor"])?.takeIf { it in liquorNames }
    return Ingredient(id!!, name!!, category!!, color, isTrue(element["alwaysOwned"]), liquor)
  }

  private fun decodeRecipe(element: JsonElement, knownIngredientIds: Set<String>, seenIds: Set<String>): Recipe {
    if (element !is JsonObject) throw InvalidEntry(listOf("recipe"), "entry is not an object")
    val faults = Faults()

    val id = uuid(element, "id", faults)
    if (id != null && id in seenIds) faults.add("id", "duplicate id")
    val name = nonEmptyString(element, "name", faults)
    val descriptor = nonEmptyString(element, "descriptor", faults)
    val source = decodeSource(element, faults)
    val look = decodeLook(element, faults)

    // A structural failure blocks only what is nested inside it, never its siblings.
    val ingredientsArray = element["ingredients"] as? JsonArray
    val ingredients =
      if (ingredientsArray == null || ingredientsArray.isEmpty()) {
        faults.add("ingredients", "missing, not an array, or empty")
        emptyList()
      } else {
        ingredientsArray.mapIndexedNotNull { i, e -> decodeLine(e, i, knownIngredientIds, faults) }
      }

    val stepsArray = element["steps"] as? JsonArray
    val steps = mutableListOf<String>()
    if (stepsArray == null) {
      faults.add("steps", "missing or not an array")
    } else {
      stepsArray.forEachIndexed { i, e ->
        val s = (e as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (s == null || s.isBlank()) {
          faults.add("steps[$i]", "must be a non-blank string")
        } else {
          steps += s
        }
      }
    }

    val updatedAt = timestamp(element, "updatedAt", faults, nullable = false)
    val deletedAt = timestamp(element, "deletedAt", faults, nullable = true)
    val ownerId = uuid(element, "ownerId", faults, nullable = true)

    faults.throwIfAny()
    return Recipe(id!!, name!!, descriptor!!, source, ingredients, steps, updatedAt!!, deletedAt, ownerId, look!!)
  }

  /**
   * Absent or null means no source, which is not a fault. Anything else that is not an object
   * reports `source` alone: there is nothing inside to examine.
   */
  private fun decodeSource(recipe: JsonObject, faults: Faults): RecipeSource? {
    val value = recipe["source"]
    if (value == null || value == JsonNull) return null
    val source = value as? JsonObject
    if (source == null) {
      faults.add("source", "not an object")
      return null
    }
    val name = (source["name"] as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotBlank() }?.content
    if (name == null) faults.add("source.name", "must be a non-empty string")
    val edition = optionalText(source, "edition", "source", faults)
    val collection = optionalText(source, "collection", "source", faults)
    val url = optionalWebAddress(source, faults)
    return name?.let { RecipeSource(it, edition, collection, url) }
  }

  /**
   * An absent `look` is the default look, which is not a fault (CAT-064). A `look` that is null or
   * not an object reports `look` alone; inside one, every bad key is reported (CAT-063). Returns null
   * only when a fault was added.
   */
  private fun decodeLook(recipe: JsonObject, faults: Faults): Look? {
    val value = recipe["look"] ?: return Look.DEFAULT
    val look = value as? JsonObject
    if (look == null) {
      faults.add("look", "not an object")
      return null
    }
    val glassWire = string(look["glass"])
    val glass = Glass.entries.find { it.wire == glassWire }
    if (glass == null) faults.add("look.glass", "not a known glass")
    val iceValue = look["ice"]
    val iceWire = iceValue?.let(::string)
    val ice = if (iceValue == null) glass?.ownIce else Ice.entries.find { it.wire == iceWire }
    if (iceValue != null && ice == null) faults.add("look.ice", "not a known kind of ice")
    val garnish = look["garnish"]?.let { decodeGarnishes(it, faults) }.orEmpty()
    val color = hexColor(look["color"], "look.color", faults)
    return if (glass != null && color != null) Look(glass, garnish, color, ice ?: glass.ownIce) else null
  }

  /**
   * A look's list of garnishes (CAT-063, CAT-070). Every bad item is reported, and the ones with a fault
   * are left out, which only matters to the recipe that is skipped for them.
   */
  private fun decodeGarnishes(value: JsonElement, faults: Faults): List<Garnish> {
    if (value !is JsonArray || value.size > MOST_GARNISHES) {
      faults.add("look.garnish", "not a list of up to $MOST_GARNISHES")
      return emptyList()
    }
    val found = mutableListOf<Garnish>()
    value.forEachIndexed { index, element ->
      val path = "look.garnish[$index]"
      val garnish = decodeGarnish(element, path, faults) ?: return@forEachIndexed
      when {
        garnish in found -> faults.add(path, "the same as an earlier one")
        garnish.shape in RIMS && found.any { it.shape in RIMS } -> faults.add(path, "a second rim")
        else -> found += garnish
      }
    }
    return found
  }

  private fun decodeGarnish(element: JsonElement, path: String, faults: Faults): Garnish? {
    if (element !is JsonObject) {
      faults.add(path, "not an object")
      return null
    }
    val shapeWire = string(element["shape"])
    val shape = GarnishShape.entries.find { it.wire == shapeWire }
    if (shape == null) {
      faults.add("$path.shape", "not a known garnish")
      return null
    }
    val fruitWire = string(element["fruit"])
    val fruit = Fruit.entries.find { it.wire == fruitWire }
    val wrong = if (shape.takesFruit) fruit == null else "fruit" in element
    if (wrong) {
      faults.add("$path.fruit", if (shape.takesFruit) "not a known fruit" else "a ${shape.wire} has no fruit")
      return null
    }
    return Garnish(shape, fruit)
  }

  /** `#` and six hex digits as `0xRRGGBB`, or null with a fault. */
  private fun hexColor(value: JsonElement?, field: String, faults: Faults): Int? {
    val color = colorValue(value)
    if (color == null) faults.add(field, "must be # and six hex digits")
    return color
  }

  private fun colorValue(value: JsonElement?): Int? =
    string(value)?.takeIf(HEX_COLOR::matches)?.drop(1)?.toInt(radix = 16)

  private fun string(value: JsonElement?): String? = (value as? JsonPrimitive)?.takeIf { it.isString }?.content

  private fun optionalWebAddress(source: JsonObject, faults: Faults): String? {
    val value = source["url"]
    if (value == null || value == JsonNull) return null
    val text = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
    if (text != null && WEB_ADDRESS.matches(text)) return text
    faults.add("source.url", "must be an https web address or null")
    return null
  }

  // Failures inside a line name the exact path -- `ingredients[2].amount`, not a bare
  // `ingredients` -- so a diagnostic points at the line to fix. iOS emits the same paths; the
  // convention is part of the contract, not a platform detail.
  private fun decodeLine(
    element: JsonElement,
    i: Int,
    knownIngredientIds: Set<String>,
    faults: Faults,
  ): RecipeIngredientLine? {
    val prefix = "ingredients[$i]"
    if (element !is JsonObject) {
      faults.add(prefix, "not an object")
      return null
    }
    val ingredientId = canonicalId(element["ingredientId"])
    val ok = checkIngredient(ingredientId, "$prefix.ingredientId", knownIngredientIds, faults)
    val (amountQuarters, unit) = decodeMeasure(element, prefix, faults)
    val preparation = optionalText(element, "preparation", prefix, faults)
    val optional = isTrue(element["optional"])
    val brand = optionalText(element, "brand", prefix, faults)
    val alternatives = decodeAlternatives(element, prefix, ingredientId, knownIngredientIds, faults)
    // The v2 key. Present at all is a fault, so a half-converted catalog can't load quietly.
    if ("measure" in element) faults.add("$prefix.measure", "version 2 key; use amount and unit")
    if (!ok) return null
    return RecipeIngredientLine(ingredientId!!, amountQuarters, unit, preparation, optional, brand, alternatives)
  }

  /** A line's or an alternative's ingredient id in canonical form, or null if it is not a UUID. */
  private fun canonicalId(value: JsonElement?): String? =
    string(value)?.lowercase(Locale.ROOT)?.takeIf(UUID_PATTERN::matches)

  private fun checkIngredient(id: String?, field: String, known: Set<String>, faults: Faults): Boolean {
    // A recipe naming an ingredient the catalog lacks is skipped whole. Rendering it with the
    // line dropped would present a wrong recipe as a right one.
    when {
      id == null -> faults.add(field, "must be a UUID string")
      id !in known -> faults.add(field, "names no loaded ingredient")
      else -> return true
    }
    return false
  }

  /**
   * A line's alternatives (CAT-072). Absent and null mean none. Only the first
   * [RecipeIngredientLine.MAX_ALTERNATIVES] are read, and the rest are ignored, faults included
   * (CAT-075). Every bad item read is reported, and the ones with a fault are left out, which only
   * matters to the recipe that is skipped for them.
   */
  private fun decodeAlternatives(
    line: JsonObject,
    prefix: String,
    ownId: String?,
    knownIngredientIds: Set<String>,
    faults: Faults,
  ): List<LineChoice> {
    val value = line["alternatives"]?.takeUnless { it == JsonNull } ?: return emptyList()
    if (value !is JsonArray) {
      faults.add("$prefix.alternatives", "not a list")
      return emptyList()
    }
    val named = mutableSetOf<String>()
    ownId?.let(named::add)
    return value.take(RecipeIngredientLine.MAX_ALTERNATIVES).mapIndexedNotNull { i, element ->
      val path = "$prefix.alternatives[$i]"
      if (element !is JsonObject) {
        faults.add(path, "not an object")
        return@mapIndexedNotNull null
      }
      val id = canonicalId(element["ingredientId"])
      var ok = checkIngredient(id, "$path.ingredientId", knownIngredientIds, faults)
      if (id != null && !named.add(id)) {
        faults.add("$path.ingredientId", "the line already names it")
        ok = false
      }
      val brand = optionalText(element, "brand", path, faults)
      if (ok) LineChoice(id!!, brand) else null
    }
  }

  /**
   * A line's `amount`, in quarters, and `unit`. Each key is judged once, `unit` first: with an unknown
   * unit the amount is only checked as a number, and a bad amount still counts as an amount, so it is
   * never also reported as a unit without one (CAT-039).
   */
  private fun decodeMeasure(line: JsonObject, prefix: String, faults: Faults): Pair<Int?, LineUnit?> {
    val unitValue = line["unit"]?.takeUnless { it == JsonNull }
    val wire = (unitValue as? JsonPrimitive)?.takeIf { it.isString }?.content
    val unit = LineUnit.entries.find { it.wire == wire }
    val unknownUnit = unitValue != null && unit == null
    if (unknownUnit) faults.add("$prefix.unit", "not a known unit")

    val amountValue = line["amount"]?.takeUnless { it == JsonNull }
    if (amountValue == null) {
      if (unit?.requiresAmount == true) faults.add("$prefix.unit", "needs an amount")
      return null to unit
    }
    val quarters = quarters(amountValue)
    val problem =
      when {
        quarters == null -> "must be a multiple of 0.25 above 0, up to $MAX_AMOUNT"
        unknownUnit -> null
        unit == null -> if (quarters % WHOLE == 0) null else "a count must be whole"
        unit.forbidsAmount -> "${unit.wire} takes no amount"
        unit.accepts(quarters) -> null
        unit.allowsFraction -> "${unit.wire} must be a multiple of 0.5"
        else -> "${unit.wire} must be whole"
      }
    if (problem != null) faults.add("$prefix.amount", problem)
    return quarters to unit
  }

  /**
   * [value] times 4, when it is an unquoted JSON number, a multiple of 0.25 above 0 and at most
   * [MAX_AMOUNT]; else null. Exactness is judged on the parsed [Double], as iOS judges it. The
   * pattern keeps out what kotlinx would also read as a Double: `NaN`, `0x1p3`, `60d`.
   */
  private fun quarters(value: JsonElement): Int? {
    val number =
      (value as? JsonPrimitive)?.takeIf { !it.isString && JSON_NUMBER.matches(it.content) }?.doubleOrNull
        ?: return null
    if (number <= 0 || number > MAX_AMOUNT) return null
    val quarters = number * WHOLE
    return quarters.toInt().takeIf { it.toDouble() == quarters }
  }

  /**
   * Whether [value] is an unquoted JSON `true`, as a line's `optional` and an ingredient's `alwaysOwned`
   * must be. Anything else, malformed values included, means no and is not a fault (CAT-041, CAT-074).
   */
  private fun isTrue(value: JsonElement?): Boolean =
    (value as? JsonPrimitive)?.let { !it.isString && it.content == "true" } ?: false

  private fun optionalText(obj: JsonObject, key: String, prefix: String, faults: Faults): String? =
    when (val m = obj[key]) {
      null,
      JsonNull,
      -> null

      is JsonPrimitive ->
        if (m.isString && m.content.isNotBlank()) {
          m.content
        } else {
          faults.add("$prefix.$key", "must be a non-empty string or null")
          null
        }

      else -> {
        faults.add("$prefix.$key", "must be a string or null")
        null
      }
    }

  private fun nonEmptyString(obj: JsonObject, key: String, faults: Faults): String? =
    (obj[key] as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotBlank() }?.content
      ?: run {
        faults.add(key, "must be a non-empty string")
        null
      }

  private fun uuid(obj: JsonObject, key: String, faults: Faults, nullable: Boolean = false): String? {
    val value = obj[key]
    if (value == JsonNull && nullable) return null
    val s = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
    if (s == null || !UUID_PATTERN.matches(s)) {
      faults.add(key, "must be a UUID string")
      return null
    }
    // Identifiers compare case-insensitively (CAT-026):
    // iOS parses them with UUID(uuidString:), so canonicalise here or ids resolve on one platform
    // and not the other.
    return s.lowercase(Locale.ROOT)
  }

  private fun timestamp(obj: JsonObject, key: String, faults: Faults, nullable: Boolean): Instant? {
    val value = obj[key]
    if (value == JsonNull && nullable) return null
    val s = (value as? JsonPrimitive)?.takeIf { it.isString }?.content
    if (s == null) {
      faults.add(key, "must be an ISO 8601 timestamp string")
      return null
    }
    return try {
      Instant.parse(s)
    } catch (e: DateTimeParseException) {
      faults.add(key, "not an ISO 8601 UTC timestamp: ${e.message}")
      null
    }
  }

  companion object {
    const val DEFAULT_SOURCE_NAME = "catalog.json"
    const val SUPPORTED_SCHEMA_VERSION = 11
    private const val MOST_GARNISHES = 3
    private val RIMS = setOf(GarnishShape.SALT_RIM, GarnishShape.SUGAR_RIM)
    private const val MAX_AMOUNT = 10_000
    private val JSON_NUMBER = Regex("""-?(0|[1-9][0-9]*)(\.[0-9]+)?([eE][+-]?[0-9]+)?""")

    // A pattern, not a URL parser: the platforms' parsers disagree (CAT-044).
    private val WEB_ADDRESS =
      Regex(
        """https://[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+([/?#]([A-Za-z0-9._~:/?#@!$&'()*+,;=-]|%[0-9A-Fa-f]{2})*)?""",
      )
    private val HEX_COLOR = Regex("#[0-9A-Fa-f]{6}")
    private val UUID_PATTERN =
      Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
  }
}
