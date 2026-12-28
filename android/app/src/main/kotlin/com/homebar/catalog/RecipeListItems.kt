package com.homebar.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.unit.Dp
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
import com.homebar.theme.SuggestionRowNameStyle
import com.homebar.theme.SuggestionRowNoteStyle
import com.homebar.theme.SuggestionSize

/** An ingredient worth buying next, with what the list says about it. */
internal data class BuySuggestion(val name: String, val category: IngredientCategory, val readyUnlocks: Int)

/**
 * The buy suggestions as one group (REC-076): side by side where the list is wide enough, compact rows
 * where it isn't, and taller rows at an accessibility text size (REC-077). The width decides, not the
 * number of panes. The caller hides them when the engine has none (REC-011).
 */
@Composable
internal fun BuySuggestions(suggestions: List<BuySuggestion>, modifier: Modifier = Modifier) {
  val largeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
  BoxWithConstraints(modifier.fillMaxWidth()) {
    when {
      largeText ->
        Stacked(suggestions, SuggestionSize.OuterCorner, SuggestionSize.InnerCorner, SuggestionSize.Gap) { it, shape ->
          StackedSuggestion(it, shape)
        }

      maxWidth < SuggestionSize.SideBySideMinWidth ->
        Stacked(
          suggestions,
          SuggestionSize.RowOuterCorner,
          SuggestionSize.RowInnerCorner,
          SuggestionSize.RowGap,
        ) { it, shape -> RowSuggestion(it, shape) }

      else -> SideBySide(suggestions)
    }
  }
}

private const val SIDE_BY_SIDE = 3

@Composable
private fun SideBySide(suggestions: List<BuySuggestion>) {
  // All as tall as the tallest, when a name wraps.
  Row(
    Modifier.fillMaxWidth().height(IntrinsicSize.Max),
    horizontalArrangement = Arrangement.spacedBy(SuggestionSize.Gap),
  ) {
    suggestions.forEachIndexed { index, suggestion ->
      val start = if (index == 0) SuggestionSize.OuterCorner else SuggestionSize.InnerCorner
      val end = if (index == suggestions.lastIndex) SuggestionSize.OuterCorner else SuggestionSize.InnerCorner
      SideSuggestion(suggestion, RoundedCornerShape(start, end, end, start), Modifier.weight(1f).fillMaxHeight())
    }
    // One or two keep a third of the width each, and the rest of the line stays empty (REC-076).
    repeat(SIDE_BY_SIDE - suggestions.size) { Spacer(Modifier.weight(1f)) }
  }
}

/** One under another, rounded on the outside of the group and tighter between two of them. */
@Composable
private fun Stacked(
  suggestions: List<BuySuggestion>,
  outer: Dp,
  inner: Dp,
  gap: Dp,
  row: @Composable (BuySuggestion, Shape) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(gap)) {
    suggestions.forEachIndexed { index, suggestion ->
      val top = if (index == 0) outer else inner
      val bottom = if (index == suggestions.lastIndex) outer else inner
      row(suggestion, RoundedCornerShape(top, top, bottom, bottom))
    }
  }
}

/** The icon and name at the start, what it finishes at the end. A long name wraps. */
@Composable
private fun RowSuggestion(suggestion: BuySuggestion, shape: Shape) {
  val neutral = LocalNeutralColors.current
  Row(
    modifier =
    Modifier
      .fillMaxWidth()
      .suggestionSurface(suggestion.category, shape)
      .heightIn(min = SuggestionSize.RowMinHeight)
      .padding(horizontal = SuggestionSize.RowInset, vertical = SuggestionSize.RowInsetVertical),
    horizontalArrangement = Arrangement.spacedBy(SuggestionSize.RowContentGap),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CategoryIcon(
      suggestion.category,
      Modifier.size(SuggestionSize.RowIcon),
      bareOn = LocalIngredientColors.current.getValue(suggestion.category).suggestion,
    )
    Text(suggestion.name, style = SuggestionRowNameStyle, color = neutral.ink, modifier = Modifier.weight(1f))
    Text(finishesText(suggestion.readyUnlocks), style = SuggestionRowNoteStyle, color = neutral.controlInk)
  }
}

@Composable
private fun finishesText(readyUnlocks: Int): String = if (readyUnlocks == 1) {
  stringResource(R.string.match_finishes_one)
} else {
  stringResource(R.string.match_finishes_many, readyUnlocks)
}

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
  Column {
    Text(suggestion.name, style = SuggestionNameStyle, color = neutral.ink)
    Text(finishesText(suggestion.readyUnlocks), style = SuggestionNoteStyle, color = neutral.controlInk)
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

@Preview(widthDp = 360)
@Composable
private fun ListItemsNarrowPreview() {
  HomeBarTheme(darkTheme = false) { ListItemStates() }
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
