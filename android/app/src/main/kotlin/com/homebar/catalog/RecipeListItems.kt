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
import com.homebar.drawing.CATEGORY_SCALLOP
import com.homebar.drawing.CategoryIcon
import com.homebar.ingredients.IngredientCategory
import com.homebar.theme.ACCESSIBILITY_FONT_SCALE
import com.homebar.theme.DarkNeutral
import com.homebar.theme.DarkWarning
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LightWarning
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.NoticeSize
import com.homebar.theme.NoticeStyle
import com.homebar.theme.PlaceholderSize
import com.homebar.theme.RecipeListSize
import com.homebar.theme.SuggestionNameStyle
import com.homebar.theme.SuggestionNoteStyle
import com.homebar.theme.SuggestionRowNameStyle
import com.homebar.theme.SuggestionRowNoteStyle
import com.homebar.theme.SuggestionSize
import com.homebar.theme.ingredientShades
import com.homebar.theme.rgb
import com.homebar.ui.PlaceholderBar
import com.homebar.ui.PlaceholderCircle
import com.homebar.ui.PlaceholderShape

/** An ingredient worth buying next, with what the list says about it. */
internal data class BuySuggestion(
  val name: String,
  val category: IngredientCategory,
  /** The ingredient's own color, `0xRRGGBB` (REC-076). */
  val color: Int,
  val readyUnlocks: Int,
)

/**
 * The buy suggestions as one group (REC-076): side by side where the list is wide enough, compact rows
 * where it isn't, and taller rows at an accessibility text size (REC-077). The width decides, not the
 * number of panes. The caller hides them when the engine has none (REC-011).
 */
@Composable
internal fun BuySuggestions(suggestions: List<BuySuggestion>, modifier: Modifier = Modifier) {
  SuggestionGroup(
    suggestions,
    stacked = { it, shape -> StackedSuggestion(it, shape) },
    row = { it, shape -> RowSuggestion(it, shape) },
    side = { it, shape, placed -> SideSuggestion(it, shape, placed) },
    modifier = modifier,
  )
}

/** The buy suggestions' placeholders (REC-087), laid out as three suggestions would be. */
@Composable
internal fun BuySuggestionsPlaceholder(modifier: Modifier = Modifier) {
  val fill = LocalNeutralColors.current.panel
  SuggestionGroup(
    List(SIDE_BY_SIDE) { it },
    stacked = { _, shape ->
      StackedSuggestionFrame(
        Modifier.background(fill, shape),
        icon = { PlaceholderShape(CATEGORY_SCALLOP, SuggestionSize.Icon) },
      ) { SuggestionPlaceholderWords() }
    },
    row = { _, shape ->
      RowSuggestionFrame(
        Modifier.background(fill, shape),
        icon = { PlaceholderCircle(SuggestionSize.RowIcon) },
        name = { PlaceholderBar(SuggestionRowNameStyle, PlaceholderSize.SuggestionRowName, it) },
        note = { PlaceholderBar(SuggestionRowNoteStyle, PlaceholderSize.SuggestionNote) },
      )
    },
    side = { _, shape, placed ->
      SideSuggestionFrame(
        placed.background(fill, shape),
        icon = { PlaceholderShape(CATEGORY_SCALLOP, SuggestionSize.Icon) },
      ) { SuggestionPlaceholderWords() }
    },
    modifier = modifier,
  )
}

@Composable
private fun SuggestionPlaceholderWords() {
  Column {
    PlaceholderBar(SuggestionNameStyle, PlaceholderSize.SuggestionName)
    PlaceholderBar(SuggestionNoteStyle, PlaceholderSize.SuggestionNote)
  }
}

/** Side by side, rows or taller rows, by the width and the text size. */
@Composable
private fun <T> SuggestionGroup(
  items: List<T>,
  stacked: @Composable (T, Shape) -> Unit,
  row: @Composable (T, Shape) -> Unit,
  side: @Composable (T, Shape, Modifier) -> Unit,
  modifier: Modifier = Modifier,
) {
  val largeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
  BoxWithConstraints(modifier.fillMaxWidth()) {
    when {
      largeText ->
        Stacked(items, SuggestionSize.OuterCorner, SuggestionSize.InnerCorner, SuggestionSize.Gap, stacked)

      maxWidth < SuggestionSize.SideBySideMinWidth ->
        Stacked(items, SuggestionSize.RowOuterCorner, SuggestionSize.RowInnerCorner, SuggestionSize.RowGap, row)

      else -> SideBySide(items, side)
    }
  }
}

private const val SIDE_BY_SIDE = 3

