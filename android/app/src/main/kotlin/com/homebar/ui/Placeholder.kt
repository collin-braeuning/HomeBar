package com.homebar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.homebar.theme.LocalNeutralColors

// What stands for a picture or a line of text while a list loads (design.md, Placeholder). Still, and
// with nothing for assistive technology: the list that holds them is the one element (SHL-030).

/**
 * A bar for one line of [style]. It takes the height that line will take, at any text size, and is as
 * tall in it as the letters.
 */
@Composable
internal fun PlaceholderBar(style: TextStyle, width: Dp, modifier: Modifier = Modifier) {
  val color = LocalNeutralColors.current.placeholder
  val height = with(LocalDensity.current) { style.fontSize.toDp() }
  Text(
    text = " ",
    style = style,
    modifier =
    modifier.width(width).drawBehind {
      val bar = height.toPx()
      drawRoundRect(color, Offset(0f, (size.height - bar) / 2), Size(size.width, bar), CornerRadius(bar / 2))
    },
  )
}

/** A round one, for a mark or a heart. */
@Composable
internal fun PlaceholderCircle(diameter: Dp, modifier: Modifier = Modifier) {
  Box(modifier.size(diameter).background(LocalNeutralColors.current.placeholder, CircleShape))
}

/** A scalloped one, for a picture's shape. [path] is in a 100 by 100 box. */
@Composable
internal fun PlaceholderShape(path: String, size: Dp, modifier: Modifier = Modifier) {
  val color = LocalNeutralColors.current.placeholder
  val shape = remember(path) { PathParser().parsePathString(path).toPath() }
  Canvas(modifier.size(size)) {
    scale(this.size.minDimension / SHAPE_BOX, pivot = Offset.Zero) { drawPath(shape, color) }
  }
}

private const val SHAPE_BOX = 100f
