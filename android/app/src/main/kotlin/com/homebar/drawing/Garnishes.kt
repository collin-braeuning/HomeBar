package com.homebar.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.homebar.catalog.Garnish

/** What to draw behind the glass and what in front of it. */
internal data class PlacedGarnish(val behind: List<DrawingElement>, val front: List<DrawingElement>)

/** A garnish's pieces, each moved to its place on this glass (DRW-006), and their side of it (DRW-007). */
internal fun GlassDrawing.placed(garnish: Garnish): PlacedGarnish {
  val elements =
    garnishes.getValue(garnish).flatMap { piece -> piece.elements.map { it.movedTo(piece.place) } }
  return if (garnish in behind) {
    PlacedGarnish(behind = elements, front = emptyList())
  } else {
    PlacedGarnish(behind = emptyList(), front = elements)
  }
}

private fun DrawingElement.movedTo(place: Offset) =
  DrawingElement(Path().also { it.addPath(path, place) }, paint, strokeWidth, roundCaps)