@Composable
private fun <T> SideBySide(items: List<T>, side: @Composable (T, Shape, Modifier) -> Unit) {
  // All as tall as the tallest, when a name wraps.
  Row(
    Modifier.fillMaxWidth().height(IntrinsicSize.Max),
    horizontalArrangement = Arrangement.spacedBy(SuggestionSize.Gap),
  ) {
    items.forEachIndexed { index, item ->
      val start = if (index == 0) SuggestionSize.OuterCorner else SuggestionSize.InnerCorner
      val end = if (index == items.lastIndex) SuggestionSize.OuterCorner else SuggestionSize.InnerCorner
      side(item, RoundedCornerShape(start, end, end, start), Modifier.weight(1f).fillMaxHeight())
    }
    // One or two keep a third of the width each, and the rest of the line stays empty (REC-076).
    repeat(SIDE_BY_SIDE - items.size) { Spacer(Modifier.weight(1f)) }
  }
}

/** One under another, rounded on the outside of the group and tighter between two of them. */
@Composable
private fun <T> Stacked(items: List<T>, outer: Dp, inner: Dp, gap: Dp, row: @Composable (T, Shape) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(gap)) {
    items.forEachIndexed { index, item ->
      val top = if (index == 0) outer else inner
      val bottom = if (index == items.lastIndex) outer else inner
      row(item, RoundedCornerShape(top, top, bottom, bottom))
    }
  }
}

/** The icon and name at the start, what it finishes at the end. A long name wraps. */
@Composable
private fun RowSuggestion(suggestion: BuySuggestion, shape: Shape) {
  val neutral = LocalNeutralColors.current
  val fill = rgb(ingredientShades(suggestion.color).card)
  RowSuggestionFrame(
    Modifier.suggestionSurface(suggestion.color, shape),
    icon = {
      CategoryIcon(suggestion.category, suggestion.color, Modifier.size(SuggestionSize.RowIcon), bareOn = fill)
    },
    name = { Text(suggestion.name, style = SuggestionRowNameStyle, color = neutral.ink, modifier = it) },
    note = {
      Text(finishesText(suggestion.readyUnlocks), style = SuggestionRowNoteStyle, color = neutral.controlInk)
    },
  )
}

@Composable
private fun RowSuggestionFrame(
  surface: Modifier,
  icon: @Composable () -> Unit,
  name: @Composable (Modifier) -> Unit,
  note: @Composable () -> Unit,
) {
  Row(
    modifier =
    Modifier
      .fillMaxWidth()
      .then(surface)
      .heightIn(min = SuggestionSize.RowMinHeight)
      .padding(horizontal = SuggestionSize.RowInset, vertical = SuggestionSize.RowInsetVertical),
    horizontalArrangement = Arrangement.spacedBy(SuggestionSize.RowContentGap),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    icon()
    Box(Modifier.weight(1f)) { name(Modifier) }
    note()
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
  SideSuggestionFrame(
    modifier.suggestionSurface(suggestion.color, shape),
    icon = { CategoryIcon(suggestion.category, suggestion.color, Modifier.size(SuggestionSize.Icon)) },
  ) { SuggestionWords(suggestion) }
}

@Composable
private fun SideSuggestionFrame(modifier: Modifier, icon: @Composable () -> Unit, words: @Composable () -> Unit) {
  Column(
    modifier =
    modifier
      .heightIn(min = SuggestionSize.Height)
      .padding(
        start = SuggestionSize.Inset,
        top = SuggestionSize.Inset,
        end = SuggestionSize.InsetEnd,
        bottom = SuggestionSize.Inset,
      ),
    verticalArrangement = Arrangement.spacedBy(SuggestionSize.ContentGap, Alignment.CenterVertically),
  ) {
    icon()
    words()
  }
}

@Composable
private fun StackedSuggestion(suggestion: BuySuggestion, shape: Shape) {
  StackedSuggestionFrame(
    Modifier.suggestionSurface(suggestion.color, shape),
    icon = { CategoryIcon(suggestion.category, suggestion.color, Modifier.size(SuggestionSize.Icon)) },
  ) { SuggestionWords(suggestion) }
}

@Composable
private fun StackedSuggestionFrame(surface: Modifier, icon: @Composable () -> Unit, words: @Composable () -> Unit) {
  Row(
    modifier =
    Modifier
      .fillMaxWidth()
      .then(surface)
      .padding(horizontal = SuggestionSize.StackedInset, vertical = SuggestionSize.Inset),
    horizontalArrangement = Arrangement.spacedBy(SuggestionSize.StackedContentGap),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    icon()
    words()
  }
}

/** The `card` shade of the ingredient's color, and one element for a screen reader. */
@Composable
private fun Modifier.suggestionSurface(color: Int, shape: Shape): Modifier =
  background(rgb(ingredientShades(color).card), shape)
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
      BuySuggestion("Lemon juice", IngredientCategory.JUICE, 0xF7E36B, 1),
      BuySuggestion("White rum", IngredientCategory.SPIRIT, 0xCFE3EC, 2),
      BuySuggestion("Soda water", IngredientCategory.MIXER, 0xCFE3EC, 1),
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
