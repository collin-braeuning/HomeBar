package com.homebar.drawing

import android.content.res.AssetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import com.homebar.catalog.AssetCatalogSource
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.Glass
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

/** What `drawings.json` holds (DRW-001 to DRW-005): every glass, or none and the [failure]. */
internal class Drawings private constructor(
  private val glasses: Map<Glass, List<DrawingElement>>,
  val failure: DrawingsFailure?,
) {
  /** The glass's shapes in the order to draw them. Empty when the file could not be read. */
  fun shape(glass: Glass): List<DrawingElement> = glasses[glass].orEmpty()

  companion object {
    private const val NAME = "drawings.json"
    private const val SUPPORTED_VERSION = 1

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
        Drawings(glasses(root["glasses"]), failure = null)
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

/** Exactly the glasses a look can name (CAT-062). */
private fun glasses(element: JsonElement?): Map<Glass, List<DrawingElement>> {
  val entries = element as? JsonObject ?: bad()
  if (entries.keys != Glass.entries.mapTo(HashSet()) { it.wire }) bad()
  return Glass.entries.associateWith { glass ->
    val shapes = (entries[glass.wire] as? JsonObject)?.get("shapes") as? JsonArray ?: bad()
    if (shapes.isEmpty()) bad()
    shapes.map(::shape)
  }
}

private fun shape(element: JsonElement): DrawingElement {
  val shape = element as? JsonObject ?: bad()
  val paint =
    when (shape["paint"].string()) {
      "glass" -> Paint.Glass
      "liquid" -> Paint.Liquid
      "ice" -> Paint.Ice
      "stem" -> Paint.Stem
      else -> bad()
    }
  val drawn =
    when (listOf("path", "rect", "circle").filter { it in shape }.singleOrNull()) {
      "path" -> DrawingElement(shape["path"].string()?.let(::readSvg) ?: bad(), paint)

      "rect" -> {
        val (across, down, width, height) = shape["rect"].numbers(4)
        val about = if ("about" in shape) shape["about"].numbers(2) else listOf(across + width / 2, down + height / 2)
        rect(
          across,
          down,
          width,
          height,
          paint,
          corner = shape.number("corner") ?: 0f,
          turn = shape.number("turn") ?: 0f,
          about = Offset(about[0], about[1]),
        )
      }

      "circle" -> {
        val (across, down, radius) = shape["circle"].numbers(3)
        circle(across, down, radius, paint)
      }

      else -> bad()
    }
  val round = if ("round" in shape) shape["round"].boolean() else false
  return DrawingElement(drawn.path, paint, shape.number("stroke"), round)
}

private fun JsonElement?.string(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

private fun JsonElement?.number(): Float =
  (this as? JsonPrimitive)?.takeIf { !it.isString }?.floatOrNull?.takeIf { it.isFinite() } ?: bad()

private fun JsonElement?.boolean(): Boolean =
  (this as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull ?: bad()

private fun JsonElement?.numbers(count: Int): List<Float> =
  (this as? JsonArray)?.takeIf { it.size == count }?.map { it.number() } ?: bad()

/** `null` when the key is absent. */
private fun JsonObject.number(key: String): Float? = get(key)?.number()
