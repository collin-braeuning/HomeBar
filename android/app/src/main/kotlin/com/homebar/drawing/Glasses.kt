package com.homebar.drawing

import androidx.compose.ui.geometry.Offset
import com.homebar.catalog.Garnish
import com.homebar.catalog.GarnishShape
import com.homebar.catalog.Ice

/** What `drawings.json` holds for one glass (DRW-005), with every garnish painted and ready to place. */
internal class GlassDrawing(
  /** The glass's own shapes, in the order to draw them. */
  val shapes: List<DrawingElement>,
  val rim: Rim,
  /** Where each kind of ice goes on this glass (DRW-005). [Ice.NONE] has no entry. */
  val ice: Map<Ice, IceDrawing>,
  /** Each garnish's shapes in its own colors, around its own point. */
  val elements: Map<Garnish, List<DrawingElement>>,
  /** How each garnish shape finds its place, the same on every glass (DRW-006). */
  val rules: Map<GarnishShape, PlaceRule>,
  /** The points on this glass for each shape that goes to the edge, first to last. */
  private val edges: Map<GarnishShape, List<Offset>>,
  /** The point on this glass of each place a shape in front can try. */
  private val spots: Map<GarnishShape, Map<Spot, Offset>>,
  private val rimPlace: Offset,
  /** Whether the drink shows through it. Where it doesn't, celery stands behind the glass (DRW-011). */
  val seeThrough: Boolean,
) {
  /** Where [shape] is moved to for [place], which [places] gave it. */
  fun point(shape: GarnishShape, place: Place): Offset = when (place) {
    is Place.Edge -> edges.getValue(shape)[place.number - 1]
    Place.Rim -> rimPlace
    is Spot -> spots.getValue(shape).getValue(place)
  }
}

/** One kind of ice on one glass: what is behind the glass, and what is on its drink. */
internal class IceDrawing(val above: List<DrawingElement>, val inside: List<DrawingElement>)

/** The glass's top edge, which every garnish reaches. */
internal data class Rim(val left: Float, val right: Float, val top: Float)
