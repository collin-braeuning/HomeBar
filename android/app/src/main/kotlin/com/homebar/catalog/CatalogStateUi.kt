package com.homebar.catalog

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.theme.HomeBarTheme

/**
 * Empty (FR-006) and error (FR-007) are different conditions and must not read alike. They
 * differ in wording and in what TalkBack announces: empty is a polite statement of fact, the
 * error is assertive and is prefixed so it is never mistaken for an empty catalog.
 *
 * Both scroll, so wrapped text at maximum font size is never clipped.
 */
@Composable
internal fun CatalogEmpty(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.catalog_empty_announcement)
  StateMessage(
    title = stringResource(R.string.catalog_empty_title),
    body = stringResource(R.string.catalog_empty_body),
    modifier =
      modifier.semantics(mergeDescendants = true) {
        contentDescription = announcement
        liveRegion = LiveRegionMode.Polite
      },
  )
}

@Composable
internal fun CatalogError(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.catalog_error_announcement)
  StateMessage(
    title = stringResource(R.string.catalog_error_title),
    body = stringResource(R.string.catalog_error_body),
    isError = true,
    modifier =
      modifier.semantics(mergeDescendants = true) {
        contentDescription = announcement
        liveRegion = LiveRegionMode.Assertive
      },
  )
}

@Composable
internal fun CatalogLoading(modifier: Modifier = Modifier) {
  val label = stringResource(R.string.catalog_loading)
  Column(
    modifier = modifier.fillMaxSize().semantics { contentDescription = label },
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    CircularProgressIndicator()
  }
}

@Composable
private fun StateMessage(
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
private fun EmptyPreview() {
  HomeBarTheme { CatalogEmpty() }
}

@Preview(showBackground = true)
@Composable
private fun ErrorPreview() {
  HomeBarTheme { CatalogError() }
}
