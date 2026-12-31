package com.homebar.drawing

import androidx.compose.ui.geometry.Offset
import com.homebar.catalog.Garnish
import com.homebar.catalog.Ice

/** What `drawings.json` holds for one glass (DRW-005), with every garnish ready to place on it. */
internal class GlassDrawing(
  /** The glass's own shapes, in the order to draw them. */
  val shapes: List<DrawingElement>,
  val rim: Rim,
  /** Where each kind of ice goes on this glass (DRW-005). [Ice.NONE] has no entry. */
  val ice: Map<Ice, IceDrawing>,
  /** Each garnish's pieces, in the order to draw them (DRW-006). */
  val garnishes: Map<Garnish, List<GarnishPiece>>,
  /** The garnishes drawn before the glass, so their lower part is hidden (DRW-007). */
  val behind: Set<Garnish>,
)

/** One kind of ice on one glass: what is behind the glass, and what is on its drink. */
internal class IceDrawing(val above: List<DrawingElement>, val inside: List<DrawingElement>)

/** The glass's top edge, which every garnish reaches. */
internal data class Rim(val left: Float, val right: Float, val top: Float)

/** One shape of a garnish in its colors, drawn around its own point, and the point it goes to. */
internal class GarnishPiece(val elements: List<DrawingElement>, val place: Offset)
