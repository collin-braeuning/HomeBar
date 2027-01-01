package com.homebar.ingredients

import android.graphics.Rect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.homebar.theme.MessageActionStyle
import com.homebar.theme.MessageSize
import com.homebar.ui.Message
import com.homebar.ui.SearchField

/**
 * The ingredient screens' non-list states. Empty is a polite statement of fact; the error is
 * assertive and prefixed so it is never heard as an empty catalog (PAN-015, PAN-018). Both
 * scroll, so wrapped text at the largest font size is never clipped.
 */
@Composable
internal fun IngredientsEmpty(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.ingredients_empty_announcement)
  Message(
    art = MessageArt.NO_INGREDIENTS,
    title = stringResource(R.string.ingredients_empty_title),
    body = stringResource(R.string.ingredients_empty_body),
    modifier =
    modifier.semantics(mergeDescendants = true) {
      contentDescription = announcement
      liveRegion = LiveRegionMode.Polite
    },
  )
}

@Composable
internal fun IngredientsError(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.ingredients_error_announcement)
  Message(
    art = MessageArt.ERROR,
    title = stringResource(R.string.ingredients_error_title),
    body = stringResource(R.string.ingredients_error_body),
    modifier =
    modifier.semantics(mergeDescendants = true) {
      contentDescription = announcement
      liveRegion = LiveRegionMode.Assertive
    },
  )
}

/**
 * Nothing visible because of the filters (PAN-016, PAN-017): either the person owns nothing and asked for
 * owned ingredients, or nothing matched. Two messages, never collapsed into each other or into the
 * empty catalog.
 */
@Composable
internal fun IngredientsNothingVisible(
  art: MessageArt,
  title: Int,
  body: Int,
  announcement: Int,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spoken = stringResource(announcement)
  Message(
    art = art,
    title = stringResource(title),
    body = stringResource(body),
    bodyWidth = MessageSize.ActionBodyWidth,
    modifier = modifier,
    words =
    Modifier.semantics(mergeDescendants = true) {
      contentDescription = spoken
      liveRegion = LiveRegionMode.Polite
    },
  ) {
    FilledTonalButton(onClick = onClear, contentPadding = PaddingValues(horizontal = MessageSize.ActionInset)) {
      Text(stringResource(R.string.ingredient_clear_filters), style = MessageActionStyle)
    }
  }
}

/**
 * The search field and chips, disabled, over placeholders where the tiles will be (PAN-013, PAN-074,
 * PAN-075). The placeholders are one element with the loading label (SHL-030). They don't move.
 */
@Composable
internal fun IngredientsLoading(fold: Rect?, modifier: Modifier = Modifier) {
  val label = stringResource(R.string.ingredients_loading)
  // Its own scroll state: the list's kept position must not be clamped to the placeholders.
  val gridState = rememberLazyGridState()
  IngredientsFrame(
    fold = fold,
    modifier = modifier,
    controls = { plan ->
      IngredientControls(
        plan,
        field = {
          val placeholder = stringResource(R.string.ingredient_search_placeholder)
          SearchField(query = "", onQueryChange = {}, placeholder, enabled = false)
        },
        filters = { FilterChips(FilterCriteria(), send = {}, enabled = false) },
      )
    },
  ) { plan ->
    IngredientPlaceholderGrid(gridState, plan, Modifier.clearAndSetSemantics { contentDescription = label })
  }
}

@Preview(showBackground = true)
@Composable
private fun IngredientsEmptyPreview() {
  HomeBarTheme { IngredientsEmpty() }
}

@Preview(showBackground = true)
@Composable
private fun IngredientsErrorPreview() {
  HomeBarTheme { IngredientsError() }
}
