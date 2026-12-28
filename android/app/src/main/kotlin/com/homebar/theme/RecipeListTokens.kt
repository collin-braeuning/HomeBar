package com.homebar.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A font scale this large is an accessibility text size, where drawings give way to words (REC-077, PAN-065). */
internal const val ACCESSIBILITY_FONT_SCALE = 1.5f

/** The recipe list's screen edge, the space between its cards, and above its first one. */
internal object RecipeListSize {
  val ScreenEdge = 16.dp
  val Top = 4.dp
  val Gap = 8.dp
  val HeaderTop = 8.dp
}

/** A recipe card's sizes and corner. */
internal object RecipeCardSize {
  val Corner = 24.dp
  val Inset = 14.dp

  /** The scalloped shape, its distance from the card's leading edge, and where the words start beside it. */
  val Art = 92.dp
  val ArtStart = 10.dp
  val TextStart = 118.dp
  val Drawing = 54.dp

  /** Keeps a long name from running under the heart. */
  val NameEnd = 34.dp
  val DescriptorTop = 2.dp
  val NeedsTop = 5.dp
  val LinesTop = 8.dp
  val LargeTextLineGap = 4.dp

  /** Around the selected card (REC-070). */
  val SelectedOutline = 3.dp
}

/** The card's heart: a 48 dp target, with the button behind a favorite drawn smaller. */
internal object HeartSize {
  val Target = 48.dp
  val Fill = 34.dp
  val Corner = 12.dp

  /** From the card's end edge to the heart's middle. */
  val CenterEnd = 26.dp
}

/** The recipe list's title and the bar it shares with the favorites button. */
internal object ListBarSize {
  val MinHeight = 64.dp
  val Gap = 12.dp
}

/** A buy suggestion: rounded on the outside of the group and tighter between two of them. */
internal object SuggestionSize {
  val Height = 102.dp
  val OuterCorner = 24.dp
  val InnerCorner = 6.dp
  val Gap = 4.dp
  val Inset = 12.dp
  val InsetEnd = 8.dp
  val StackedInset = 14.dp
  val ContentGap = 7.dp
  val StackedContentGap = 12.dp
  val Icon = 36.dp

  /** Narrower than this, the list stacks the suggestions as compact rows (REC-076). */
  val SideBySideMinWidth = 340.dp
  val RowMinHeight = 40.dp
  val RowOuterCorner = 20.dp
  val RowInnerCorner = 5.dp
  val RowGap = 3.dp
  val RowInset = 12.dp
  val RowInsetVertical = 8.dp
  val RowContentGap = 10.dp
  val RowIcon = 20.dp
}

/** The hint and the pantry notices. */
internal object NoticeSize {
  val MinHeight = 64.dp
  val Corner = 24.dp
  val Inset = 14.dp
  val InsetVertical = 12.dp
  val Gap = 12.dp
  val Mark = 32.dp
  val Icon = 24.dp
}

/** The favorites filter button. Off it is a pill; on its corners tighten. */
internal object FavoritesButtonSize {
  val MinHeight = 40.dp
  val LargeTextMinHeight = 56.dp
  val CornerOff = 20.dp
  val CornerOn = 12.dp
}

private fun style(size: Int, line: Int, weight: Int, from: androidx.compose.ui.text.TextStyle) =
  from.copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight))

internal val ScreenTitleStyle = style(32, 40, 800, Typography().headlineLarge)
internal val ListHeadingStyle = style(18, 24, 700, Typography().titleMedium)
internal val CardTitleStyle = style(20, 26, 800, Typography().titleLarge)
internal val CardDescriptorStyle = style(14, 18, 500, Typography().bodyMedium)
internal val CardNeedsStyle = style(14, 19, 700, Typography().labelLarge)
internal val CardLineStyle = style(14, 20, 500, Typography().bodyMedium)

/** The amount at the start of an ingredient line. */
internal val CardMeasureWeight = FontWeight(700)
internal val SuggestionNameStyle = style(14, 19, 700, Typography().labelLarge)
internal val SuggestionNoteStyle = style(12, 16, 500, Typography().bodySmall)
internal val SuggestionRowNameStyle = style(16, 22, 600, Typography().titleMedium)
internal val SuggestionRowNoteStyle = style(13, 18, 500, Typography().bodySmall)
internal val NoticeStyle = style(14, 20, 500, Typography().bodyMedium)
