package com.homebar.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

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
)

/** The neutrals of the current appearance, for the colors Material has no role for. */
internal val LocalNeutralColors = staticCompositionLocalOf { LightNeutral }

/** What says something is wrong, always beside a mark or words. */
internal data class WarningColors(val fill: Color, val text: Color, val mark: Color)

internal val LightNeutral =
  NeutralColors(
    page = Color(0xFFFFFFFF),
    panel = Color(0xFFF5F5F8),
    field = Color(0xFFEFEEF3),
    ink = Color(0xFF1B1B1F),
    quietInk = Color(0xFF5B5B63),
    ring = Color(0xFF77777F),
    placeholder = Color(0xFFE6E6EB),
    onInk = Color(0xFFFFFFFF),
    chipOutline = Color(0xFFA3A2AB),
    categoryText = Color(0xFF3A3A42),
    categoryIcon = Color(0xFF17171B),
  )

internal val DarkNeutral =
  NeutralColors(
    page = Color(0xFF121317),
    panel = Color(0xFF1D1E23),
    field = Color(0xFF24252B),
    ink = Color(0xFFECEBF2),
    quietInk = Color(0xFFA8A8B2),
    ring = Color(0xFF92929C),
    placeholder = Color.White.copy(alpha = 0.15f),
    onInk = Color(0xFF15160F),
    chipOutline = Color(0xFF62626D),
    categoryText = Color(0xFFE4E4EA),
    categoryIcon = Color(0xFF17171B),
  )

internal val LightWarning =
  WarningColors(fill = Color(0xFFFFF0EA), text = Color(0xFF3A0B00), mark = Color(0xFFC23A1C))

internal val DarkWarning =
  WarningColors(fill = Color(0xFF2B130C), text = Color(0xFFFFE4DB), mark = Color(0xFFFF9175))
