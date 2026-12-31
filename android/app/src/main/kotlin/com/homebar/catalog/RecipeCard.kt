package com.homebar.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.drawing.CARD_SCALLOP
import com.homebar.drawing.DrinkDrawing
import com.homebar.match.NearMiss
import com.homebar.theme.ACCESSIBILITY_FONT_SCALE
import com.homebar.theme.CardDescriptorStyle
import com.homebar.theme.CardLineStyle
import com.homebar.theme.CardMeasureWeight
import com.homebar.theme.CardNeedsStyle
import com.homebar.theme.CardTitleStyle
import com.homebar.theme.DarkNeutral
import com.homebar.theme.HeartSize
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.PlaceholderSize
import com.homebar.theme.RecipeCardSize
import com.homebar.theme.RecipeListSize
import com.homebar.theme.rgb
import com.homebar.ui.PlaceholderBar
import com.homebar.ui.PlaceholderCircle
import com.homebar.ui.PlaceholderShape
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import java.time.Instant

/** Marks a card's placeholder for a test. */
internal const val CARD_PLACEHOLDER_TAG = "card-placeholder"

/** Marks the drawing and its shape for a test. It adds nothing a screen reader stops on. */
internal const val CARD_DRAWING_TAG = "card-drawing"

/** REC-019: only a near-miss (one or two missing) names anything. */
@Composable
private fun needsText(nearMiss: NearMiss): String = when (nearMiss) {
  is NearMiss.One -> stringResource(R.string.match_needs_one, nearMiss.name)
  is NearMiss.Two -> stringResource(R.string.match_needs_two, nearMiss.first, nearMiss.second)
}

/**
 * One drink, in its own shades (REC-074), with its drawing until the text is at an accessibility size
 * (REC-077). Nothing here depends on whether it can be made, except the near-miss text (REC-075).
 *
 * REC-021: nothing fixes a height or caps lines, so every line wraps and the card grows with the text.
 * Do not add `maxLines` or a fixed height to card content.
 */
@Composable
internal fun RecipeCard(
  recipe: Recipe,
  ingredientNames: Map<String, String>,
  unit: DisplayUnit,
  nearMiss: NearMiss?,
  isFavorite: Boolean,
  isSelected: Boolean,
  onFavorite: () -> Unit,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val smallest = MeasureFormatter.base(recipe.ingredients)
  val lines =
    recipe.ingredients.map {
      it.displayText(ingredientNames, unit, smallest) to MeasureFormatter.text(it, unit, smallest)
    }
  val spokenLines = recipe.ingredients.map { it.spokenText(ingredientNames, unit, smallest) }
  val locale = LocalConfiguration.current.locales[0]
  val base =
    stringResource(
      R.string.catalog_card_description,
      recipe.name,
      recipe.descriptor,
      spokenList(spokenLines, locale),
    )
  val needs = nearMiss?.let { needsText(it) }
  val description = if (needs != null) "$base $needs." else base

  val neutral = LocalNeutralColors.current
  val drink = if (neutral == DarkNeutral) recipe.look.shades.dark else recipe.look.shades.light
  val text = rgb(drink.text)
  val strong = rgb(drink.strong)
  val largeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE

  // The heart and the drawing are siblings drawn over the card, never children: the card replaces its
  // descendants' semantics, which would hide a button inside it from TalkBack.
  CardFrame(
    modifier = modifier,
    largeText = largeText,
    art = { CardArt(recipe.look, it.testTag(CARD_DRAWING_TAG)) },
    heart = {
      // REC-088
      FavoriteButton(
        isFavorite = isFavorite,
        label =
        stringResource(
          if (isFavorite) R.string.favorite_row_remove else R.string.favorite_row_add,
          recipe.name,
        ),
        outline = text,
        filled = strong,
        onClick = onFavorite,
        modifier = it,
      )
    },
  ) {
    // clearAndSetSemantics drops the click action Card's `onClick` would contribute, so the
    // button role and action are re-declared on the one merged node TalkBack sees.
    Card(
      onClick = onClick,
      shape = RoundedCornerShape(RecipeCardSize.Corner),
      colors = CardDefaults.cardColors(containerColor = rgb(drink.card), contentColor = text),
      // Drawn inside the card's bounds, so marking it moves nothing.
      border = if (isSelected) BorderStroke(RecipeCardSize.SelectedOutline, strong) else null,
      modifier =
      Modifier.fillMaxWidth().clearAndSetSemantics {
        contentDescription = description
        role = Role.Button
        // Only on the marked card, so the others are not each read as "not selected".
        if (isSelected) selected = true
        onClick {
          onClick()
          true
        }
      },
    ) {
      CardWords(
        largeText = largeText,
        name = { Text(recipe.name, style = CardTitleStyle, modifier = it) },
        descriptor = {
          Text(recipe.descriptor, style = CardDescriptorStyle, color = rgb(drink.quietText), modifier = it)
        },
        needs = needs?.let { words -> { Text(words, style = CardNeedsStyle, color = strong, modifier = it) } },
      ) {
        lines.forEach { (line, measure) -> IngredientLine(line, measure) }
      }
    }
  }
}

