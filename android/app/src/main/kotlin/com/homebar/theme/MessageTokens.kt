package com.homebar.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The sizes and type of a message, from design/starting-values/tokens-android.json and
// design/states/ in feature 021.

internal object MessageSize {
  val Inset = 24.dp
  val HeadingTop = 20.dp
  val BodyTop = 6.dp
  val ActionTop = 20.dp
  val ActionInset = 20.dp

  /** The widest the body wraps at: alone, over an action, and in the recipe's pane. */
  val BodyWidth = 284.dp
  val ActionBodyWidth = 300.dp
  val PaneBodyWidth = 420.dp

  /** The panel behind the prompt in the recipe's pane. */
  val PanelMargin = 8.dp
  val PanelCorner = 32.dp
}

internal val MessageHeadingStyle = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
internal val MessageBodyStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal)
internal val MessageActionStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
