package com.homebar.ui

import android.graphics.Rect
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * REC-067, PAN-073: lays [content] out on one side of [fold], the hinge in window pixels, or across the
 * full width without one. [content] takes the modifier that places it.
 */
@Composable
internal fun BesideFold(fold: Rect?, modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) {
  val density = LocalDensity.current
  val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
  // Where the area starts in the window, to place the fold within the content.
  var originX by remember { mutableIntStateOf(0) }
  BoxWithConstraints(
    modifier = modifier.fillMaxSize().onGloballyPositioned { originX = it.positionInWindow().x.roundToInt() },
  ) {
    val width = maxWidth.value
    val left = fold?.let { with(density) { (it.left - originX).toDp().value } }
    val right = fold?.let { with(density) { (it.right - originX).toDp().value } }
    // Content space starts at the leading edge (SHL-026), which is the right one right to left.
    val placement =
      messagePlacement(
        width,
        if (rightToLeft) right?.let { width - it } else left,
        if (rightToLeft) left?.let { width - it } else right,
      )
    content(Modifier.padding(start = placement.offset.dp).width(placement.width.dp))
  }
}
