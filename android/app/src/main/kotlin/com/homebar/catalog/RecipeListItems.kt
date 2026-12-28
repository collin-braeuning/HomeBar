package com.homebar.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.homebar.R
import com.homebar.drawing.CategoryIcon
import com.homebar.ingredients.IngredientCategory
import com.homebar.theme.ACCESSIBILITY_FONT_SCALE
import com.homebar.theme.DarkNeutral
import com.homebar.theme.DarkWarning
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LightWarning
import com.homebar.theme.LocalIngredientColors
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.NoticeSize
import com.homebar.theme.NoticeStyle
import com.homebar.theme.RecipeListSize
import com.homebar.theme.SuggestionNameStyle
import com.homebar.theme.SuggestionNoteStyle
import com.homebar.theme.SuggestionSize

/** An ingredient worth buying next, with what the list says about it. */
internal data class BuySuggestion(val name: String, val category: IngredientCategory, val readyUnlocks: Int)

/**
 * The buy suggestions as one group (REC-076): side by side, or stacked at an accessibility text size
 * (REC-077). The caller hides them when the engine has none (REC-011).
 */
@Composable
internal fun BuySuggestions(suggestions: List<BuySuggestion>, modifier: Modifier = Modifier) {
  if (LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SuggestionSize.Gap)) {
      suggestions.forEachIndexed { index, suggestion ->
        val top = corner(index == 0)
        val bottom = corner(index == suggestions.lastIndex)
        StackedSuggestion(suggestion, RoundedCornerShape(top, top, bottom, bottom))
      }
    }
  } else {
    // All as tall as the tallest, when a name wraps.
    Row(
      modifier.fillMaxWidth().height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(SuggestionSize.Gap),
    ) {
      suggestions.forEachIndexed { index, suggestion ->
        val start = corner(index == 0)
        val end = corner(index == suggestions.lastIndex)
        SideSuggestion(suggestion, RoundedCornerShape(start, end, end, start), Modifier.weight(1f).fillMaxHeight())
      }
    }
  }
}

private fun corner(outer: Boolean) = if (outer) SuggestionSize.OuterCorner else SuggestionSize.InnerCorner

@Composable
private fun SideSuggestion(suggestion: BuySuggestion, shape: Shape, modifier: Modifier = Modifier) {
  Column(
    modifier =
    modifier
      .suggestionSurface(suggestion.category, shape)
      .heightIn(min = SuggestionSize.Height)
      .padding(
        start = SuggestionSize.Inset,
        top = SuggestionSize.Inset,
        end = SuggestionSize.InsetEnd,
        bottom = SuggestionSize.Inset,
      ),
    verticalArrangement = Arrangement.spacedBy(SuggestionSize.ContentGap, Alignment.CenterVertically),
  ) {
    CategoryIcon(suggestion.category, Modifier.size(SuggestionSize.Icon))
    SuggestionWords(suggestion)
  }
}

@Composable
private fun StackedSuggestion(suggestion: BuySuggestion, shape: Shape) {
  Row(
    modifier =
    Modifier
      .fillMaxWidth()
      .suggestionSurface(suggestion.category, shape)
      .padding(horizontal = SuggestionSize.StackedInset, vertical = SuggestionSize.Inset),
    horizontalArrangement = Arrangement.spacedBy(SuggestionSize.StackedContentGap),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CategoryIcon(suggestion.category, Modifier.size(SuggestionSize.Icon))
    SuggestionWords(suggestion)
  }
}

/** The category's fill, and one element for a screen reader. */
@Composable
private fun Modifier.suggestionSurface(category: IngredientCategory, shape: Shape): Modifier =
  background(LocalIngredientColors.current.getValue(category).suggestion, shape)
    .semantics(mergeDescendants = true) {}

