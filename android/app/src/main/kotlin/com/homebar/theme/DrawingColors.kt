package com.homebar.theme

import kotlin.math.roundToInt

/** A drawing color in light and in dark, each `0xRRGGBB`. */
internal data class DrawingColor(val light: Int, val dark: Int = light)

/**
 * The drawings' colors that don't come from the drink, the same in light and dark except where there
 * are two (`design/starting-values/drawings.json` in feature 021).
 */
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

  val lemon = DrawingColor(0xF2B600)
  val lemonFlesh = DrawingColor(0xFBE58A)
  val lime = DrawingColor(0x5DA83A)
  val limeFlesh = DrawingColor(0xD3EDA6)
  val orange = DrawingColor(0xFF8A1C)
  val orangeFlesh = DrawingColor(0xFFD08A)
  val orangePeel = DrawingColor(0xFF9F1C)
  val cherry = DrawingColor(0xC2183C)
  val cherryStem = DrawingColor(light = 0x7A2A2A, dark = 0xC46A5C)
  val pineapple = DrawingColor(0xF4C430)
  val pineappleStripe = DrawingColor(0xC98F12)
  val leaf = DrawingColor(0x3F9B57)
  val berry = DrawingColor(0x8E2456)
  val berryStick = DrawingColor(0xB8892F)
  val mint = DrawingColor(0x2F9E5B)
  val mintLight = DrawingColor(0x4DBB77)
  val celery = DrawingColor(0x8CC152)
  val celeryVein = DrawingColor(0xC3E08F)
  val salt = DrawingColor(0xDCE3EC)
  val saltShade = DrawingColor(0x8492A6)
  val sugar = DrawingColor(0xEDBE7E)
  val sugarGrain = DrawingColor(0xFFF1D2)
}
