package com.homebar.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.Look
import com.homebar.catalog.ShadeAppearance
import com.homebar.catalog.ShadeFixture
import com.homebar.catalog.ShadeFixture.string
import com.homebar.catalog.Shades
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier
import kotlin.math.pow

/** WCAG 2.x contrast between two opaque colors, from 1 to 21. */
private fun contrast(first: Color, second: Color): Double {
  fun channel(value: Float): Double = if (value <= 0.04045f) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
  fun luminance(color: Color): Double {
    require(color.alpha == 1f) { "contrast needs an opaque color, not $color" }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
  }
  val a = luminance(first)
  val b = luminance(second)
  return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
}

private class Appearance(
  val name: String,
  val neutral: NeutralColors,
  val warning: WarningColors,
  val scheme: ColorScheme,
  val materialDefault: ColorScheme,
)

private val appearances =
  listOf(
    Appearance("light", LightNeutral, LightWarning, LightAppColors, lightColorScheme()),
    Appearance("dark", DarkNeutral, DarkWarning, DarkAppColors, darkColorScheme()),
  )

/** Every color role, by name, so that a role Material adds later is picked up without an edit here. */
private fun ColorScheme.roles(): Map<String, Color> = ColorScheme::class.java.declaredFields
  .filter { it.type == java.lang.Long.TYPE && !Modifier.isStatic(it.modifiers) }
  .associate { field ->
    field.isAccessible = true
    field.name to Color(field.getLong(this).toULong())
  }

private fun tokens(neutral: NeutralColors, warning: WarningColors): Set<Color> = with(neutral) {
  setOf(page, panel, field, ink, quietInk, ring, placeholder.compositeOver(page), onInk) +
    setOf(warning.fill, warning.text, warning.mark)
}

class ContrastTest {

  @Test
  fun `the contrast function matches known pairs`() {
    assertEquals(21.0, contrast(Color.Black, Color.White), 0.001)
    assertEquals(21.0, contrast(Color.White, Color.Black), 0.001)
    assertEquals(1.0, contrast(Color.White, Color.White), 0.001)
    assertEquals(4.00, contrast(Color.Red, Color.White), 0.005)
    assertEquals(8.59, contrast(Color.Blue, Color.White), 0.005)
  }

