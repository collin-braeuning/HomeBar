package com.homebar.drawing

import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.homebar.catalog.Garnish
import com.homebar.theme.DrawingColor
import com.homebar.theme.DrawingColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sin

// The 13 garnishes (CAT-062), one shape each, placed by the glass. Lemon, lime and orange share a
// slice and a curl.

/** What to draw behind the glass and what in front of it. */
internal data class PlacedGarnish(val behind: List<DrawingElement>, val front: List<DrawingElement>)

internal fun Garnish.elements(on: GlassPlacement): PlacedGarnish {
  // Each part of `orange-cherry` goes where the glass's `orange-cherry` entry says.
  val shape =
    when (this) {
      Garnish.LEMON -> slice(on, DrawingColors.lemon, DrawingColors.lemonFlesh)

      Garnish.LIME -> slice(on, DrawingColors.lime, DrawingColors.limeFlesh)

      Garnish.ORANGE -> slice(on, DrawingColors.orange, DrawingColors.orangeFlesh)

      Garnish.LEMON_PEEL -> curl(on, DrawingColors.lemon)

      Garnish.ORANGE_PEEL -> curl(on, DrawingColors.orangePeel)

      Garnish.ORANGE_CHERRY ->
        slice(on, DrawingColors.orange, DrawingColors.orangeFlesh) + cherry(on.cherryBesideSlice)

      Garnish.CHERRY -> cherry(on.cherry)

      Garnish.PINEAPPLE -> pineappleWedge(on.pineapple)

      Garnish.BERRY -> berries(on.berry)

      Garnish.MINT -> mintLeaves(on.mint)

      Garnish.CELERY -> celeryStalk(on.celery, on.celeryDegrees)

      Garnish.SALT_RIM -> saltBand(on)

      Garnish.SUGAR_RIM -> sugarBand(on)
    }
  val placedAs =
    when (this) {
      Garnish.LIME, Garnish.ORANGE -> Garnish.LEMON
      Garnish.ORANGE_PEEL -> Garnish.LEMON_PEEL
      else -> this
    }
  return if (placedAs in on.behindGlass) {
    PlacedGarnish(behind = shape, front = emptyList())
  } else {
    PlacedGarnish(behind = emptyList(), front = shape)
  }
}

private fun slice(glass: GlassPlacement, rind: DrawingColor, flesh: DrawingColor): List<DrawingElement> {
  val center = glass.slice
  val reach = glass.sliceRadius * 0.8f
  val spokes =
    listOf(0, 45, 90, 135).map { degrees ->
      val across = (cos(degrees * PI / 180) * reach).toFloat()
      val down = (sin(degrees * PI / 180) * reach).toFloat()
      val line = Path().apply {
        moveTo(center.x - across, center.y - down)
        lineTo(center.x + across, center.y + down)
      }
      DrawingElement(line, Paint.Fixed(rind), strokeWidth = 2.4f)
    }
  return listOf(
    circle(center.x, center.y, glass.sliceRadius, Paint.Fixed(rind)),
    circle(center.x, center.y, reach, Paint.Fixed(flesh)),
  ) + spokes
}

private fun curl(glass: GlassPlacement, color: DrawingColor): List<DrawingElement> {
  val place =
    Matrix().apply {
      setTranslate(glass.peel.x, glass.peel.y)
      preScale(glass.peelScale, glass.peelScale)
    }
  val path = svg("M-16 20C-26 4-18-16 0-16s24 20 12 26-20-8-10-14").transformed(place)
  return listOf(DrawingElement(path, Paint.Fixed(color), strokeWidth = 7 * glass.peelScale, roundCaps = true))
}

/** A shape written around its own first point, moved to that point on the glass. */
private fun moved(data: String, to: Offset, color: DrawingColor, width: Float? = null, round: Boolean = false) =
  DrawingElement(
    svg(data).transformed(Matrix().apply { setTranslate(to.x, to.y) }),
    Paint.Fixed(color),
    strokeWidth = width,
    roundCaps = round,
  )

private fun cherry(point: Offset) = listOf(
  moved("M0 0C-2-13 4-22 15-25", point, DrawingColors.cherryStem, width = 3.5f, round = true),
  circle(point.x, point.y, 11f, Paint.Fixed(DrawingColors.cherry)),
)

private fun pineappleWedge(point: Offset) = listOf(
  moved("M0 0l-10-16 11 7 5-15 5 15 11-7-10 16z", point, DrawingColors.leaf),
  moved("M-12 28l8-28h20l8 28z", point, DrawingColors.pineapple),
  moved("M-4 6l18 22M16 6l-18 22", point, DrawingColors.pineappleStripe, width = 2.4f),
)

