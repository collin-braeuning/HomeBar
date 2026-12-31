package com.homebar.drawing

import android.content.res.AssetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import com.homebar.catalog.AssetCatalogSource
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.Fruit
import com.homebar.catalog.Garnish
import com.homebar.catalog.GarnishShape
import com.homebar.catalog.Glass
import com.homebar.catalog.Ice
import com.homebar.theme.DrawingColor
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import java.io.IOException

/** Why the drawings file could not be read, in the words the log uses (DRW-009). */
internal enum class DrawingsFailure(val reason: String) {
  NOT_FOUND("not found"),
  NOT_JSON("not JSON"),
  UNKNOWN_VERSION("unknown version"),
  BAD_CONTENTS("bad contents"),
}

/** What `drawings.json` holds (DRW-001 to DRW-008): every glass, or none and the [failure]. */
internal class Drawings private constructor(
  private val glasses: Map<Glass, GlassDrawing>,
  val failure: DrawingsFailure?,
) {
  /** The glass and where each garnish goes on it. `null` when the file could not be read. */
  fun glass(glass: Glass): GlassDrawing? = glasses[glass]

  /** The glass's shapes in the order to draw them. Empty when the file could not be read. */
  fun shape(glass: Glass): List<DrawingElement> = glass(glass)?.shapes.orEmpty()

  companion object {
    private const val NAME = "drawings.json"
    private const val SUPPORTED_VERSION = 3

    @Volatile private var kept: Drawings? = null

    /** The process's one read of the app's own file. The first caller reads it, on any thread. */
    fun shared(assets: AssetManager): Drawings = kept
      ?: synchronized(this) { kept ?: read(AssetCatalogSource(assets)).also { kept = it } }

    /** One fault anywhere makes the whole file unreadable (DRW-009). */
    fun read(source: CatalogSource): Drawings {
      val text =
        try {
          source.read(NAME)
        } catch (_: IOException) {
          return failed(DrawingsFailure.NOT_FOUND)
        }
      val root =
        try {
          Json.parseToJsonElement(text)
        } catch (_: SerializationException) {
          return failed(DrawingsFailure.NOT_JSON)
        }
      if (root !is JsonObject) return failed(DrawingsFailure.BAD_CONTENTS)
      val version = (root["drawingsVersion"] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
      if (version != SUPPORTED_VERSION) return failed(DrawingsFailure.UNKNOWN_VERSION)
      return try {
        Drawings(glasses(root), failure = null)
      } catch (_: BadContents) {
        failed(DrawingsFailure.BAD_CONTENTS)
      }
    }

    private fun failed(failure: DrawingsFailure) = Drawings(emptyMap(), failure)
  }
}

/** The drawings, for a composable. Works in a preview and a test with nothing set up. */
internal val sharedDrawings: Drawings
  @Composable @ReadOnlyComposable
  get() = Drawings.shared(LocalContext.current.assets)

private class BadContents : Exception()

private fun bad(): Nothing = throw BadContents()

/** Every glass a look can name (CAT-062), with every garnish painted and ready to place on it. */
private fun glasses(file: JsonObject): Map<Glass, GlassDrawing> {
  val colors = file["colors"].members().mapValues { color(it.value) }
  val fruits =
    file["fruits"].exactly(Fruit.entries) { it.wire }.mapValues { (_, fruit) ->
      fruit.exactly(FRUIT_PARTS) { it }.mapValues { color(it.value) }
    }
  val shapes = file["shapes"].members().mapValues { shapes(it.value) }
  val rules = file["garnishes"].exactly(GarnishShape.entries) { it.wire }.mapValues { rule(it.value) }
  return file["glasses"].exactly(Glass.entries) { it.wire }.mapValues { (_, glass) ->
    val rim = glass["rim"].members()
    val places = glass["places"].members()
    val placed = GarnishShape.entries.filter { rules[it] != PlaceRule.OnRim }
    if (places.keys != placed.mapTo(HashSet()) { it.wire } + Place.Rim.wire) bad()
    val sized = glass["sized"].members().mapValues { shapes(it.value) }
    val elements =
      Garnish.entries.associateWith { garnish ->
        val wire = garnish.shape.wire
        // A shape is the same on every glass or worked out for each, never both.
        val shape = listOfNotNull(shapes[wire], sized[wire]).singleOrNull() ?: bad()
        val own = garnish.fruit?.let(fruits::getValue).orEmpty()
        shape.map { it.painted(colors + own) }
      }
    GlassDrawing(
      shapes = shapes(glass["shapes"]).map { it.painted(colors) },
      rim = Rim(rim["left"].number(), rim["right"].number(), rim["top"].number()),
      ice = ice(glass["ice"], colors),
      elements = elements,
      rules = rules,
      edges =
      placed.filter { rules[it] == PlaceRule.AtEdge }.associateWith { shape ->
        val points = places[shape.wire] as? JsonArray ?: bad()
        if (points.size != EDGE_POINTS) bad()
        points.map(::point)
      },
      spots =
      placed.mapNotNull { shape ->
        val tries = rules[shape] as? PlaceRule.Tries ?: return@mapNotNull null
        shape to places[shape.wire].exactly(tries.spots) { it.wire }.mapValues { point(it.value) }
      }.toMap(),
      rimPlace = point(places[Place.Rim.wire]),
      behind =
      (glass["behind"] as? JsonArray ?: bad()).mapTo(HashSet()) { name ->
        GarnishShape.entries.find { it.wire == name.string() } ?: bad()
      },
    )
  }
}

/** The names a fruit's colors go by in a peel's and a slice's shapes (DRW-004). */
private val FRUIT_PARTS = listOf("peel", "rind", "flesh")

private fun point(element: JsonElement?): Offset = element.numbers(2).let { Offset(it[0], it[1]) }

/** A garnish goes `at` the edge or the rim, or `tries` places along the rim (DRW-006). */
private fun rule(element: JsonElement): PlaceRule {
  val rule = element.members()
  return when (rule.keys.singleOrNull()) {
    "at" ->
      when (rule["at"].string()) {
        "edge" -> PlaceRule.AtEdge
        "rim" -> PlaceRule.OnRim
        else -> bad()
      }

    "tries" -> {
      val spots = rule["tries"].items().map { name -> Spot.entries.find { it.wire == name.string() } ?: bad() }
      if (spots.distinct().size != spots.size) bad()
      PlaceRule.Tries(spots)
    }

    else -> bad()
  }
}

/** Every kind of ice but none, which draws nothing. A kind draws something behind the glass or in it. */
private fun ice(element: JsonElement?, colors: Map<String, DrawingColor>): Map<Ice, IceDrawing> =
  element.exactly(Ice.entries - Ice.NONE) { it.wire }.mapValues { (_, kind) ->
    fun side(name: String) = (kind[name] as? JsonArray ?: bad()).map { shape(it).painted(colors) }
    IceDrawing(above = side("above"), inside = side("inside"))
      .also { if (it.above.isEmpty() && it.inside.isEmpty()) bad() }
  }

private val hexColor = Regex("#[0-9A-Fa-f]{6}")

/** One color, or one for light and one for dark. */
private fun color(element: JsonElement): DrawingColor {
  fun rgb(value: JsonElement?) = value.string()?.takeIf(hexColor::matches)?.drop(1)?.toInt(radix = 16) ?: bad()
  return if (element is JsonObject) {
    DrawingColor(light = rgb(element["light"]), dark = rgb(element["dark"]))
  } else {
    DrawingColor(rgb(element))
  }
}

/** One shape of the file (DRW-003), before its paint has a color. */
private class Shape(val path: Path, val paint: String, val strokeWidth: Float?, val roundCaps: Boolean) {
  /** Painted by its role, or in one of [colors] (DRW-004). */
  fun painted(colors: Map<String, DrawingColor>): DrawingElement {
    val paint =
      when (paint) {
        "glass" -> Paint.Glass
        "liquid" -> Paint.Liquid
        "ice" -> Paint.Ice
        "stem" -> Paint.Stem
        else -> Paint.Fixed(colors[paint] ?: bad())
      }
    return DrawingElement(path, paint, strokeWidth, roundCaps)
  }
}

private fun shapes(element: JsonElement?): List<Shape> = element.items().map(::shape)

private fun shape(element: JsonElement): Shape {
  val shape = element.members()
  val path =
    when (listOf("path", "rect", "circle").filter { it in shape }.singleOrNull()) {
      "path" -> shape["path"].string()?.let(::readSvg) ?: bad()

      "rect" -> {
        val (across, down, width, height) = shape["rect"].numbers(4)
        val box = Rect(Offset(across, down), Size(width, height))
        val about = if ("about" in shape) shape["about"].numbers(2).let { Offset(it[0], it[1]) } else box.center
        rect(box, corner = shape.number("corner") ?: 0f, turn = shape.number("turn") ?: 0f, about)
      }

      "circle" -> {
        val (across, down, radius) = shape["circle"].numbers(3)
        circle(across, down, radius)
      }

      else -> bad()
    }
  val round = if ("round" in shape) shape["round"].boolean() else false
  return Shape(path, shape["paint"].string() ?: bad(), shape.number("stroke"), round)
}

private fun JsonElement?.members(): JsonObject = this as? JsonObject ?: bad()

private operator fun JsonElement.get(key: String): JsonElement? = members()[key]

/** A list with something in it. */
private fun JsonElement?.items(): JsonArray = (this as? JsonArray)?.takeIf { it.isNotEmpty() } ?: bad()

/** An object with a value for each of [all], by its [name], and no other. */
private fun <Key> JsonElement?.exactly(all: List<Key>, name: (Key) -> String): Map<Key, JsonElement> {
  val members = members()
  if (members.keys != all.mapTo(HashSet(), name)) bad()
  return all.associateWith { members.getValue(name(it)) }
}

private fun JsonElement?.string(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun JsonElement?.number(): Float =
  (this as? JsonPrimitive)?.takeIf { !it.isString }?.floatOrNull?.takeIf { it.isFinite() } ?: bad()

private fun JsonElement?.boolean(): Boolean = (this as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull ?: bad()

private fun JsonElement?.numbers(count: Int): List<Float> =
  (this as? JsonArray)?.takeIf { it.size == count }?.map { it.number() } ?: bad()

/** `null` when the key is absent. */
private fun JsonObject.number(key: String): Float? = get(key)?.number()
