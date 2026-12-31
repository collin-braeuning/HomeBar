package com.homebar.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.homebar.catalog.ShadeAppearance
import com.homebar.catalog.Shades
import kotlin.math.floor

// How an ingredient's own color is drawn (PAN-076). No color here is chosen by category.

private const val NEAR_BLACK = 0x17171B
private const val WHITE = 0xFFFFFF

/** How much of the picture's color the edge has. */
private const val EDGE_INK = 0.3

/** The picture on a shape of [color]: near-black or white, whichever has more contrast with it. */
internal fun ingredientInk(color: Int): Color = rgb(ink(color))

/** The edge of a shape of [color]: its picture's color mixed 30% into it, each channel rounded halves up. */
internal fun iconEdge(color: Int): Color {
  val ink = ink(color)
  val mixed =
    listOf(16, 8, 0).fold(0) { packed, shift ->
      val own = (color shr shift) and 0xFF
      val other = (ink shr shift) and 0xFF
      (packed shl 8) or floor(own + EDGE_INK * (other - own) + 0.5).toInt()
    }
  return rgb(mixed)
}

/** A picture with no shape behind it (REC-076): near-black in light, the `strong` shade in dark. */
internal fun bareInk(color: Int, dark: Boolean): Color = rgb(if (dark) Shades.of(color).dark.strong else NEAR_BLACK)

/** The shades of an ingredient's color in the current appearance, the ones a drink's would have (CAT-066). */
@Composable
internal fun ingredientShades(color: Int): ShadeAppearance =
  Shades.of(color).let { if (LocalNeutralColors.current == DarkNeutral) it.dark else it.light }

private fun ink(color: Int): Int {
  val behind = rgb(color).luminance()
  fun contrast(other: Int): Float {
    val luminance = rgb(other).luminance()
    return (maxOf(behind, luminance) + 0.05f) / (minOf(behind, luminance) + 0.05f)
  }
  return if (contrast(NEAR_BLACK) >= contrast(WHITE)) NEAR_BLACK else WHITE
}
