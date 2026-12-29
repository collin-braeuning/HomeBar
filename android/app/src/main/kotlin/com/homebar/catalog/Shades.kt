package com.homebar.catalog

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** The shades with a value for light and one for dark. Colors are `0xRRGGBB`. */
data class ShadeAppearance(
  val card: Int,
  val header: Int,
  val text: Int,
  val quietText: Int,
  val strong: Int,
  val ownedRow: Int,
)

/**
 * The shades a drink is drawn in, worked out from its one color (CAT-066 to CAT-068). iOS works them
 * out the same way, and both match `shade-cases.json`.
 *
 * Each shade has a set lightness, so its contrast is about the same for every drink. That is why the
 * color goes through [Lab]: neither hex nor HSL has a lightness that follows what people see. The
 * reasons in full are beside CAT-066.
 *
 * [ice] and [stem] are the same in both appearances.
 */
data class Shades(val light: ShadeAppearance, val dark: ShadeAppearance, val ice: Int, val stem: Int) {
  companion object {
    private val kept = ConcurrentHashMap<Int, Shades>()

    /** Worked out the first time a color is asked for, and kept. */
    fun of(color: Int): Shades = kept.getOrPut(color) { working(color) }

    private fun working(color: Int): Shades {
      val own = Lab.of(color)

      // The lightness and chroma limits are HomeBar's design choices (CAT-066).
      fun shade(lightness: Double, chromaLimit: Double) = own.color(lightness, chromaLimit)
      return Shades(
        light =
        ShadeAppearance(
          card = shade(lightness = 96.0, chromaLimit = 12.0),
          header = shade(lightness = 88.0, chromaLimit = 35.0),
          text = shade(lightness = 9.0, chromaLimit = 20.0),
          quietText = shade(lightness = 30.0, chromaLimit = 25.0),
          strong = shade(lightness = 39.0, chromaLimit = 60.0),
          ownedRow = shade(lightness = 92.0, chromaLimit = 20.0),
        ),
        dark =
        ShadeAppearance(
          card = shade(lightness = 9.0, chromaLimit = 12.0),
          header = shade(lightness = 26.0, chromaLimit = 35.0),
          text = shade(lightness = 93.0, chromaLimit = 12.0),
          quietText = shade(lightness = 80.0, chromaLimit = 18.0),
          strong = shade(lightness = 76.0, chromaLimit = 60.0),
          ownedRow = shade(lightness = 20.0, chromaLimit = 22.0),
        ),
        // 45% of the way from the color's own lightness to white.
        ice = shade(lightness = own.lightness + 0.45 * (100 - own.lightness), chromaLimit = 45.0),
        stem = shade(lightness = 67.0, chromaLimit = 35.0),
      )
    }
  }
}

val Look.shades: Shades
  get() = Shades.of(color)

/** D65, the daylight white that sRGB is defined against. */
private const val WHITE_X = 0.95047
private const val WHITE_Y = 1.0
private const val WHITE_Z = 1.08883

/** CIELAB's curve is a cube root above [EPSILON] and a straight line of slope [KAPPA] below it. */
private const val EPSILON = 216.0 / 24389.0
private const val KAPPA = 24389.0 / 27.0

/** How far outside 0 to 1 a linear channel may be and still be in sRGB. */
private const val TOLERANCE = 0.0001

/**
 * The same color as a hex value, written in CIELAB (D65). The numbers here are the published sRGB and
 * CIELAB ones, not ours (CAT-067).
 *
 * [lightness] runs from 0, black, to 100, white, in steps that look even. [chroma] is how vivid the
 * color is, and 0 is grey. [hue] is the angle around the color wheel, in radians.
 */
private class Lab(val lightness: Double, val chroma: Double, val hue: Double) {

  /** This hue at another lightness, with no more chroma than the limit and no more than sRGB holds. */
  fun color(lightness: Double, chromaLimit: Double): Int {
    val start = min(chroma, chromaLimit)
    var channels = linearChannels(lightness, start)
    // Down in steps of 1% of the starting chroma, to none.
    var step = 1
    while (step <= 100 && channels.any { it < -TOLERANCE || it > 1 + TOLERANCE }) {
      channels = linearChannels(lightness, start * (100 - step) / 100)
      step++
    }
    return channels.fold(0) { packed, channel ->
      val value = channel.coerceIn(0.0, 1.0)
      // Back onto sRGB's curve.
      val encoded = if (value <= 0.0031308) 12.92 * value else 1.055 * value.pow(1 / 2.4) - 0.055
      // Halves up.
      (packed shl 8) or floor(encoded * 255 + 0.5).toInt()
    }
  }

  private fun linearChannels(lightness: Double, chroma: Double): DoubleArray {
    val fromY = (lightness + 16) / 116
    val fromX = fromY + chroma * cos(hue) / 500
    val fromZ = fromY - chroma * sin(hue) / 200
    fun inverse(value: Double): Double {
      val cubed = value * value * value
      return if (cubed > EPSILON) cubed else (116 * value - 16) / KAPPA
    }
    val ratioY = if (lightness > KAPPA * EPSILON) fromY * fromY * fromY else lightness / KAPPA
    val x = inverse(fromX) * WHITE_X
    val y = ratioY * WHITE_Y
    val z = inverse(fromZ) * WHITE_Z
    // XYZ to linear RGB.
    return doubleArrayOf(
      3.2404542 * x - 1.5371385 * y - 0.4985314 * z,
      -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
      0.0556434 * x - 0.2040259 * y + 1.0572252 * z,
    )
  }

  companion object {
    fun of(color: Int): Lab {
      // sRGB stores its channels on a curve. This takes one back to an amount of light.
      fun linear(shift: Int): Double {
        val value = ((color shr shift) and 0xFF) / 255.0
        return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
      }
      fun curve(value: Double) = if (value > EPSILON) value.pow(1.0 / 3.0) else (KAPPA * value + 16) / 116
      val red = linear(16)
      val green = linear(8)
      val blue = linear(0)
      // Linear RGB to XYZ, each against the white.
      val fromX = curve((0.4124564 * red + 0.3575761 * green + 0.1804375 * blue) / WHITE_X)
      val fromY = curve((0.2126729 * red + 0.7151522 * green + 0.0721750 * blue) / WHITE_Y)
      val fromZ = curve((0.0193339 * red + 0.1191920 * green + 0.9503041 * blue) / WHITE_Z)
      val redGreen = 500 * (fromX - fromY)
      val yellowBlue = 200 * (fromY - fromZ)
      return Lab(116 * fromY - 16, hypot(redGreen, yellowBlue), atan2(yellowBlue, redGreen))
    }
  }
}