private fun berries(point: Offset): List<DrawingElement> {
  val stick = moved("M0 0L58-25", point, DrawingColors.berryStick, width = 3f, round = true)
  val berries =
    listOf(13f to -5.5f, 29f to -12.5f, 45f to -19.5f).map { (across, down) ->
      circle(point.x + across, point.y + down, 8.5f, Paint.Fixed(DrawingColors.berry))
    }
  return listOf(stick) + berries
}

private fun mintLeaves(point: Offset) = listOf(
  moved("M0 0c-22-4-25-24-14-35 12 6 17 20 14 35z", point, DrawingColors.mint),
  moved("M0 0c-3-18 6-31 22-34 5 16-6 32-22 34z", point, DrawingColors.mintLight),
)

/** The stalk leans from the glass's point and reaches 30 to the right of it, so its length follows from the angle. */
private fun celeryStalk(point: Offset, degrees: Float): List<DrawingElement> {
  val length = (30 / sin(degrees * PI / 180)).toFloat()
  val place =
    Matrix().apply {
      setTranslate(point.x, point.y)
      preRotate(degrees)
    }
  val stalk = Path().apply {
    moveTo(-6f, 0f)
    lineTo(-5f, -length)
    lineTo(5f, -length)
    lineTo(6f, 0f)
    close()
  }
  val veins = Path().apply {
    for (across in listOf(-1.7f, 2f)) {
      moveTo(across, -2f)
      lineTo(across, 2 - length)
    }
  }
  val leaf =
    svg("M0 0c-13 0-17-9-13-15 8 0 14 5 15 12 0-10 2-16 7-18 5 5 5 12 1 18 4-6 9-8 14-6 0 7-6 10-14 9z")
      .transformed(Matrix().apply { setTranslate(-4f, 3 - length) })
  return listOf(
    DrawingElement(stalk.transformed(place), Paint.Fixed(DrawingColors.celery)),
    DrawingElement(
      veins.transformed(place),
      Paint.Fixed(DrawingColors.celeryVein),
      strokeWidth = 1.8f,
      roundCaps = true,
    ),
    DrawingElement(leaf.transformed(place), Paint.Fixed(DrawingColors.leaf)),
  )
}

/** A band as wide as the rim, with coarse grains standing out of it. */
private fun saltBand(glass: GlassPlacement): List<DrawingElement> {
  val width = glass.rimRight - glass.rimLeft
  val top = glass.rimTop
  // `round` takes a half to the even number, as iOS does.
  val count = round(width / 9).toInt()
  val step = (width + 6) / count
  val salt = Paint.Fixed(DrawingColors.salt)
  val grains =
    (0 until count).flatMap { index ->
      val across = glass.rimLeft - 3 + (index + 0.5f) * step
      val middle = top + floatArrayOf(-2.5f, 0.5f, -3.5f, -0.5f)[index % 4]
      listOf(
        rect(
          across - 3,
          middle - 3,
          6f,
          6f,
          salt,
          turn = floatArrayOf(18f, 40f, -12f, 30f)[index % 4],
          about = Offset(across, middle),
        ),
        rect(
          across - 1.5f,
          top + floatArrayOf(0f, 3f, 1f, -1f)[index % 4],
          3f,
          3f,
          Paint.Fixed(DrawingColors.saltShade),
          turn = floatArrayOf(20f, 45f, 10f, 35f)[index % 4],
          about = Offset(across, top + 1.5f),
        ),
      )
    }
  return listOf(rect(glass.rimLeft - 4, top - 3, width + 8, 9f, salt, corner = 2f)) + grains
}

/** A band as wide as the rim, dotted with grains in two rows. */
private fun sugarBand(glass: GlassPlacement): List<DrawingElement> {
  val width = glass.rimRight - glass.rimLeft
  val top = glass.rimTop
  val count = max(5, round(width / 8).toInt())
  val step = (width - 2) / count
  val band =
    rect(glass.rimLeft - 4, top - 5, width + 8, 13f, Paint.Fixed(DrawingColors.sugar), corner = 6.5f)
  val dots =
    (0 until count).map { index ->
      circle(
        glass.rimLeft + 1 + (index + 0.5f) * step,
        if (index % 2 == 0) top - 1 else top + 3.5f,
        1.4f,
        Paint.Fixed(DrawingColors.sugarGrain),
      )
    }
  return listOf(band) + dots
}
