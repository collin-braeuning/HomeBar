package com.homebar.theme

import kotlin.math.roundToInt

/** A drawing color in light and in dark, each `0xRRGGBB`. */
internal data class DrawingColor(val light: Int, val dark: Int = light)

/** The glass's color, the one color of a drawing that is neither the drink's nor in `drawings.json` (DRW-004). */
internal object DrawingColors {
  /**
   * The glass is white. In dark it is the opaque mix of white at 46% over the drink's dark header
   * shade, so a garnish behind the glass doesn't show through it (021 O27).
   */
  fun glass(darkHeader: Int) = DrawingColor(light = 0xFFFFFF, dark = darkGlass(darkHeader))

  /** White at 46% over [header], each channel rounded to the nearest whole value. */
  fun darkGlass(header: Int): Int = listOf(16, 8, 0).fold(0) { mixed, shift ->
    val channel = (header shr shift) and 0xFF
    mixed or ((channel + 0.46 * (255 - channel)).roundToInt() shl shift)
  }
}
