package com.homebar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.homebar.drawing.MessageArt
import com.homebar.drawing.MessageDrawing
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.MessageBodyStyle
import com.homebar.theme.MessageHeadingStyle
import com.homebar.theme.MessageSize

/**
 * A full-screen message: its drawing, heading, body and, where there is one, its [action], centered,
 * and scrolled together when they are taller than the screen (SHL-032).
 *
 * [modifier] takes the area. [words] goes on the drawing and the words alone, so that what announces
 * them leaves the action an element of its own (PAN-072).
 */
@Composable
internal fun Message(
  art: MessageArt,
  title: String,
  body: String,
  modifier: Modifier = Modifier,
  words: Modifier = Modifier,
  bodyWidth: Dp = MessageSize.BodyWidth,
  action: (@Composable () -> Unit)? = null,
) {
  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(MessageSize.Inset),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    MessageWords(art, title, body, words, bodyWidth)
    if (action != null) {
      Spacer(Modifier.height(MessageSize.ActionTop))
      action()
    }
  }
}

/** The drawing, heading and body of a message. */
@Composable
internal fun MessageWords(
  art: MessageArt,
  title: String,
  body: String,
  modifier: Modifier = Modifier,
  bodyWidth: Dp = MessageSize.BodyWidth,
) {
  val neutral = LocalNeutralColors.current
  Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    MessageDrawing(art)
    Text(
      text = title,
      style = MessageHeadingStyle,
      color = neutral.ink,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(top = MessageSize.HeadingTop),
    )
    Text(
      text = body,
      style = MessageBodyStyle,
      color = neutral.quietInk,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(top = MessageSize.BodyTop).widthIn(max = bodyWidth),
    )
  }
}
