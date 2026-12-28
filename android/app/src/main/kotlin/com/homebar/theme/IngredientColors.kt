package com.homebar.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.homebar.ingredients.IngredientCategory

/**
 * A category's colors: behind its icon, filling the tile of an ingredient that is owned or not, and
 * filling a buy suggestion.
 */
internal data class IngredientColors(val icon: Color, val owned: Color, val notOwned: Color, val suggestion: Color)

internal val LightIngredientColors: Map<IngredientCategory, IngredientColors> =
  mapOf(
    IngredientCategory.SPIRIT to
      IngredientColors(
        icon = rgb(0xFFC44D),
        owned = rgb(0xFFE5B1),
        notOwned = rgb(0xFFF5E1),
        suggestion = rgb(0xFFF1D1),
      ),
    IngredientCategory.LIQUEUR to
      IngredientColors(
        icon = rgb(0xFF7F5E),
        owned = rgb(0xFFC7B8),
        notOwned = rgb(0xFFE9E4),
        suggestion = rgb(0xFFE5DD),
      ),
    IngredientCategory.MIXER to
      IngredientColors(
        icon = rgb(0x76C9F2),
        owned = rgb(0xC3E7F9),
        notOwned = rgb(0xE8F6FD),
        suggestion = rgb(0xDFF3FD),
      ),
    IngredientCategory.JUICE to
      IngredientColors(
        icon = rgb(0xCBE467),
        owned = rgb(0xE8F3BC),
        notOwned = rgb(0xF6FAE5),
        suggestion = rgb(0xF1F8D4),
      ),
    IngredientCategory.SYRUP to
      IngredientColors(
        icon = rgb(0xF79CC1),
        owned = rgb(0xFBD3E4),
        notOwned = rgb(0xFEEEF4),
        suggestion = rgb(0xFDE7F0),
      ),
    IngredientCategory.BITTERS to
      IngredientColors(
        icon = rgb(0xB09AF5),
        owned = rgb(0xDCD3FB),
        notOwned = rgb(0xF2EEFD),
        suggestion = rgb(0xECE6FE),
      ),
    IngredientCategory.GARNISH to
      IngredientColors(
        icon = rgb(0x6BCD92),
        owned = rgb(0xBEE9CF),
        notOwned = rgb(0xE6F6EC),
        suggestion = rgb(0xDEF5E7),
      ),
    IngredientCategory.OTHER to
      IngredientColors(
        icon = rgb(0xA9B6C8),
        owned = rgb(0xD9DFE7),
        notOwned = rgb(0xF0F3F6),
        suggestion = rgb(0xE8EDF3),
      ),
  )

internal val DarkIngredientColors: Map<IngredientCategory, IngredientColors> =
  mapOf(
    IngredientCategory.SPIRIT to
      IngredientColors(
        icon = rgb(0xFFC44D),
        owned = rgb(0x6B542A),
        notOwned = rgb(0x3D321F),
        suggestion = rgb(0x493B22),
      ),
    IngredientCategory.LIQUEUR to
      IngredientColors(
        icon = rgb(0xFF7F5E),
        owned = rgb(0x6B3A30),
        notOwned = rgb(0x3D2522),
        suggestion = rgb(0x492B26),
      ),
    IngredientCategory.MIXER to
      IngredientColors(
        icon = rgb(0x76C9F2),
        owned = rgb(0x375668),
        notOwned = rgb(0x23333E),
        suggestion = rgb(0x283C49),
      ),
    IngredientCategory.JUICE to
      IngredientColors(
        icon = rgb(0xCBE467),
        owned = rgb(0x576134),
        notOwned = rgb(0x343824),
        suggestion = rgb(0x3D4328),
      ),
    IngredientCategory.SYRUP to
      IngredientColors(
        icon = rgb(0xF79CC1),
        owned = rgb(0x684556),
        notOwned = rgb(0x3C2B35),
        suggestion = rgb(0x47323E),
      ),
    IngredientCategory.BITTERS to
      IngredientColors(
        icon = rgb(0xB09AF5),
        owned = rgb(0x4D446A),
        notOwned = rgb(0x2E2A3F),
        suggestion = rgb(0x36314A),
      ),
    IngredientCategory.GARNISH to
      IngredientColors(
        icon = rgb(0x6BCD92),
        owned = rgb(0x335844),
        notOwned = rgb(0x21342C),
        suggestion = rgb(0x263D32),
      ),
    IngredientCategory.OTHER to
      IngredientColors(
        icon = rgb(0xA9B6C8),
        owned = rgb(0x4A4F58),
        notOwned = rgb(0x2D3036),
        suggestion = rgb(0x35383F),
      ),
  )

internal val LocalIngredientColors = staticCompositionLocalOf { LightIngredientColors }
