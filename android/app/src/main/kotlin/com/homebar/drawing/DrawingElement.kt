package com.homebar.drawing

import android.graphics.Matrix
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.homebar.theme.DrawingColor

/** What an element is painted with. */
internal sealed interface Paint {
  /** The look's own color, and the two shades the drawing takes from it (CAT-066). */
  data object Liquid : Paint

  data object Ice : Paint

  data object Stem : Paint

  data object Glass : Paint

  data class Fixed(val color: DrawingColor) : Paint
}

/** One filled or stroked shape of a drink's drawing, on the 120 by 150 grid. */
internal class DrawingElement(
  val path: Path,
  val paint: Paint,
  /** `null` fills the path. */
  val strokeWidth: Float? = null,
  val roundCaps: Boolean = false,
)

/** A shape written as SVG path data, so that it is the design's own string. */
internal fun svg(data: String): Path = PathParser().parsePathString(data).toPath()

// The numbers each path command takes, as iOS's reader and `make verify-drawings` have them.
private val pathCommands = mapOf('M' to 2, 'L' to 2, 'H' to 1, 'V' to 1, 'C' to 6, 'S' to 4, 'A' to 7, 'Z' to 0)
private val pathToken = Regex("[A-Za-z]|-?(?:[0-9]*\\.[0-9]+|[0-9]+)")

/** Path data from `drawings.json`, or `null` if it is not a path both apps can read (DRW-003). */
internal fun readSvg(data: String): Path? {
  if (pathToken.replace(data, "").any { it != ' ' && it != ',' }) return null
  val tokens = pathToken.findAll(data).map { it.value }.toList()
  if (tokens.firstOrNull()?.uppercase() != "M") return null
  var at = 0
  while (at < tokens.size) {
    val takes = pathCommands[tokens[at].single().uppercaseChar()] ?: return null
    val numbers = tokens.drop(at + 1).takeWhile { !it[0].isLetter() }
    val whole = if (takes == 0) numbers.isEmpty() else numbers.isNotEmpty() && numbers.size % takes == 0
    // An arc is part of a circle: its two radii are the same.
    val circular = takes != 7 || numbers.chunked(takes).all { it[0].toFloat() == it[1].toFloat() }
    if (!whole || !circular) return null
    at += numbers.size + 1
  }
  return svg(data)
}

internal fun Path.transformed(matrix: Matrix): Path = also { asAndroidPath().transform(matrix) }

internal fun fill(data: String, paint: Paint) = DrawingElement(svg(data), paint)

internal fun stroke(data: String, paint: Paint, width: Float, round: Boolean = false) =
  DrawingElement(svg(data), paint, width, round)

internal fun circle(across: Float, down: Float, radius: Float, paint: Paint) =
  DrawingElement(Path().apply { addOval(Rect(Offset(across, down), radius)) }, paint)

/** A rectangle, its corners rounded by [corner], turned [turn] degrees clockwise about [about]. */
internal fun rect(
  across: Float,
  down: Float,
  width: Float,
  height: Float,
  paint: Paint,
  corner: Float = 0f,
  turn: Float = 0f,
  about: Offset = Offset.Zero,
): DrawingElement {
  val box = Rect(Offset(across, down), Size(width, height))
  val path = Path().apply {
    if (corner > 0f) addRoundRect(RoundRect(box, CornerRadius(corner))) else addRect(box)
  }
  if (turn != 0f) path.transformed(Matrix().apply { setRotate(turn, about.x, about.y) })
  return DrawingElement(path, paint)
}
