package com.homebar.scenario

import com.homebar.units.DisplayUnit
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/**
 * The shared screenshot-scenario contract
 * (`specs/contracts/screenshots/scenarios.json`, SCI-006 to SCI-014), decoded by hand over the
 * kotlinx.serialization JSON tree, the same technique [com.homebar.catalog.CatalogRepository]
 * uses: no `@Serializable` compiler plugin is in this build, and the contract is small enough
 * that the tree API is all reading it needs. An unrecognised key anywhere fails the read rather
 * than silently taking a default (SCI-008 — this reader's own
 * `ignoreUnknownKeys = false`), and any `schemaVersion` but 5 is refused, as catalog readers
 * refuse an unknown catalog schema version (SCI-007, SCI-014).
 */
class ScenarioContractException(message: String) : Exception(message)

enum class ScenarioScreen(val wire: String) {
  RECIPE_LIST("recipe-list"),
  RECIPE_DETAIL("recipe-detail"),
  INGREDIENT_LIST("ingredient-list"),
  ;

  companion object {
    fun fromWire(value: String): ScenarioScreen = entries.firstOrNull { it.wire == value }
      ?: throw ScenarioContractException("Unknown screen: $value")
  }
}

enum class ScenarioDestination(val wire: String) {
  RECIPES("recipes"),
  INGREDIENTS("ingredients"),
  ;

  companion object {
    fun fromWire(value: String): ScenarioDestination = entries.firstOrNull { it.wire == value }
      ?: throw ScenarioContractException("Unknown destination: $value")
  }
}

enum class SizeKey(val wire: String) {
  COMPACT("compact"),
  EXPANDED("expanded"),
  ;

  companion object {
    fun fromWire(value: String): SizeKey = entries.firstOrNull { it.wire == value }
      ?: throw ScenarioContractException("Unknown size: $value")
  }
}

/** The system appearance a scenario is shown in (SCI-010, SCI-027). */
enum class Appearance(val wire: String) {
  LIGHT("light"),
  DARK("dark"),
  ;

  companion object {
    fun fromWire(value: String): Appearance = entries.firstOrNull { it.wire == value }
      ?: throw ScenarioContractException("Unknown appearance: $value")
  }
}

/** Where a scenario's catalog comes from (SCI-011). */
sealed interface CatalogRef {
  data object Bundled : CatalogRef

  /** Never finishes loading (SCI-011, SCI-019): the state layer stays in its loading state. */
  data object Pending : CatalogRef

  data class Fixture(val fileName: String) : CatalogRef
}

data class ScenarioFilters(
  val query: String = "",
  val categories: List<String> = emptyList(),
  val ownedOnly: Boolean = false,
)

/** Whether a scenario's filters are part of the initial state or sent after the screen loads. */
enum class FiltersApplied(val wire: String) {
  INITIALLY("initially"),
  AFTER_LOAD("afterLoad"),
  ;

  companion object {
    fun fromWire(value: String): FiltersApplied = entries.firstOrNull { it.wire == value }
      ?: throw ScenarioContractException("Unknown filtersApplied: $value")
  }
}

data class Scenario(
  val id: String,
  val screen: ScenarioScreen,
  val variant: String? = null,
  val destination: ScenarioDestination,
  val catalog: CatalogRef = CatalogRef.Bundled,
  val pantry: String? = null,
  val filters: ScenarioFilters? = null,
  val filtersApplied: FiltersApplied = FiltersApplied.INITIALLY,
  val openRecipe: String? = null,
  val favorites: List<String> = emptyList(),
  val unit: DisplayUnit? = null,
  val favoritesOnly: Boolean = false,
  /** How many drinks the opened recipe shows, 1 to 4 (SCI-010). */
  val quantity: Int = 1,
  val appearance: Appearance = Appearance.LIGHT,
  val sizes: List<SizeKey> = listOf(SizeKey.COMPACT, SizeKey.EXPANDED),
)

/** Android only needs its own half of a size class; the iOS half is read and refused if unknown, never modelled. */
data class AndroidWindowSize(val width: Int, val height: Int, val density: String)