/** The card with its drawing over its start and its heart over its top end. */
@Composable
private fun CardFrame(
  largeText: Boolean,
  modifier: Modifier,
  art: @Composable (Modifier) -> Unit,
  heart: @Composable (Modifier) -> Unit,
  card: @Composable () -> Unit,
) {
  // The heart's 48 dp target is centred on the name's first line, whatever the font scale.
  val nameLine = with(LocalDensity.current) { CardTitleStyle.lineHeight.toDp() }
  val heartTop = (RecipeCardSize.Inset + nameLine / 2 - HeartSize.Target / 2).coerceAtLeast(0.dp)
  Box(modifier = modifier.fillMaxWidth()) {
    card()
    if (!largeText) {
      Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterStart) {
        art(Modifier.padding(start = RecipeCardSize.ArtStart))
      }
    }
    heart(
      Modifier
        .align(Alignment.TopEnd)
        .padding(top = heartTop, end = HeartSize.CenterEnd - HeartSize.Target / 2),
    )
  }
}

/** Where a card's words go, beside the drawing's room. */
@Composable
private fun CardWords(
  largeText: Boolean,
  name: @Composable (Modifier) -> Unit,
  descriptor: @Composable (Modifier) -> Unit,
  needs: (@Composable (Modifier) -> Unit)?,
  lines: @Composable () -> Unit,
) {
  Column(
    modifier =
    Modifier
      // Room for the drawing, and above it for a leaf tip (021 A26), in a card with little to say.
      .heightIn(min = if (largeText) 0.dp else RecipeCardSize.Art + RecipeCardSize.Inset * 2)
      .padding(
        start = if (largeText) RecipeCardSize.Inset else RecipeCardSize.TextStart,
        end = RecipeCardSize.Inset,
        top = RecipeCardSize.Inset,
        bottom = RecipeCardSize.Inset,
      ),
  ) {
    name(Modifier.padding(end = RecipeCardSize.NameEnd))
    descriptor(Modifier.padding(top = RecipeCardSize.DescriptorTop))
    needs?.invoke(Modifier.padding(top = RecipeCardSize.NeedsTop))
    Column(
      modifier = Modifier.padding(top = RecipeCardSize.LinesTop),
      verticalArrangement = Arrangement.spacedBy(if (largeText) RecipeCardSize.LargeTextLineGap else 0.dp),
    ) {
      lines()
    }
  }
}

/** A card's shape while the list loads (REC-087): the same frame, with a bar for each line. */
@Composable
internal fun RecipeCardPlaceholder(modifier: Modifier = Modifier) {
  val largeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
  CardFrame(
    largeText = largeText,
    modifier = modifier,
    art = { PlaceholderShape(CARD_SCALLOP, RecipeCardSize.Art, it) },
    heart = {
      Box(it.size(HeartSize.Target), contentAlignment = Alignment.Center) { PlaceholderCircle(PlaceholderSize.Heart) }
    },
  ) {
    Card(
      shape = RoundedCornerShape(RecipeCardSize.Corner),
      colors = CardDefaults.cardColors(containerColor = LocalNeutralColors.current.panel),
      modifier = Modifier.fillMaxWidth(),
    ) {
      CardWords(
        largeText = largeText,
        name = { PlaceholderBar(CardTitleStyle, PlaceholderSize.CardName, it) },
        descriptor = {
          Column(it) {
            PlaceholderSize.CardDescriptor.forEach { width -> PlaceholderBar(CardDescriptorStyle, width) }
          }
        },
        needs = null,
      ) {
        PlaceholderSize.CardLines.forEach { width -> PlaceholderBar(CardLineStyle, width) }
      }
    }
  }
}

