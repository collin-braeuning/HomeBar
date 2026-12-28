package com.homebar.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.homebar.R
import com.homebar.drawing.MessageArt
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.MessageSize
import com.homebar.ui.Message
import com.homebar.ui.MessageWords

/**
 * Empty (REC-002) and error (REC-003) are different conditions and must not read alike. They
 * differ in wording and in what TalkBack announces: empty is a polite statement of fact, the
 * error is assertive and is prefixed so it is never mistaken for an empty catalog.
 *
 * Both scroll, so wrapped text at maximum font size is never clipped.
 */
@Composable
internal fun CatalogEmpty(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.catalog_empty_announcement)
  Message(
    art = MessageArt.NO_RECIPES,
    title = stringResource(R.string.catalog_empty_title),
    body = stringResource(R.string.catalog_empty_body),
    modifier =
    modifier.semantics(mergeDescendants = true) {
      contentDescription = announcement
      liveRegion = LiveRegionMode.Polite
    },
  )
}

/**
 * The favorites filter leaves no recipe to list: calm, like the empty catalog. An item of the list,
 * so it neither fills the screen nor scrolls on its own.
 */
@Composable
internal fun CatalogNoFavorites(modifier: Modifier = Modifier) {
  MessageWords(
    art = MessageArt.NO_FAVORITES,
    title = stringResource(R.string.favorites_empty_title),
    body = stringResource(R.string.favorites_empty_body),
    modifier =
    modifier.padding(MessageSize.Inset).semantics(mergeDescendants = true) {
      liveRegion = LiveRegionMode.Polite
    },
  )
}

@Composable
internal fun CatalogError(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.catalog_error_announcement)
  Message(
    art = MessageArt.ERROR,
    title = stringResource(R.string.catalog_error_title),
    body = stringResource(R.string.catalog_error_body),
    modifier =
    modifier.semantics(mergeDescendants = true) {
      contentDescription = announcement
      liveRegion = LiveRegionMode.Assertive
    },
  )
}

/**
 * Beside the list when nothing is selected, on a panel. Calm, like the empty catalog, but not announced by
 * itself: it is not a live region. [modifier] carries what lets it take focus.
 */
@Composable
internal fun RecipePrompt(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.recipe_prompt_announcement)
  Message(
    art = MessageArt.CHOOSE,
    title = stringResource(R.string.recipe_prompt_title),
    body = stringResource(R.string.recipe_prompt_body),
    bodyWidth = MessageSize.PaneBodyWidth,
    modifier =
    modifier
      .semantics(mergeDescendants = true) { contentDescription = announcement }
      .padding(MessageSize.PanelMargin)
      .background(LocalNeutralColors.current.panel, RoundedCornerShape(MessageSize.PanelCorner)),
  )
}

@Composable
internal fun CatalogLoading(modifier: Modifier = Modifier) {
  val label = stringResource(R.string.catalog_loading)
  Column(
    // clearAndSetSemantics, not semantics: CircularProgressIndicator publishes its own
    // progressSemantics node, which TalkBack would otherwise focus as an unlabelled child
    // alongside this label. SHL-029 requires no element read as unlabelled.
    modifier = modifier.fillMaxSize().clearAndSetSemantics { contentDescription = label },
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    CircularProgressIndicator()
  }
}

@Preview(showBackground = true)
@Composable
private fun EmptyPreview() {
  HomeBarTheme { CatalogEmpty() }
}

@Preview(showBackground = true)
@Composable
private fun ErrorPreview() {
  HomeBarTheme { CatalogError() }
}