data class WindowSizes(val compact: AndroidWindowSize, val expanded: AndroidWindowSize)

data class ScenarioContract(
  val schemaVersion: Int,
  val sizes: WindowSizes,
  val pantries: Map<String, List<String>>,
  val scenarios: List<Scenario>,
) {
  companion object {
    const val SUPPORTED_SCHEMA_VERSION = 5

    private val TOP_LEVEL_KEYS = setOf("schemaVersion", "note", "sizes", "pantries", "scenarios")
    private val SIZE_CLASS_KEYS = setOf("ios", "android")
    private val ANDROID_SIZE_KEYS = setOf("width", "height", "density", "device")
    private val SCENARIO_KEYS =
      setOf(
        "id",
        "screen",
        "variant",
        "destination",
        "catalog",
        "pantry",
        "filters",
        "filtersApplied",
        "openRecipe",
        "favorites",
        "unit",
        "favoritesOnly",
        "quantity",
        "appearance",
        "sizes",
      )
    private val PREFERENCE_KEYS = listOf("favorites", "unit", "favoritesOnly")
    private val FILTER_KEYS = setOf("query", "categories", "ownedOnly")

    fun parse(text: String): ScenarioContract {
      val root =
        try {
          Json.parseToJsonElement(text)
        } catch (e: SerializationException) {
          throw ScenarioContractException("Not valid JSON: ${e.message}")
        }
      if (root !is JsonObject) throw ScenarioContractException("Top-level value is not an object")
      refuseUnknownKeys(root, TOP_LEVEL_KEYS, "top level")

      val version =
        (root["schemaVersion"] as? JsonPrimitive)?.intOrNull
          ?: throw ScenarioContractException("schemaVersion missing or not an integer")
      if (version != SUPPORTED_SCHEMA_VERSION) {
        throw ScenarioContractException("Unknown scenario schemaVersion $version")
      }

      val sizesObject = root.obj("sizes")
      val sizes =
        WindowSizes(
          compact = parseWindowSize(sizesObject.obj("compact")),
          expanded = parseWindowSize(sizesObject.obj("expanded")),
        )

      val pantries =
        (root["pantries"] as? JsonObject)?.entries?.associate { (key, value) ->
          key to (value as JsonArray).map { (it as JsonPrimitive).content }
        } ?: emptyMap()

      val scenarios = root.array("scenarios").map { parseScenario(it as JsonObject) }

      return ScenarioContract(version, sizes, pantries, scenarios)
    }

    private fun parseWindowSize(sizeClass: JsonObject): AndroidWindowSize {
      refuseUnknownKeys(sizeClass, SIZE_CLASS_KEYS, "a window size")
      val android = sizeClass.obj("android")
      refuseUnknownKeys(android, ANDROID_SIZE_KEYS, "an android window size")
      return AndroidWindowSize(
        width = android.int("width"),
        height = android.int("height"),
        density = android.string("density"),
      )
    }

    private fun parseScenario(obj: JsonObject): Scenario {
      refuseUnknownKeys(obj, SCENARIO_KEYS, "scenario ${obj["id"]}")
      val filtersObject = obj["filters"] as? JsonObject
      filtersObject?.let { refuseUnknownKeys(it, FILTER_KEYS, "filters of ${obj["id"]}") }
      val destination = ScenarioDestination.fromWire(obj.string("destination"))
      if (destination != ScenarioDestination.RECIPES) {
        PREFERENCE_KEYS.firstOrNull { it in obj }?.let {
          throw ScenarioContractException("'$it' in scenario ${obj["id"]} is only valid with recipes")
        }
      }
      return Scenario(
        id = obj.string("id"),
        screen = ScenarioScreen.fromWire(obj.string("screen")),
        variant = obj.stringOrNull("variant"),
        destination = destination,
        catalog = parseCatalogRef(obj["catalog"]),
        pantry = obj.stringOrNull("pantry"),
        filters =
        filtersObject?.let {
          ScenarioFilters(
            query = it.stringOrNull("query") ?: "",
            categories =
            (it["categories"] as? JsonArray)?.map { c -> (c as JsonPrimitive).content }
              ?: emptyList(),
            ownedOnly = (it["ownedOnly"] as? JsonPrimitive)?.booleanOrNull ?: false,
          )
        },
        filtersApplied =
        if ("filtersApplied" in obj) {
          FiltersApplied.fromWire(obj.string("filtersApplied"))
        } else {
          FiltersApplied.INITIALLY
        },
        openRecipe = obj.stringOrNull("openRecipe"),
        favorites = parseFavorites(obj),
        unit = parseUnit(obj),
        favoritesOnly = parseFavoritesOnly(obj),
        quantity = parseQuantity(obj),
        appearance =
        if ("appearance" in obj) Appearance.fromWire(obj.string("appearance")) else Appearance.LIGHT,
        sizes =
        (obj["sizes"] as? JsonArray)?.map { SizeKey.fromWire((it as JsonPrimitive).content) }
          ?: listOf(SizeKey.COMPACT, SizeKey.EXPANDED),
      )
    }

    // The keys added in versions 3 to 5 are strict: present with the wrong type, null included, is a failure.
    private fun parseFavorites(obj: JsonObject): List<String> {
      val element = obj["favorites"] ?: return emptyList()
      val where = "favorites of ${obj["id"]}"
      val ids =
        (element as? JsonArray)?.map {
          (it as? JsonPrimitive)?.takeIf { id -> id.isString }?.content
            ?: throw ScenarioContractException("$where holds something that is not a string")
        } ?: throw ScenarioContractException("$where is not an array")
      // Ids compare without case, as the preferences store does.
      if (ids.distinctBy { it.lowercase() }.size != ids.size) {
        throw ScenarioContractException("$where has a duplicate")
      }
      return ids
    }

    private fun parseUnit(obj: JsonObject): DisplayUnit? {
      if ("unit" !in obj) return null
      val wire = obj.string("unit")
      return DisplayUnit.entries.firstOrNull { it.wire == wire }
        ?: throw ScenarioContractException("Unknown unit '$wire' in ${obj["id"]}")
    }

    private fun parseFavoritesOnly(obj: JsonObject): Boolean {
      val element = obj["favoritesOnly"] ?: return false
      return (element as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull
        ?: throw ScenarioContractException("favoritesOnly of ${obj["id"]} is not a boolean")
    }

    private fun parseQuantity(obj: JsonObject): Int {
      val element = obj["quantity"] ?: return 1
      if (obj.stringOrNull("openRecipe") == null) {
        throw ScenarioContractException("'quantity' in scenario ${obj["id"]} is only valid with openRecipe")
      }
      return (element as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull?.takeIf { it in 1..4 }
        ?: throw ScenarioContractException("quantity of ${obj["id"]} is not a whole number from 1 to 4")
    }

    private fun parseCatalogRef(element: JsonElement?): CatalogRef = when (element) {
      null -> CatalogRef.Bundled

      is JsonPrimitive ->
        when (element.content) {
          "bundled" -> CatalogRef.Bundled
          "pending" -> CatalogRef.Pending
          else -> throw ScenarioContractException("Unknown catalog source: ${element.content}")
        }

      is JsonObject -> CatalogRef.Fixture(element.string("fixture"))

      else -> throw ScenarioContractException("catalog must be a string or an object")
    }

    private fun refuseUnknownKeys(obj: JsonObject, known: Set<String>, where: String) {
      obj.keys.firstOrNull { it !in known }?.let {
        throw ScenarioContractException("Unknown key '$it' in $where")
      }
    }
  }
}

private fun JsonObject.obj(key: String): JsonObject =
  this[key] as? JsonObject ?: throw ScenarioContractException("$key missing or not an object")

private fun JsonObject.array(key: String): JsonArray =
  this[key] as? JsonArray ?: throw ScenarioContractException("$key missing or not an array")

private fun JsonObject.string(key: String): String = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
  ?: throw ScenarioContractException("$key missing or not a string")

private fun JsonObject.stringOrNull(key: String): String? =
  (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun JsonObject.int(key: String): Int = (this[key] as? JsonPrimitive)?.intOrNull
  ?: throw ScenarioContractException("$key missing or not an int")
