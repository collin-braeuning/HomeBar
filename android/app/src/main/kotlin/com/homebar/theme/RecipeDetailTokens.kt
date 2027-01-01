package com.homebar.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun style(size: Int, line: Int, weight: Int, from: TextStyle) =
  from.copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight))

/**
 * How the recipe's header is laid out in one of its three places: filling a single pane, beside the
 * list, and beside the list where the pane is wide (REC-080 to REC-082).
 */
internal data class HeaderSize(
  val nameStyle: TextStyle,
  val descriptorStyle: TextStyle,
  /** The scalloped shape behind the drawing: at most this, and at most [artShare] of the width. */
  val artMax: Dp,
  val artShare: Float,
  /** Narrower than this the name shrinks instead, so that no word of it breaks. */
  val artMin: Dp,
  /** Keeps the drawing clear of the way back and the heart before any scrolling. */
  val artTop: Dp,
  val artEnd: Dp,
  val inset: Dp,
  val wordsTop: Dp,
  val bottom: Dp,
  val minHeight: Dp,
  /** The heart, in from the header's top and end edges. */
  val heartInset: Dp,
  /** Round only for the panel beside the list: with one pane the header is a rectangle (REC-080). */
  val corner: Dp = 0.dp,
)

internal val HeaderOnePane =
  HeaderSize(
    nameStyle = style(45, 48, 800, Typography().displayMedium),
    descriptorStyle = style(16, 22, 500, Typography().bodyLarge),
    artMax = 226.dp,
    artShare = 0.55f,
    artMin = 150.dp,
    artTop = 55.dp,
    artEnd = 10.dp,
    inset = 16.dp,
    wordsTop = 64.dp,
    bottom = 15.dp,
    minHeight = 0.dp,
    heartInset = 8.dp,
  )

internal val HeaderBeside =
  HeaderSize(
    nameStyle = style(34, 40, 800, Typography().headlineLarge),
    descriptorStyle = style(16, 22, 500, Typography().bodyLarge),
    artMax = 148.dp,
    artShare = 0.38f,
    artMin = 110.dp,
    artTop = 44.dp,
    artEnd = 8.dp,
    inset = 20.dp,
    wordsTop = 16.dp,
    bottom = 24.dp,
    minHeight = 200.dp,
    corner = 28.dp,
    heartInset = 4.dp,
  )

internal val HeaderWide =
  HeaderSize(
    nameStyle = style(64, 72, 800, Typography().displayLarge),
    descriptorStyle = style(20, 28, 500, Typography().titleLarge),
    artMax = 276.dp,
    artShare = 0.34f,
    artMin = 200.dp,
    artTop = 20.dp,
    artEnd = 56.dp,
    inset = 32.dp,
    wordsTop = 56.dp,
    bottom = 32.dp,
    minHeight = 316.dp,
    corner = 32.dp,
    heartInset = 12.dp,
  )

/** What the header's sizes share. */
internal object HeaderShared {
  /** The room between a panel and the top and trailing edges of its pane. */
  val PanelMargin = 8.dp

  /** A pane this wide beside the list draws the wide header. */
  val WideFrom = 600.dp
  val BarHeight = 64.dp
  val BarInset = 8.dp

  /** From the bar to the first word, where there is no drawing and the heart is over the words. */
  val LargeTextTop = 64.dp
  val DescriptorTop = 8.dp
  val WordsBottom = 8.dp
  val PillTop = 24.dp
  val PillHorizontal = 14.dp
  val PillVertical = 6.dp
  val BoxCorner = 24.dp
  val BoxHorizontal = 16.dp
  val BoxVertical = 10.dp

  /** The drawing's width as a share of the shape behind it. */
  const val DRAWING_SHARE = 0.592f

  /** The shape behind the drawing is the stem shade at this strength over the header (021 A28). */
  const val SHAPE_ALPHA = 0.22f
}

/** An ingredient line's row. */
internal object RecipeRowSize {
  val MinHeight = 46.dp
  val Corner = 16.dp
  val Start = 16.dp
  val End = 14.dp
  val Vertical = 8.dp
  val Gap = 4.dp
  val PartGap = 6.dp
}

/** The unit and quantity controls, and a step's number. */
internal object RecipeControlSize {
  val Target = 48.dp
  val Gap = 8.dp
  val SegmentGap = 2.dp
  val SegmentMinWidth = 56.dp
  val SegmentInset = 16.dp
  val Check = 18.dp
  val CheckGap = 4.dp
  val SegmentOuterCorner = 24.dp
  val SegmentInnerCorner = 8.dp
  val CountWidth = 34.dp
  val StepShape = 30.dp
  val StepGap = 10.dp
  val StepTextTop = 4.dp
  val StepRows = 8.dp
  val Sections = 16.dp
}

internal val PillStyle = style(14, 20, 600, Typography().labelLarge)
internal val RecipeHeadingStyle = style(22, 28, 700, Typography().titleLarge)
internal val RecipeLineStyle = style(16, 22, 500, Typography().bodyLarge)
internal val StepStyle = style(16, 22, 400, Typography().bodyLarge)

/** A line's suggested brand, smaller than the line it sits under (REC-089). */
internal val BrandStyle = style(13, 18, 400, Typography().bodySmall)
internal val StepNumberStyle = style(14, 20, 800, Typography().labelLarge)
internal val UnitStyle = style(14, 20, 500, Typography().labelLarge)
internal val QuantityStyle = style(18, 24, 700, Typography().titleMedium)
internal val SourceStyle = style(13, 18, 500, Typography().bodySmall)