@Composable
private fun SuggestionWords(suggestion: BuySuggestion) {
  val neutral = LocalNeutralColors.current
  val finishes =
    if (suggestion.readyUnlocks == 1) {
      stringResource(R.string.match_finishes_one)
    } else {
      stringResource(R.string.match_finishes_many, suggestion.readyUnlocks)
    }
  Column {
    Text(suggestion.name, style = SuggestionNameStyle, color = neutral.ink)
    Text(finishes, style = SuggestionNoteStyle, color = neutral.controlInk)
  }
}

/** REC-012: the hint to mark ingredients. */
@Composable
internal fun PantryHint(modifier: Modifier = Modifier) {
  val neutral = LocalNeutralColors.current
  Notice(
    text = stringResource(R.string.match_empty_pantry_note),
    icon = Icons.AutoMirrored.Filled.List,
    fill = neutral.panel,
    textColor = neutral.ink,
    iconColor = neutral.ink,
    modifier = modifier,
  )
}

/**
 * REC-013, REC-014: the owned set could not be read. The list stays usable: ungrouped if nothing was ever read,
 * otherwise with the last groups, which are then [stale].
 */
@Composable
internal fun PantryNotice(stale: Boolean, modifier: Modifier = Modifier) {
  val announcement =
    stringResource(
      if (stale) {
        R.string.match_pantry_stale_announcement
      } else {
        R.string.match_pantry_unreadable_announcement
      },
    )
  val warning = if (LocalNeutralColors.current == DarkNeutral) DarkWarning else LightWarning
  Notice(
    text = stringResource(if (stale) R.string.match_pantry_stale else R.string.match_pantry_unreadable),
    icon = Icons.Filled.Warning,
    fill = warning.fill,
    textColor = warning.text,
    iconColor = warning.mark,
    modifier =
    modifier.semantics(mergeDescendants = true) {
      contentDescription = announcement
      liveRegion = LiveRegionMode.Assertive
    },
  )
}

/** A mark and its words on a panel. The mark is decoration: the words say it all. */
@Composable
private fun Notice(
  text: String,
  icon: ImageVector,
  fill: Color,
  textColor: Color,
  iconColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
    modifier
      .fillMaxWidth()
      .background(fill, RoundedCornerShape(NoticeSize.Corner))
      .heightIn(min = NoticeSize.MinHeight)
      .padding(horizontal = NoticeSize.Inset, vertical = NoticeSize.InsetVertical),
    horizontalArrangement = Arrangement.spacedBy(NoticeSize.Gap),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.size(NoticeSize.Mark), contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = null, Modifier.size(NoticeSize.Icon), tint = iconColor)
    }
    Text(text, style = NoticeStyle, color = textColor)
  }
}

@Composable
private fun ListItemStates() {
  val suggestions =
    listOf(
      BuySuggestion("Lemon juice", IngredientCategory.JUICE, 1),
      BuySuggestion("White rum", IngredientCategory.SPIRIT, 2),
      BuySuggestion("Soda water", IngredientCategory.MIXER, 1),
    )
  Column(
    Modifier.background(MaterialTheme.colorScheme.background).padding(RecipeListSize.ScreenEdge),
    verticalArrangement = Arrangement.spacedBy(RecipeListSize.Gap),
  ) {
    BuySuggestions(suggestions)
    BuySuggestions(suggestions.take(1))
    PantryHint()
    PantryNotice(stale = false)
    PantryNotice(stale = true)
  }
}

@Preview(widthDp = 411)
@Composable
private fun ListItemsLightPreview() {
  HomeBarTheme(darkTheme = false) { ListItemStates() }
}

@Preview(widthDp = 411)
@Composable
private fun ListItemsDarkPreview() {
  HomeBarTheme(darkTheme = true) { ListItemStates() }
}

@Preview(widthDp = 411, fontScale = 2f)
@Composable
private fun ListItemsLargeTextLightPreview() {
  HomeBarTheme(darkTheme = false) { ListItemStates() }
}

@Preview(widthDp = 411, fontScale = 2f)
@Composable
private fun ListItemsLargeTextDarkPreview() {
  HomeBarTheme(darkTheme = true) { ListItemStates() }
}
