package com.homebar.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.homebar.R
import com.homebar.drawing.MessageArt
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.ListHeadingStyle
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.MessageSize
import com.homebar.theme.PlaceholderSize
import com.homebar.theme.RecipeListSize
import com.homebar.ui.Message
import com.homebar.ui.MessageWords
import com.homebar.ui.PlaceholderBar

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

/**
 * The filters leave no recipe to list (REC-025). An item of the list, like the one above. Its button
 * is an element of its own (PAN-072).
 */
@Composable
internal fun CatalogNoMatches(onClear: () -> Unit, modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.recipes_no_matches_announcement)
  Column(modifier.fillMaxWidth().padding(MessageSize.Inset), horizontalAlignment = Alignment.CenterHorizontally) {
    MessageWords(
      art = MessageArt.NO_MATCHES,
      title = stringResource(R.string.recipes_no_matches_title),
      body = stringResource(R.string.recipes_no_matches_body),
      modifier =
      Modifier.semantics(mergeDescendants = true) {
        contentDescription = announcement
        liveRegion = LiveRegionMode.Polite
      },
    )
    TextButton(onClick = onClear, modifier = Modifier.padding(top = MessageSize.ActionTop)) {
      Text(stringResource(R.string.ingredient_clear_filters))
    }
  }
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

/**
 * Placeholders where the loaded list's suggestions and cards will be (REC-087): one element with the
 * loading label, and nothing in it to stop on (SHL-030). They don't move, and don't scroll.
 */
@Composable
internal fun CatalogLoading(modifier: Modifier = Modifier) {
  val label = stringResource(R.string.catalog_loading)
  Box(modifier.fillMaxSize().clearAndSetSemantics { contentDescription = label }) {
    // Its own scroll state: the list's kept position must not be clamped to the placeholders.
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = RecipeListPadding,
      verticalArrangement = Arrangement.spacedBy(RecipeListSize.Gap),
      userScrollEnabled = false,
    ) {
      item { GroupHeaderPlaceholder(PlaceholderSize.SuggestionsHeading) }
      item { BuySuggestionsPlaceholder() }
      item { GroupHeaderPlaceholder(PlaceholderSize.GroupHeading) }
      items(PlaceholderSize.CARDS) { RecipeCardPlaceholder(Modifier.testTag(CARD_PLACEHOLDER_TAG)) }
    }
  }
}

@Composable
private fun GroupHeaderPlaceholder(width: Dp) {
  PlaceholderBar(ListHeadingStyle, width, Modifier.padding(top = RecipeListSize.HeaderTop))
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
