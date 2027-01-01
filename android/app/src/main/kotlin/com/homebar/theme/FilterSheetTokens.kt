package com.homebar.theme

import androidx.compose.ui.unit.dp

/** The list's Filter button. Off it is a pill; on its corners tighten. */
internal object FilterButtonSize {
  val MinHeight = 40.dp
  val CornerOff = 20.dp
  val CornerOn = 12.dp
  val Count = 22.dp
}

/** The filter sheet's sizes (015 design). */
internal object FilterSheetSize {
  /** Material stops at 640, and two sides need 800 (why: 015 research R8). */
  val MaxWidth = 960.dp
  val Edge = 16.dp
  val Corner = 20.dp
  val SectionGap = 20.dp
  val FavoritesMinHeight = 56.dp
  val LiquorMinHeight = 80.dp
  val Bottle = 36.dp
  val IngredientMinHeight = 56.dp
  val ShowMinHeight = 56.dp
}
