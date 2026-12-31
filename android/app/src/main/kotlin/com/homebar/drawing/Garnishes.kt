package com.homebar.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.homebar.catalog.Garnish
import com.homebar.catalog.GarnishShape

/** A place along the rim a garnish in front can try (DRW-006). */
internal enum class Spot(override val wire: String) : Place {
  RIGHT("right"),
  LEFT("left"),
  MIDDLE("middle"),
}

/** Where one garnish of a list goes. [wire] is what `garnish-cases.json` calls it (DRW-012). */
internal sealed interface Place {
  val wire: String

  /** The glass's edge point [number], from 1. */
  data class Edge(val number: Int) : Place {
    override val wire: String get() = "edge $number"
  }

  /** The middle of the rim, which a salt or sugar rim covers. */
  data object Rim : Place {
    override val wire: String = "rim"
  }
}

/** How a garnish shape finds its place, as the file says. */
internal sealed interface PlaceRule {
  data object AtEdge : PlaceRule

  data object OnRim : PlaceRule

  data class Tries(val spots: List<Spot>) : PlaceRule
}

/** How many points a glass's edge has: as many as a look has garnishes. */
internal const val EDGE_POINTS = 3

/**
 * Each garnish's place, in list order (DRW-006). The ones at the edge take its points in turn, and take
 * the right place with them. Each of the others takes the first free place it tries, and one with none
 * free is left out, which no list a look can have comes to.
 */
internal fun places(garnishes: List<Garnish>, rules: Map<GarnishShape, PlaceRule>): List<Pair<Garnish, Place>> {
  val taken = HashSet<Spot>()
  if (garnishes.any { rules[it.shape] == PlaceRule.AtEdge }) taken += Spot.RIGHT
  var edge = 0
  return garnishes.mapNotNull { garnish ->
    val place =
      when (val rule = rules[garnish.shape]) {
        PlaceRule.AtEdge -> (++edge).takeIf { it <= EDGE_POINTS }?.let(Place::Edge)
        PlaceRule.OnRim -> Place.Rim
        is PlaceRule.Tries -> rule.spots.firstOrNull(taken::add)
        null -> null
      }
    place?.let { garnish to it }
  }
}

/** What to draw behind the glass and what in front of it. */
internal data class PlacedGarnish(val behind: List<DrawingElement>, val front: List<DrawingElement>)

/** The garnishes, each moved to its place on this glass, and their side of it (DRW-007). */
internal fun GlassDrawing.placed(garnishes: List<Garnish>): PlacedGarnish {
  val behindGlass = mutableListOf<DrawingElement>()
  val front = mutableListOf<DrawingElement>()
  places(garnishes, rules).forEach { (garnish, place) ->
    val at = point(garnish.shape, place)
    val side = if (garnish.shape in behind) behindGlass else front
    elements.getValue(garnish).forEach { side += it.movedTo(at) }
  }
  return PlacedGarnish(behindGlass, front)
}

private fun DrawingElement.movedTo(place: Offset) =
  DrawingElement(Path().also { it.addPath(path, place) }, paint, strokeWidth, roundCaps)
