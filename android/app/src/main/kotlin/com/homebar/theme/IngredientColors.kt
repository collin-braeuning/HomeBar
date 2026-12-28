package com.homebar.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.homebar.ingredients.IngredientCategory

/** A category's colors: behind its icon, and filling the tile of an ingredient that is owned or not. */
internal data class IngredientColors(val icon: Color, val owned: Color, val notOwned: Color)

internal val LightIngredientColors: Map<IngredientCategory, IngredientColors> =
  mapOf(
    IngredientCategory.SPIRIT to
      IngredientColors(icon = Color(0xFFFFC44D), owned = Color(0xFFFFE5B1), notOwned = Color(0xFFFFF5E1)),
    IngredientCategory.LIQUEUR to
      IngredientColors(icon = Color(0xFFFF7F5E), owned = Color(0xFFFFC7B8), notOwned = Color(0xFFFFE9E4)),
    IngredientCategory.MIXER to
      IngredientColors(icon = Color(0xFF76C9F2), owned = Color(0xFFC3E7F9), notOwned = Color(0xFFE8F6FD)),
    IngredientCategory.JUICE to
      IngredientColors(icon = Color(0xFFCBE467), owned = Color(0xFFE8F3BC), notOwned = Color(0xFFF6FAE5)),
    IngredientCategory.SYRUP to
      IngredientColors(icon = Color(0xFFF79CC1), owned = Color(0xFFFBD3E4), notOwned = Color(0xFFFEEEF4)),
    IngredientCategory.BITTERS to
      IngredientColors(icon = Color(0xFFB09AF5), owned = Color(0xFFDCD3FB), notOwned = Color(0xFFF2EEFD)),
    IngredientCategory.GARNISH to
      IngredientColors(icon = Color(0xFF6BCD92), owned = Color(0xFFBEE9CF), notOwned = Color(0xFFE6F6EC)),
    IngredientCategory.OTHER to
      IngredientColors(icon = Color(0xFFA9B6C8), owned = Color(0xFFD9DFE7), notOwned = Color(0xFFF0F3F6)),
  )

internal val DarkIngredientColors: Map<IngredientCategory, IngredientColors> =
  mapOf(
    IngredientCategory.SPIRIT to
      IngredientColors(icon = Color(0xFFFFC44D), owned = Color(0xFF6B542A), notOwned = Color(0xFF3D321F)),
    IngredientCategory.LIQUEUR to
      IngredientColors(icon = Color(0xFFFF7F5E), owned = Color(0xFF6B3A30), notOwned = Color(0xFF3D2522)),
    IngredientCategory.MIXER to
      IngredientColors(icon = Color(0xFF76C9F2), owned = Color(0xFF375668), notOwned = Color(0xFF23333E)),
    IngredientCategory.JUICE to
      IngredientColors(icon = Color(0xFFCBE467), owned = Color(0xFF576134), notOwned = Color(0xFF343824)),
    IngredientCategory.SYRUP to
      IngredientColors(icon = Color(0xFFF79CC1), owned = Color(0xFF684556), notOwned = Color(0xFF3C2B35)),
    IngredientCategory.BITTERS to
      IngredientColors(icon = Color(0xFFB09AF5), owned = Color(0xFF4D446A), notOwned = Color(0xFF2E2A3F)),
    IngredientCategory.GARNISH to
      IngredientColors(icon = Color(0xFF6BCD92), owned = Color(0xFF335844), notOwned = Color(0xFF21342C)),
    IngredientCategory.OTHER to
      IngredientColors(icon = Color(0xFFA9B6C8), owned = Color(0xFF4A4F58), notOwned = Color(0xFF2D3036)),
  )

internal val LocalIngredientColors = staticCompositionLocalOf { LightIngredientColors }
