package com.homebar.drawing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.homebar.catalog.Fruit
import com.homebar.catalog.Garnish
import com.homebar.catalog.GarnishShape
import com.homebar.catalog.Glass
import com.homebar.catalog.Look
import com.homebar.catalog.shades
import com.homebar.theme.DarkNeutral
import com.homebar.theme.DrawingColor
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.MessageDrawingColors
import com.homebar.theme.rgb

internal const val MESSAGE_DRAWING_TAG = "message-drawing"

/** The drawing above a message (REC-086, PAN-071). */
internal enum class MessageArt {
  NO_RECIPES,
  NO_INGREDIENTS,
  ERROR,
  NO_MATCHES,
  EMPTY_BAR,
  NO_FAVORITES,
  CHOOSE,
}

/**
 * One drawing on its scalloped shape, or three drinks for [MessageArt.CHOOSE]. Decoration: assistive
 * technology skips it. It stays at every text size, unlike the ones on cards.
 */
@Composable
internal fun MessageDrawing(art: MessageArt, modifier: Modifier = Modifier) {
  val decoration = modifier.testTag(MESSAGE_DRAWING_TAG).clearAndSetSemantics {}
  when (art) {
    MessageArt.CHOOSE -> ThreeDrinks(decoration)

    else -> {
      val drawings = sharedDrawings
      val scene = remember(art, drawings) { scene(art, drawings) }
      Picture(scene, warningMark = art == MessageArt.ERROR, decoration)
    }
  }
}

/** A shape filled, or stroked where [stroke] is its width. */
private class Part(val path: Path, val color: DrawingColor, val stroke: Float? = null)

/** [parts] on a [viewWidth] grid, drawn [width] wide at [at] within the [side]-wide scalloped shape. */
private class Scene(
  val side: Dp,
  val fill: DrawingColor,
  val viewWidth: Float,
  val width: Float,
  val at: Offset,
  val parts: List<Part>,
)

private const val SCALLOP_BOX = 100f
private const val ERROR_SIDE = 152f

private fun part(data: String, color: DrawingColor, stroke: Float? = null) = Part(svg(data), color, stroke)

/**
 * A glass's shapes in this picture's [colors], then [rest]. A role with no color is left out, which is
 * how a glass is empty. With no drawings there is nothing for [rest] to go with, so it is left out too
 * (DRW-009).
 */
private fun Drawings.parts(glass: Glass, colors: Map<Paint, DrawingColor>, vararg rest: Part): List<Part> {
  if (failure != null) return emptyList()
  val glassParts = shape(glass).mapNotNull { shape ->
    val color = (shape.paint as? Paint.Fixed)?.color ?: colors[shape.paint]
    color?.let { Part(shape.path, it, shape.strokeWidth) }
  }
  return glassParts + rest
}

private fun scene(art: MessageArt, drawings: Drawings): Scene = with(MessageDrawingColors) {
  when (art) {
    MessageArt.NO_RECIPES ->
      Scene(
        152.dp,
        emptyRecipes,
        viewWidth = 120f,
        width = 83.2f,
        at = Offset(34.4f, 24f),
        drawings.parts(Glass.MARTINI, mapOf(Paint.Glass to emptyRecipesGlass, Paint.Stem to emptyRecipesStem)),
      )

    MessageArt.ERROR ->
      Scene(
        ERROR_SIDE.dp,
        error,
        viewWidth = 120f,
        width = 83.2f,
        at = Offset(34.4f, 20f),
        drawings.parts(
          Glass.ROCKS,
          mapOf(Paint.Glass to errorGlass),
          part("M64 34L52 60l20 12-18 24 14 10-8 34", crack, stroke = 5f),
        ),
      )

    MessageArt.NO_INGREDIENTS ->
      Scene(
        152.dp,
        bottleShape,
        viewWidth = 120f,
        width = 83.2f,
        at = Offset(34.4f, 24f),
        listOf(
          part("M50 4h20a4 4 0 0 1 4 4v6a4 4 0 0 1-4 4H50a4 4 0 0 1-4-4V8a4 4 0 0 1 4-4z", bottleCap),
          part("M48 20h24v26l16 20v70a8 8 0 0 1-8 8H40a8 8 0 0 1-8-8V66l16-20z", bottle),
          part("M32 82h56v36H32z", bottleLabel),
        ),
      )

    MessageArt.NO_MATCHES ->
      Scene(
        140.dp,
        search,
        viewWidth = 24f,
        width = 84f,
        at = Offset(30f, 30f),
        listOf(
          part("M3.4 10a6.6 6.6 0 1 0 13.2 0a6.6 6.6 0 1 0 -13.2 0z", lens),
          part("M3.4 10a6.6 6.6 0 1 0 13.2 0a6.6 6.6 0 1 0 -13.2 0z", lensRim, stroke = 2.6f),
          part("M15 15l5.6 5.6", lensRim, stroke = 3.2f),
        ),
      )

    MessageArt.EMPTY_BAR ->
      Scene(
        140.dp,
        emptyBar,
        viewWidth = 120f,
        width = 83.2f,
        at = Offset(28.4f, 18f),
        drawings.parts(
          Glass.ROCKS,
          mapOf(Paint.Glass to emptyBarGlass),
          part("M18.6 118h82.8l-1 12a3 3 0 0 1-3 2.7H22.6a3 3 0 0 1-3-2.7z", lastDrop),
        ),
      )

    MessageArt.NO_FAVORITES ->
      Scene(
        132.dp,
        favorites,
        viewWidth = 20f,
        width = 72f,
        at = Offset(30f, 36f),
        listOf(
          part(
            "M10 17.2C10 17.2 1.2 11.9 1.2 6.1 1.2 3.2 3.3 1 6 1c1.8 0 3.2 1 4 2.4C10.8 2 12.2 1 14 1" +
              "c2.7 0 4.8 2.2 4.8 5.1 0 5.8-8.8 11.1-8.8 11.1z",
            heart,
          ),
        ),
      )

    // Drawn by ThreeDrinks.
    MessageArt.CHOOSE -> error("CHOOSE is three drinks, not one picture")
  }
}

