package com.homebar.drawing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.catalog.AssetCatalogSource
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.Garnish
import com.homebar.catalog.Glass
import com.homebar.catalog.Ice
import com.homebar.catalog.Look
import com.homebar.catalog.Shades
import com.homebar.catalog.shades
import com.homebar.theme.DarkNeutral
import com.homebar.theme.DrawingColor
import com.homebar.theme.DrawingColors
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.rgb

internal const val DRAWING_WIDTH = 120f
internal const val DRAWING_HEIGHT = 150f

/** How far above the drawing a leaf tip can reach, in grid units (DRW-011). */
internal const val DRAWING_HEADROOM = 5f

/** How far past the drawing's right side a garnish can reach, in grid units (DRW-011). */
internal const val DRAWING_SIDE_ROOM = 12f

/**
 * Puts any glass, any ice and any garnishes together, in the order to draw them. Nothing without [drawings]
 * (DRW-009).
 */
internal fun drinkElements(drawings: Drawings, glass: Glass, ice: Ice, garnish: List<Garnish>): List<DrawingElement> {
  val drawn = drawings.glass(glass) ?: return emptyList()
  val placed = drawn.placed(garnish)
  val cubes = drawn.ice[ice]
  return placed.behind +
    cubes?.above.orEmpty() +
    drawn.shapes +
    cubes?.inside.orEmpty() +
    placed.front
}

/**
 * A look's drink in its glass with its ice and garnishes. Decoration: assistive technology skips it, and the
 * words beside it say what the drink is. It lays out in the grid's 4 to 5 shape, and isn't clipped
 * to it: a leaf tip can pass the top by up to [DRAWING_HEADROOM] units and a slice the right side by up to
 * [DRAWING_SIDE_ROOM], so whoever places a drawing on a card or a header leaves that much room (DRW-011).
 */
@Composable
internal fun DrinkDrawing(look: Look, modifier: Modifier = Modifier) {
  val dark = LocalNeutralColors.current == DarkNeutral
  val drawings = sharedDrawings
  val elements =
    remember(drawings, look.glass, look.ice, look.garnish) {
      drinkElements(drawings, look.glass, look.ice, look.garnish)
    }
  val shades = look.shades
  Canvas(modifier.aspectRatio(DRAWING_WIDTH / DRAWING_HEIGHT)) {
    scale(size.width / DRAWING_WIDTH, pivot = Offset.Zero) {
      elements.forEach { element ->
        val color = color(element.paint, look, shades, dark)
        val width = element.strokeWidth
        if (width == null) {
          drawPath(element.path, color)
        } else {
          val cap = if (element.roundCaps) StrokeCap.Round else StrokeCap.Butt
          drawPath(element.path, color, style = Stroke(width, cap = cap))
        }
      }
    }
  }
}

private fun color(paint: Paint, look: Look, shades: Shades, dark: Boolean): Color {
  fun of(color: DrawingColor) = rgb(if (dark) color.dark else color.light)
  return when (paint) {
    Paint.Liquid -> rgb(look.color)
    Paint.Ice -> rgb(shades.ice)
    Paint.Stem -> rgb(shades.stem)
    Paint.Glass -> of(DrawingColors.glass(shades.dark.header))
    is Paint.Fixed -> of(paint.color)
  }
}

/** The colors `design/sheets/garnishes.html` draws each glass in. */
private val sheetColors =
  mapOf(
    Glass.COCKTAIL to 0xD2304A,
    Glass.MARTINI to 0x8CCBEA,
    Glass.ROCKS to 0xD9780F,
    Glass.HIGHBALL to 0x6CC58C,
    Glass.FLUTE to 0xE3B021,
    Glass.WINE to 0xA33A26,
    Glass.GOBLET to 0xD9BC8C,
    Glass.MUG to 0xC9601A,
    Glass.JULEP to 0x6CC58C,
    Glass.HURRICANE to 0xF08A2B,
    Glass.TIKI to 0xE8412C,
  )

/** A drink on its header shade, as the sheets show it: the light glass is white. */
@Composable
private fun PreviewDrink(look: Look) {
  val shades = look.shades
  val header = if (LocalNeutralColors.current == DarkNeutral) shades.dark.header else shades.light.header
  DrinkDrawing(look, Modifier.background(rgb(header), RoundedCornerShape(8.dp)).padding(6.dp).width(52.dp))
}

/** Every glass with no garnish and with each one a look can name, a row to a glass. */
@Composable
internal fun DrinkPairs() {
  Column(
    Modifier.background(MaterialTheme.colorScheme.background).padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Glass.entries.forEach { glass ->
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (listOf(emptyList<Garnish>()) + Garnish.entries.map(::listOf)).forEach { garnish ->
          PreviewDrink(Look(glass, garnish, sheetColors.getValue(glass)))
        }
      }
    }
  }
}

/** The shipped drinks by name. */
@Composable
internal fun ShippedDrinks() {
  val assets = LocalContext.current.assets
  val recipes =
    remember(assets) {
      (CatalogRepository(AssetCatalogSource(assets)).load() as? CatalogLoadResult.Loaded)?.recipes.orEmpty()
    }
  FlowRow(
    Modifier.background(MaterialTheme.colorScheme.background).padding(8.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    recipes.forEach { recipe ->
      Column(Modifier.width(80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PreviewDrink(recipe.look)
        Text(
          recipe.name,
          color = MaterialTheme.colorScheme.onBackground,
          style = MaterialTheme.typography.labelSmall,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

/** Every glass with each kind of ice, a row to a glass. */
@Composable
internal fun GlassIcePairs() {
  Column(
    Modifier.background(MaterialTheme.colorScheme.background).padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Glass.entries.forEach { glass ->
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Ice.entries.forEach { ice ->
          PreviewDrink(Look(glass, garnish = emptyList(), sheetColors.getValue(glass), ice))
        }
      }
    }
  }
}

@Preview
@Composable
private fun GlassIcePairsLightPreview() {
  HomeBarTheme(darkTheme = false) { GlassIcePairs() }
}

@Preview
@Composable
private fun GlassIcePairsDarkPreview() {
  HomeBarTheme(darkTheme = true) { GlassIcePairs() }
}

@Preview(widthDp = 1200)
@Composable
private fun DrinkPairsLightPreview() {
  HomeBarTheme(darkTheme = false) { DrinkPairs() }
}

@Preview(widthDp = 1200)
@Composable
private fun DrinkPairsDarkPreview() {
  HomeBarTheme(darkTheme = true) { DrinkPairs() }
}

@Preview(widthDp = 860)
@Composable
private fun ShippedDrinksLightPreview() {
  HomeBarTheme(darkTheme = false) { ShippedDrinks() }
}

@Preview(widthDp = 860)
@Composable
private fun ShippedDrinksDarkPreview() {
  HomeBarTheme(darkTheme = true) { ShippedDrinks() }
}