  /** SHL-056: the pairs in contracts/design.md whose two sides are both neutral or warning. */
  @Test
  fun `neutral and warning pairs meet their contrast in light and dark`() {
    val failures =
      appearances.flatMap { appearance ->
        val neutral = appearance.neutral
        val warning = appearance.warning
        listOf(
          Triple("ink on page", neutral.ink to neutral.page, 4.5),
          Triple("ink on panel", neutral.ink to neutral.panel, 4.5),
          Triple("quietInk on page", neutral.quietInk to neutral.page, 4.5),
          Triple("quietInk on panel", neutral.quietInk to neutral.panel, 4.5),
          Triple("quietInk on field", neutral.quietInk to neutral.field, 4.5),
          Triple("onInk on ink", neutral.onInk to neutral.ink, 4.5),
          Triple("warning.text on warning.fill", warning.text to warning.fill, 4.5),
          Triple("warning.mark on warning.fill", warning.mark to warning.fill, 3.0),
          Triple("warning.mark on page", warning.mark to neutral.page, 4.5),
        ).mapNotNull { (pair, colors, needed) ->
          val ratio = contrast(colors.first, colors.second)
          "${appearance.name} $pair is $ratio, needs $needed".takeIf { ratio < needed }
        }
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  /** PAN-076: its table's pairs, for every shipped ingredient and the default color. */
  @Test
  fun `ingredient pairs meet their contrast in light and dark`() {
    val shipped = (FixtureLoader.loadShipped() as CatalogLoadResult.Loaded).ingredients.map { it.name to it.color }
    assertEquals(132, shipped.size)

    val failures =
      (shipped + ("default" to Look.DEFAULT.color)).flatMap { (ingredient, color) ->
        val shades = Shades.of(color)
        listOf(
          Triple("light", LightNeutral, shades.light),
          Triple("dark", DarkNeutral, shades.dark),
        ).flatMap { (appearance, neutral, shade) ->
          val owned = rgb(shade.header)
          val notOwned = rgb(shade.card)
          val suggestion = rgb(shade.card)
          val bare = bareInk(color, dark = appearance == "dark")
          listOf(
            Triple("name on owned", neutral.ink to owned, 4.5),
            Triple("name on notOwned", neutral.ink to notOwned, 4.5),
            Triple("category on owned", neutral.categoryText to owned, 4.5),
            Triple("category on notOwned", neutral.categoryText to notOwned, 4.5),
            Triple("ring on notOwned", neutral.ring to notOwned, 3.0),
            Triple("check on owned", neutral.ink to owned, 3.0),
            Triple("name on suggestion", neutral.ink to suggestion, 4.5),
            Triple("finishes on suggestion", neutral.controlInk to suggestion, 4.5),
            Triple("picture on shape", ingredientInk(color) to rgb(color), 3.0),
            Triple("bare picture on suggestion", bare to suggestion, 3.0),
          ).mapNotNull { (pair, sides, needed) ->
            val ratio = contrast(sides.first, sides.second)
            "$appearance $ingredient $pair is $ratio, needs $needed".takeIf { ratio < needed }
          }
        }
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  /** PAN-076: the picture is whichever of near-black and white stands out more. */
  @Test
  fun `the picture is near-black on a pale color and white on a dark one`() {
    assertEquals(rgb(0x17171B), ingredientInk(0xCFE3EC))
    assertEquals(Color.White, ingredientInk(0x2E1A12))
    assertEquals(rgb(0x17171B), ingredientInk(Look.DEFAULT.color))
  }

  /** PAN-076: the picture's color mixed 30% into the ingredient's. */
  @Test
  fun `the edge of a pale, a dark and a default ingredient`() {
    assertEquals(rgb(0x98A6AD), iconEdge(0xCFE3EC))
    assertEquals(rgb(0x6D5F59), iconEdge(0x2E1A12))
    assertEquals(rgb(0x7F7F83), iconEdge(Look.DEFAULT.color))
  }

  /** PAN-076, REC-076: with no shape, near-black in light and the `strong` shade in dark. */
  @Test
  fun `a bare picture is near-black in light and the strong shade in dark`() {
    assertEquals(rgb(0x17171B), bareInk(0x2E1A12, dark = false))
    assertEquals(rgb(Shades.of(0x2E1A12).dark.strong), bareInk(0x2E1A12, dark = true))
  }

  /**
   * SHL-056 for the colors a drink brings: every "drink" pair of 021's design contract, for every
   * shipped look and every color in the shades fixture.
   */
  @Test
  fun `drink pairs meet their contrast in light and dark`() {
    val shipped =
      (FixtureLoader.loadShipped() as CatalogLoadResult.Loaded).recipes.map { it.name to it.look.color }
    assertEquals(105, shipped.size)
    val fixture = ShadeFixture.cases.map { it.string("name") to ShadeFixture.rgb(it.string("color")) }

    val failures =
      (shipped + fixture).flatMap { (name, color) ->
        val shades = Shades.of(color)
        drinkFailures("light $name", shades.light, LightNeutral) +
          drinkFailures("dark $name", shades.dark, DarkNeutral)
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  private fun drinkFailures(name: String, drink: ShadeAppearance, neutral: NeutralColors): List<String> {
    val card = rgb(drink.card)
    val header = rgb(drink.header)
    val text = rgb(drink.text)
    val quiet = rgb(drink.quietText)
    val strong = rgb(drink.strong)
    return listOf(
      Triple("text on header", text to header, 4.5),
      Triple("text on card", text to card, 4.5),
      Triple("ink on card", neutral.ink to card, 4.5),
      Triple("quietText on header", quiet to header, 4.5),
      Triple("quietText on card", quiet to card, 4.5),
      Triple("strong on card", strong to card, 4.5),
      Triple("onInk on strong", neutral.onInk to strong, 4.5),
      Triple("strong outline on page", strong to neutral.page, 3.0),
      Triple("ink on header", neutral.ink to header, 4.5),
      Triple("quietInk on header", neutral.quietInk to header, 4.5),
      Triple("quietInk on card", neutral.quietInk to card, 4.5),
      Triple("strong check on header", strong to header, 3.0),
      Triple("ring on card", neutral.ring to card, 3.0),
    ).mapNotNull { (pair, colors, needed) ->
      val ratio = contrast(colors.first, colors.second)
      "$name $pair is $ratio, needs $needed".takeIf { ratio < needed }
    }
  }

  /** SHL-055: an unset role falls back to Material's purple. */
  @Test
  fun `every role of both schemes is one of the app's colors`() {
    val failures =
      appearances.flatMap { appearance ->
        val roles = appearance.scheme.roles()
        val defaults = appearance.materialDefault.roles()
        assertTrue("found only ${roles.keys}", roles.size >= 48)
        val own = tokens(appearance.neutral, appearance.warning)
        // Material keeps the fixed roles and the scrim the same in light and dark.
        val shared = tokens(LightNeutral, LightWarning)
        roles.mapNotNull { (role, color) ->
          val allowed = if ("Fixed" in role || role == "scrim") shared else own
          when {
            color !in allowed -> "${appearance.name} $role is $color, not an app color"
            color == defaults[role] && defaults[role] !in allowed -> "${appearance.name} $role is Material's"
            else -> null
          }
        }
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  /**
   * Material picks the content color of a container by its value, and several roles share one here, so
   * the first match has to be the right one.
   */
  @Test
  fun `each container color gets its own content color`() {
    appearances.forEach { appearance ->
      val neutral = appearance.neutral
      val warning = appearance.warning
      mapOf(
        neutral.page to neutral.ink,
        neutral.panel to neutral.ink,
        neutral.ink to neutral.onInk,
        neutral.placeholder.compositeOver(neutral.page) to neutral.ink,
        warning.fill to warning.text,
        warning.mark to neutral.onInk,
      ).forEach { (container, content) ->
        assertEquals("${appearance.name} $container", content, appearance.scheme.contentColorFor(container))
      }
    }
  }
}
