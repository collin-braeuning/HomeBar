package com.homebar.ingredients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.theme.HomeBarTheme

/**
 * The ingredient screens' non-list states. Empty is a polite statement of fact; the error is
 * assertive and prefixed so it is never heard as an empty catalog (FR-010, copy.md). Both
 * scroll, so wrapped text at the largest font size is never clipped.
 */
@Composable
internal fun IngredientsEmpty(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.ingredients_empty_announcement)
  IngredientsStateMessage(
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
  IngredientsStateMessage(
    title = stringResource(R.string.ingredients_error_title),
    body = stringResource(R.string.ingredients_error_body),
    isError = true,
    modifier =
      modifier.semantics(mergeDescendants = true) {
        contentDescription = announcement
        liveRegion = LiveRegionMode.Assertive
      },
  )
}

/**
 * Nothing visible because of the filters (FR-010): either the person owns nothing and asked for
 * owned ingredients, or nothing matched. Two messages, never collapsed into each other or into the
 * empty catalog.
 */
@Composable
internal fun IngredientsNothingVisible(
  title: Int,
  body: Int,
  announcement: Int,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spoken = stringResource(announcement)
  Column(
    modifier =
      modifier.semantics(mergeDescendants = true) {
        contentDescription = spoken
        liveRegion = LiveRegionMode.Polite
      },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    IngredientsStateMessage(title = stringResource(title), body = stringResource(body))
    androidx.compose.material3.TextButton(onClick = onClear) {
      Text(stringResource(R.string.ingredient_clear_filters))
    }
  }
}

@Composable
internal fun IngredientsLoading(modifier: Modifier = Modifier) {
  val label = stringResource(R.string.ingredients_loading)
  Column(
    // clearAndSetSemantics for the same reason as CatalogLoading: the spinner's own progress
    // node would otherwise be a second, unlabelled stop beside this label.
    modifier = modifier.fillMaxSize().clearAndSetSemantics { contentDescription = label },
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    CircularProgressIndicator()
  }
}

@Composable
private fun IngredientsStateMessage(
  title: String,
  body: String,
  modifier: Modifier = Modifier,
  isError: Boolean = false,
) {
  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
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
