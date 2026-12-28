package com.homebar.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The ingredient tile's sizes and corner. A wrapped name makes it taller than [MinHeight]. */
internal object IngredientTileSize {
  val MinHeight = 102.dp
  val Corner = 20.dp
  val InsetHorizontal = 12.dp
  val InsetVertical = 9.dp
  val Icon = 44.dp
  val Mark = 24.dp
}

/** The search field's height; it is a pill. */
internal val SearchFieldHeight = 56.dp

internal val IngredientNameStyle =
  Typography().titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight(700))

internal val IngredientCategoryStyle =
  Typography().bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight(500))
