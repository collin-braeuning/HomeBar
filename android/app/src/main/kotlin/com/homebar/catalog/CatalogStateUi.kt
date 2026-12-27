package com.homebar.catalog

import android.graphics.Rect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.theme.HomeBarTheme
import kotlin.math.roundToInt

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

/**
 * The favorites filter leaves no recipe to list: calm, like the empty catalog. An item of the list,
 * so it neither fills the screen nor scrolls on its own.
 */
@Composable
internal fun CatalogNoFavorites(modifier: Modifier = Modifier) {
  Column(
    modifier =
    modifier.fillMaxWidth().padding(24.dp).semantics(mergeDescendants = true) {
      liveRegion = LiveRegionMode.Polite
    },
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = stringResource(R.string.favorites_empty_title),
      style = MaterialTheme.typography.headlineSmall,
      textAlign = TextAlign.Center,
    )
    Text(
      text = stringResource(R.string.favorites_empty_body),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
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

/**
 * A recipe that could not be shown: the id is not in the catalog (skipped, or removed since
 * the nav stack was saved), or the catalog itself could not be read. The wording holds for
 * both, and deliberately does not blame the catalog — reusing [CatalogError] here would tell
 * a reader the catalog failed to load when it may have loaded perfectly well.
 */
@Composable
internal fun RecipeUnavailable(modifier: Modifier = Modifier) {
  val announcement = stringResource(R.string.recipe_unavailable_announcement)
  StateMessage(
    title = stringResource(R.string.recipe_unavailable_title),
    body = stringResource(R.string.recipe_unavailable_body),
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

/**
 * REC-067: lays [content] out on one side of [fold], the hinge in window pixels, or across the full
 * width without one. [content] takes the modifier that places it.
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

@Composable
private fun StateMessage(title: String, body: String, modifier: Modifier = Modifier, isError: Boolean = false) {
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

@Preview(showBackground = true)
@Composable
private fun RecipeUnavailablePreview() {
  HomeBarTheme { RecipeUnavailable() }
}
