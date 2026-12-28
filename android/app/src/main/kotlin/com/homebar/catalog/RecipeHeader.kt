package com.homebar.catalog

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import com.homebar.drawing.DrinkDrawing
import com.homebar.drawing.HEADER_SCALLOP
import com.homebar.theme.ACCESSIBILITY_FONT_SCALE
import com.homebar.theme.HeaderShared
import com.homebar.theme.HeaderSize
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.PillStyle
import com.homebar.theme.rgb

internal const val HEADER_DRAWING_TAG = "header-drawing"
internal const val HEADER_FILL_TAG = "header-fill"

/**
 * The drink's name, descriptor and match status on its header shade, with its drawing (REC-080 to
 * REC-082). [status] is `null` while the owned set is unread, and then no room is kept for it.
 *
 * The status is a pill: across the bottom edge when the recipe fills the window, inside the header
 * beside the list, where the drawing gives up room to it as it does to the name. Where its words would
 * wrap, and at an accessibility text size, it is a box inside.
 */
@Composable
internal fun RecipeHeader(
  recipe: Recipe,
  status: String?,
  drink: ShadeAppearance,
  size: HeaderSize,
  besideList: Boolean,
  width: Dp,
  modifier: Modifier = Modifier,
  /** The name's focus and heading. */
  nameModifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val measurer = rememberTextMeasurer()
  val largeText = density.fontScale >= ACCESSIBILITY_FONT_SCALE
  fun widthOf(words: String, style: TextStyle) = with(density) { measurer.measure(words, style).size.width.toDp() }

  // The drawing gives up room to the name's longest word, down to a floor; then the name shrinks.
  val room = width - size.inset - size.artEnd
  val longest = recipe.name.split(' ').maxOf { widthOf(it, size.nameStyle) } + 1.dp
  val pillWidth = status?.let { widthOf(it, PillStyle) + HeaderShared.PillHorizontal * 2 } ?: 0.dp
  val besidePill = if (besideList && pillWidth <= room - size.artMin) pillWidth else 0.dp
  val art =
    if (largeText) {
      0.dp
    } else {
      min(min(size.artMax, width * size.artShare), room - max(longest, besidePill)).coerceAtLeast(size.artMin)
    }
  val wordsWidth = if (largeText) width - size.inset * 2 else room - art
  val shrink = if (largeText) 1f else (wordsWidth / longest).coerceAtMost(1f)
  val nameStyle =
    if (shrink < 1f) {
      size.nameStyle.copy(
        fontSize = size.nameStyle.fontSize * shrink,
        lineHeight = size.nameStyle.lineHeight * shrink,
      )
    } else {
      size.nameStyle
    }

  val pillRoom = if (besideList) wordsWidth else width - size.inset * 2
  val boxed = status != null && (largeText || pillWidth > pillRoom)
  val straddles = status != null && !boxed && !besideList
  val pillHalf = with(density) { PillStyle.lineHeight.toDp() } / 2 + HeaderShared.PillVertical
  val shape: Shape =
    if (besideList) {
      RoundedCornerShape(size.corner)
    } else {
      RoundedCornerShape(bottomStart = size.corner, bottomEnd = size.corner)
    }

  Box(modifier.width(width)) {
    Box(
      Modifier
        .matchParentSize()
        .padding(bottom = if (straddles) pillHalf else 0.dp)
        .background(rgb(drink.header), shape)
        .testTag(HEADER_FILL_TAG),
    )
    Column(Modifier.fillMaxWidth()) {
      Row(Modifier.fillMaxWidth().heightIn(min = if (largeText) 0.dp else size.minHeight)) {
        Column(
          Modifier
            .weight(1f)
            .padding(
              start = size.inset,
              end = if (largeText) size.inset else 0.dp,
              top = if (largeText) HeaderShared.LargeTextTop else size.wordsTop,
              bottom = if (straddles || boxed) HeaderShared.WordsBottom else size.bottom,
            ),
        ) {
          Text(recipe.name, style = nameStyle, color = rgb(drink.text), modifier = nameModifier)
          Text(
            recipe.descriptor,
            style = size.descriptorStyle,
            color = rgb(drink.quietText),
            modifier = Modifier.padding(top = HeaderShared.DescriptorTop),
          )
          if (status != null && besideList && !boxed) {
            StatusPill(status, drink, Modifier.padding(top = HeaderShared.PillTop))
          }
        }
        if (!largeText) {
          HeaderArt(recipe.look, art, Modifier.padding(top = size.artTop, end = size.artEnd))
        }
      }
      if (status != null && boxed) {
        StatusBox(
          status,
          drink,
          Modifier.padding(start = size.inset, end = size.inset, bottom = HeaderShared.BoxHorizontal),
        )
      } else if (status != null && straddles) {
        StatusPill(status, drink, Modifier.padding(start = size.inset))
      } else if (!besideList && !largeText) {
        Spacer(Modifier.height(size.bottom))
      }
    }
  }
}

@Composable
private fun StatusPill(status: String, drink: ShadeAppearance, modifier: Modifier = Modifier) {
  Text(
    text = status,
    style = PillStyle,
    color = LocalNeutralColors.current.onInk,
    modifier =
    modifier
      .background(rgb(drink.strong), CircleShape)
      .padding(horizontal = HeaderShared.PillHorizontal, vertical = HeaderShared.PillVertical),
  )
}

@Composable
private fun StatusBox(status: String, drink: ShadeAppearance, modifier: Modifier = Modifier) {
  Text(
    text = status,
    style = PillStyle,
    color = LocalNeutralColors.current.onInk,
    modifier =
    modifier
      .fillMaxWidth()
      .background(rgb(drink.strong), RoundedCornerShape(HeaderShared.BoxCorner))
      .padding(horizontal = HeaderShared.BoxHorizontal, vertical = HeaderShared.BoxVertical),
  )
}

/** The drawing on its scalloped shape. Decoration: assistive technology skips it. */
@Composable
private fun HeaderArt(look: Look, side: Dp, modifier: Modifier = Modifier) {
  val fill = rgb(look.shades.stem).copy(alpha = HeaderShared.SHAPE_ALPHA)
  val scallop = remember { PathParser().parsePathString(HEADER_SCALLOP).toPath() }
  Box(modifier.size(side), contentAlignment = Alignment.Center) {
    Canvas(Modifier.matchParentSize()) {
      scale(size.minDimension / SCALLOP_BOX, pivot = Offset.Zero) { drawPath(scallop, fill) }
    }
    DrinkDrawing(look, Modifier.width(side * HeaderShared.DRAWING_SHARE).testTag(HEADER_DRAWING_TAG))
  }
}

private const val SCALLOP_BOX = 100f