/** The line with its amount, which it starts with, in bold. */
@Composable
private fun IngredientLine(line: String, measure: String?) {
  Text(
    text =
    buildAnnotatedString {
      val amount = measure?.takeIf { line.startsWith(it) }.orEmpty()
      withStyle(SpanStyle(fontWeight = CardMeasureWeight)) { append(amount) }
      append(line.removePrefix(amount))
    },
    style = CardLineStyle,
  )
}

/** The drawing on its scalloped shape, in the header shade. Decoration: assistive technology skips it. */
@Composable
private fun CardArt(look: Look, modifier: Modifier = Modifier) {
  val dark = LocalNeutralColors.current == DarkNeutral
  val fill = rgb(if (dark) look.shades.dark.header else look.shades.light.header)
  val scallop = remember { PathParser().parsePathString(CARD_SCALLOP).toPath() }
  Box(modifier.size(RecipeCardSize.Art), contentAlignment = Alignment.Center) {
    Canvas(Modifier.matchParentSize()) {
      scale(size.minDimension / SCALLOP_BOX, pivot = Offset.Zero) { drawPath(scallop, fill) }
    }
    DrinkDrawing(look, Modifier.width(RecipeCardSize.Drawing))
  }
}

private const val SCALLOP_BOX = 100f

@Composable
private fun CardStates() {
  val recipe =
    Recipe(
      id = "1",
      name = "Negroni",
      descriptor = "Equal parts, stirred, bitter and unbothered.",
      source = null,
      ingredients =
      listOf(
        RecipeIngredientLine("gin", 120, LineUnit.ML, null),
        RecipeIngredientLine("orange", null, null, "slice"),
      ),
      steps = emptyList(),
      updatedAt = Instant.EPOCH,
      deletedAt = null,
      ownerId = null,
      look = Look(Glass.ROCKS, listOf(Garnish(GarnishShape.SLICE, Fruit.ORANGE)), 0xE8412C),
    )
  val names = mapOf("gin" to "Gin", "orange" to "Orange")
  Column(
    Modifier.background(MaterialTheme.colorScheme.background).padding(RecipeListSize.ScreenEdge),
    verticalArrangement = Arrangement.spacedBy(RecipeListSize.Gap),
  ) {
    RecipeCard(recipe, names, DisplayUnit.OZ, null, isFavorite = false, isSelected = false, onFavorite = {}) {}
    RecipeCard(recipe, names, DisplayUnit.OZ, null, isFavorite = true, isSelected = false, onFavorite = {}) {}
    RecipeCard(
      recipe,
      names,
      DisplayUnit.OZ,
      NearMiss.One("Gin"),
      isFavorite = false,
      isSelected = true,
      onFavorite = {},
    ) {}
  }
}

@Preview(widthDp = 411)
@Composable
private fun RecipeCardLightPreview() {
  HomeBarTheme(darkTheme = false) { CardStates() }
}

@Preview(widthDp = 411)
@Composable
private fun RecipeCardDarkPreview() {
  HomeBarTheme(darkTheme = true) { CardStates() }
}

@Preview(widthDp = 411, fontScale = 2f)
@Composable
private fun RecipeCardLargeTextLightPreview() {
  HomeBarTheme(darkTheme = false) { CardStates() }
}

@Preview(widthDp = 411, fontScale = 2f)
@Composable
private fun RecipeCardLargeTextDarkPreview() {
  HomeBarTheme(darkTheme = true) { CardStates() }
}
