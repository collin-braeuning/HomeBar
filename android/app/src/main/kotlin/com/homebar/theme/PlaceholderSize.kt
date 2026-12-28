package com.homebar.theme

import androidx.compose.ui.unit.dp

/** The loading drawings' bar widths, and how many placeholders more than fill a window. */
internal object PlaceholderSize {
  val SuggestionsHeading = 158.dp
  val GroupHeading = 126.dp
  val SuggestionName = 76.dp
  val SuggestionRowName = 86.dp
  val SuggestionNote = 88.dp

  val CardName = 128.dp
  val CardDescriptor = listOf(220.dp, 140.dp)
  val CardLines = listOf(112.dp, 88.dp, 136.dp, 104.dp, 92.dp)
  val Heart = 22.dp

  /** In turn, so that a column of tiles doesn't look ruled. */
  val TileNames = listOf(108.dp, 84.dp, 122.dp, 108.dp, 96.dp)
  val TileCategory = 58.dp

  const val CARDS = 12
  const val TILES = 60
}
