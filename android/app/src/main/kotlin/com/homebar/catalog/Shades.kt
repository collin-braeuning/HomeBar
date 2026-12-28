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
 * [ice] and [stem] are the same in both appearances.
 */
data class Shades(val light: ShadeAppearance, val dark: ShadeAppearance, val ice: Int, val stem: Int) {
  companion object {
    private val kept = ConcurrentHashMap<Int, Shades>()

    /** Worked out the first time a color is asked for, and kept. */
    fun of(color: Int): Shades = kept.getOrPut(color) { working(color) }

    private fun working(color: Int): Shades {
      val own = Lab.of(color)
      fun shade(lightness: Double, limit: Double) = own.color(lightness, limit)
      return Shades(
        light =
        ShadeAppearance(
          card = shade(96.0, 12.0),
          header = shade(88.0, 35.0),
          text = shade(9.0, 20.0),
          quietText = shade(30.0, 25.0),
          strong = shade(39.0, 60.0),
          ownedRow = shade(92.0, 20.0),
        ),
        dark =
        ShadeAppearance(
          card = shade(9.0, 12.0),
          header = shade(26.0, 35.0),
          text = shade(93.0, 12.0),
          quietText = shade(80.0, 18.0),
          strong = shade(76.0, 60.0),
          ownedRow = shade(20.0, 22.0),
        ),
        ice = shade(own.lightness + 0.45 * (100 - own.lightness), 45.0),
        stem = shade(67.0, 35.0),
      )
    }
  }
}

val Look.shades: Shades
  get() = Shades.of(color)

private const val WHITE_X = 0.95047
private const val WHITE_Y = 1.0
private const val WHITE_Z = 1.08883
private const val EPSILON = 216.0 / 24389.0
private const val KAPPA = 24389.0 / 27.0

/** How far outside 0 to 1 a linear channel may be and still be in sRGB. */
private const val TOLERANCE = 0.0001

/** A color in CIELAB (D65), by lightness, chroma and hue. */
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
    return doubleArrayOf(
      3.2404542 * x - 1.5371385 * y - 0.4985314 * z,
      -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
      0.0556434 * x - 0.2040259 * y + 1.0572252 * z,
    )
  }

  companion object {
    fun of(color: Int): Lab {
      fun linear(shift: Int): Double {
        val value = ((color shr shift) and 0xFF) / 255.0
        return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
      }
      fun curve(value: Double) = if (value > EPSILON) value.pow(1.0 / 3.0) else (KAPPA * value + 16) / 116
      val red = linear(16)
      val green = linear(8)
      val blue = linear(0)
      val fromX = curve((0.4124564 * red + 0.3575761 * green + 0.1804375 * blue) / WHITE_X)
      val fromY = curve((0.2126729 * red + 0.7151522 * green + 0.0721750 * blue) / WHITE_Y)
      val fromZ = curve((0.0193339 * red + 0.1191920 * green + 0.9503041 * blue) / WHITE_Z)
      val redGreen = 500 * (fromX - fromY)
      val yellowBlue = 200 * (fromY - fromZ)
      return Lab(116 * fromY - 16, hypot(redGreen, yellowBlue), atan2(yellowBlue, redGreen))
    }
  }
}
