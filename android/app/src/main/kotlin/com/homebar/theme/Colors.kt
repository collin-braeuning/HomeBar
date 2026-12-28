package com.homebar.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** An opaque color from its RGB hex value. */
internal fun rgb(hex: Int) = Color(0xFF000000 or hex.toLong())

/**
 * The app's black, white and greys. With the warning colors, they are every color outside a drink and
 * an ingredient category. The names are the ones the design uses.
 */
internal data class NeutralColors(
  val page: Color,
  val panel: Color,
  val field: Color,
  val ink: Color,
  val quietInk: Color,
  val ring: Color,
  /** Translucent in dark: composite it over [page] where an opaque color is needed. */
  val placeholder: Color,
  val onInk: Color,
  /** The border of a filter chip that is off. */
  val chipOutline: Color,
  /** The category under an ingredient's name. */
  val categoryText: Color,
  /** A category's icon, dark in both appearances. */
  val categoryIcon: Color,
  /** Whether a category picture with no shape behind it is in its category's color, not in [categoryIcon]. */
  val bareIconInCategoryColor: Boolean,
  /** What a buy suggestion finishes. */
  val controlInk: Color,
)

/** The neutrals of the current appearance, for the colors Material has no role for. */
internal val LocalNeutralColors = staticCompositionLocalOf { LightNeutral }

/** What says something is wrong, always beside a mark or words. */
internal data class WarningColors(val fill: Color, val text: Color, val mark: Color)

internal val LightNeutral =
  NeutralColors(
    page = rgb(0xFFFFFF),
    panel = rgb(0xF5F5F8),
    field = rgb(0xEFEEF3),
    ink = rgb(0x1B1B1F),
    quietInk = rgb(0x5B5B63),
    ring = rgb(0x77777F),
    placeholder = rgb(0xE6E6EB),
    onInk = rgb(0xFFFFFF),
    chipOutline = rgb(0xA3A2AB),
    categoryText = rgb(0x3A3A42),
    categoryIcon = rgb(0x17171B),
    bareIconInCategoryColor = false,
    controlInk = rgb(0x46464F),
  )

internal val DarkNeutral =
  NeutralColors(
    page = rgb(0x121317),
    panel = rgb(0x1D1E23),
    field = rgb(0x24252B),
    ink = rgb(0xECEBF2),
    quietInk = rgb(0xA8A8B2),
    ring = rgb(0x92929C),
    placeholder = Color.White.copy(alpha = 0.15f),
    onInk = rgb(0x15160F),
    chipOutline = rgb(0x62626D),
    categoryText = rgb(0xE4E4EA),
    categoryIcon = rgb(0x17171B),
    bareIconInCategoryColor = true,
    controlInk = rgb(0xC4C4CF),
  )

internal val LightWarning =
  WarningColors(fill = rgb(0xFFF0EA), text = rgb(0x3A0B00), mark = rgb(0xC23A1C))

internal val DarkWarning =
  WarningColors(fill = rgb(0x2B130C), text = rgb(0xFFE4DB), mark = rgb(0xFF9175))