// The warning mark sits over the cracked glass's top corner, on a 24 by 24 grid (SHL-057).
private const val MARK_AT_X = 106f
private const val MARK_AT_Y = 4f
private const val MARK_WIDTH = 44f
private const val MARK_GRID = 24f
private const val MARK_TRIANGLE = "M12 2.2L23 21.5H1z"
private const val MARK_EXCLAMATION = "M12 9v6M12 17.6v1.6"
private const val MARK_EDGE = 2f
private const val MARK_STROKE = 2.2f

private fun DrawScope.shape(path: Path, color: Color, stroke: Float? = null) {
  if (stroke == null) {
    drawPath(path, color)
  } else {
    drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
  }
}

@Composable
private fun Picture(scene: Scene, warningMark: Boolean, modifier: Modifier = Modifier) {
  val dark = LocalNeutralColors.current == DarkNeutral
  val mark = MaterialTheme.colorScheme.error
  val onMark = MaterialTheme.colorScheme.onError
  val scallop = remember { svg(HEADER_SCALLOP) }
  val triangle = remember { svg(MARK_TRIANGLE) }
  val exclamation = remember { svg(MARK_EXCLAMATION) }
  fun of(color: DrawingColor) = rgb(if (dark) color.dark else color.light)
  Canvas(modifier.size(scene.side)) {
    // One unit of the drawing's box.
    val unit = size.width / scene.side.value
    scale(size.width / SCALLOP_BOX, pivot = Offset.Zero) { drawPath(scallop, of(scene.fill)) }
    translate(scene.at.x * unit, scene.at.y * unit) {
      scale(scene.width * unit / scene.viewWidth, pivot = Offset.Zero) {
        scene.parts.forEach { shape(it.path, of(it.color), it.stroke) }
      }
    }
    if (warningMark) {
      translate(MARK_AT_X * unit, MARK_AT_Y * unit) {
        scale(MARK_WIDTH * unit / MARK_GRID, pivot = Offset.Zero) {
          drawPath(triangle, mark)
          shape(triangle, mark, MARK_EDGE)
          shape(exclamation, onMark, MARK_STROKE)
        }
      }
    }
  }
}

/** A drink of [ThreeDrinks]: its shape [side] wide at [at], and its drawing [width] wide at [drawingAt]. */
private class Drink(val look: Look, val side: Dp, val at: Offset, val width: Dp, val drawingAt: Offset)

private val CLUSTER_WIDTH = 300.dp
private val CLUSTER_HEIGHT = 150.dp

/** Left to right, each over the one before. */
private val drinks: List<Drink> by lazy {
  with(MessageDrawingColors) {
    listOf(
      Drink(
        Look(Glass.COCKTAIL, listOf(Garnish(GarnishShape.PEEL, Fruit.ORANGE)), PINK_DRINK),
        116.dp,
        Offset(0f, 34f),
        66.8.dp,
        Offset(24.6f, 50.2f),
      ),
      Drink(
        Look(Glass.MARTINI, listOf(Garnish(GarnishShape.PEEL, Fruit.LEMON)), PALE_DRINK),
        136.dp,
        Offset(82f, 0f),
        78.3.dp,
        Offset(110.8f, 19f),
      ),
      Drink(
        Look(
          Glass.ROCKS,
          listOf(Garnish(GarnishShape.SLICE, Fruit.ORANGE), Garnish(GarnishShape.CHERRY)),
          AMBER_DRINK,
        ),
        116.dp,
        Offset(184f, 34f),
        66.8.dp,
        Offset(208.6f, 50.2f),
      ),
    )
  }
}

@Composable
private fun ThreeDrinks(modifier: Modifier = Modifier) {
  val dark = LocalNeutralColors.current == DarkNeutral
  val scallop = remember { svg(HEADER_SCALLOP) }
  // A pane narrower than the three shrinks them together.
  BoxWithConstraints(modifier) {
    val fit = (min(maxWidth, CLUSTER_WIDTH) / CLUSTER_WIDTH)
    Box(Modifier.size(CLUSTER_WIDTH * fit, CLUSTER_HEIGHT * fit)) {
      Box(
        Modifier
          .requiredSize(CLUSTER_WIDTH, CLUSTER_HEIGHT)
          .offset(CLUSTER_WIDTH * ((fit - 1) / 2), CLUSTER_HEIGHT * ((fit - 1) / 2))
          .scale(fit),
      ) {
        drinks.forEach { drink ->
          val header = if (dark) drink.look.shades.dark.header else drink.look.shades.light.header
          Canvas(Modifier.offset(drink.at.x.dp, drink.at.y.dp).size(drink.side)) {
            scale(size.width / SCALLOP_BOX, pivot = Offset.Zero) { drawPath(scallop, rgb(header)) }
          }
          DrinkDrawing(drink.look, Modifier.offset(drink.drawingAt.x.dp, drink.drawingAt.y.dp).width(drink.width))
        }
      }
    }
  }
}

@Composable
private fun MessageDrawings() {
  Surface {
    Column { MessageArt.entries.forEach { MessageDrawing(it) } }
  }
}

@Preview
@Composable
private fun MessageDrawingsLightPreview() {
  HomeBarTheme(darkTheme = false) { MessageDrawings() }
}

@Preview
@Composable
private fun MessageDrawingsDarkPreview() {
  HomeBarTheme(darkTheme = true) { MessageDrawings() }
}
