package com.homebar.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.homebar.catalog.BuySuggestion
import com.homebar.catalog.BuySuggestions
import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeFilter
import com.homebar.ingredients.IngredientCategory
import com.homebar.theme.HomeBarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The recipe list's title bar, and where its buy suggestions sit (REC-076, REC-077). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class RecipeListBarTest {

  @get:Rule val compose = createComposeRule()

  private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

  private fun show(width: Dp, fontScale: Float, content: @androidx.compose.runtime.Composable () -> Unit) {
    compose.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        HomeBarTheme { Box(Modifier.requiredWidth(width)) { content() } }
      }
    }
  }

  private val suggestions =
    listOf(
      BuySuggestion("Gin", IngredientCategory.SPIRIT, 0x45C1DE, 2),
      BuySuggestion("Soda water", IngredientCategory.MIXER, 0x5CC0FA, 1),
    )

  private fun bounds(name: String) = compose.onNode(hasText(name)).getUnclippedBoundsInRoot()

  @Test
  fun `suggestions sit side by side from 340 dp of width`() {
    show(340.dp, 1f) { BuySuggestions(suggestions) }
    assertEquals(bounds("Gin").top, bounds("Soda water").top)
  }

  @Test
  fun `one tile keeps a third of the width`() = assertThirds(1)

  @Test
  fun `two tiles keep a third of the width each`() = assertThirds(2)

  @Test
  fun `three tiles share the width`() = assertThirds(3)

  private fun assertThirds(count: Int) {
    val three = suggestions + BuySuggestion("Lime juice", IngredientCategory.JUICE, 0x9BC53D, 1)
    show(340.dp, 1f) { BuySuggestions(three.take(count)) }
    // Two 4 dp gaps, however many tiles there are (REC-076).
    val third = (340.dp - 8.dp) / 3
    three.take(count).forEachIndexed { index, suggestion ->
      val tile = bounds(suggestion.name)
      assertEquals(third.value, (tile.right - tile.left).value, 1f)
      assertEquals(((third + 4.dp) * index).value, (tile.left - bounds("Gin").left).value, 1f)
    }
  }

  @Test
  fun `under 340 dp they stack as compact rows`() {
    show(339.dp, 1f) { BuySuggestions(suggestions) }
    val first = bounds("Gin")
    assertTrue(bounds("Soda water").top >= first.bottom)
    // One line each: the name, then what it finishes at the end.
    assertTrue("${first.bottom - first.top}", first.bottom - first.top < 56.dp)
  }

  @Test
  fun `at a large font scale they stack however wide the list is`() {
    show(600.dp, 1.5f) { BuySuggestions(suggestions) }
    val first = bounds("Gin")
    assertTrue(bounds("Soda water").top >= first.bottom)
    // Two lines: the name over what it finishes.
    assertTrue("${first.bottom - first.top}", first.bottom - first.top >= 56.dp)
  }

  @Test
  fun `the title is a heading, and it and the Filter button stay whole`() {
    val width = 320.dp
    show(width, 2f) {
      Catalog(
        CatalogScreen.State.Loaded(
          recipes = emptyList(),
          ingredientNames = emptyMap(),
          selectedRecipeId = null,
          match = null,
          pantryNotice = false,
          emptyPantry = false,
          filter = RecipeFilter(favoritesOnly = true, liquors = setOf("Gin")),
          eventSink = {},
        ),
      )
    }
    compose.onNodeWithText("Recipes").assert(heading)
    val title = bounds("Recipes")
    val button = bounds("Filter")
    assertTrue("$title in $width", title.left >= 0.dp && title.right <= width)
    assertTrue("$button in $width", button.left >= 0.dp && button.right <= width)
    // Wide enough that neither has wrapped inside itself: one line of its own text each.
    assertTrue("$title", title.bottom - title.top < 80.dp && title.right - title.left > 100.dp)
    assertTrue("$title over $button", title.right <= button.left || title.bottom <= button.top)
  }

  @Test
  fun `the loaded list has the search, and its count line only for text that counts`() {
    val loaded =
      CatalogScreen.State.Loaded(
        recipes = emptyList(),
        ingredientNames = emptyMap(),
        selectedRecipeId = null,
        match = null,
        pantryNotice = false,
        emptyPantry = false,
        total = 3,
        eventSink = {},
      )
    val shown = androidx.compose.runtime.mutableStateOf(loaded.copy(search = "  "))
    compose.setContent { HomeBarTheme { Catalog(shown.value) } }
    compose.onNodeWithText("Clear filters").assertDoesNotExist()
    shown.value = loaded.copy(search = "sour")
    compose.onNodeWithText("sour").assertIsDisplayed()
    compose.onNodeWithText("Showing 0 of 3 recipes").assertIsDisplayed()
    shown.value = loaded
    compose.onNodeWithText("Search recipes").assertIsDisplayed()
    // Inset from the screen's edge, as the count line and the cards are.
    val field = compose.onNode(androidx.compose.ui.test.hasSetTextAction()).fetchSemanticsNode()
    org.junit.Assert.assertTrue(field.boundsInRoot.left > 0f)
  }

  @Test
  fun `a list at its top shows the search when the window turns short`() {
    val recipes =
      (1..20).map {
        Recipe("id-$it", "Drink $it", "", null, emptyList(), emptyList(), java.time.Instant.EPOCH, null, null)
      }
    val loaded =
      CatalogScreen.State.Loaded(
        recipes = recipes,
        ingredientNames = emptyMap(),
        selectedRecipeId = null,
        match = null,
        pantryNotice = false,
        emptyPantry = false,
        total = 20,
        eventSink = {},
      )
    var height by androidx.compose.runtime.mutableIntStateOf(2000)
    compose.setContent {
      val window =
        object : androidx.compose.ui.platform.WindowInfo {
          override val isWindowFocused = true
          override val containerSize get() = androidx.compose.ui.unit.IntSize(1000, height)
        }
      androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalWindowInfo provides window,
      ) {
        HomeBarTheme { Catalog(loaded) }
      }
    }
    compose.onNodeWithText("Search recipes").assertIsDisplayed()
    height = 300
    compose.onNodeWithText("Search recipes").assertIsDisplayed()
  }

  @Test
  fun `the loading, empty and error states have the title and no filter`() {
    var state: CatalogScreen.State = CatalogScreen.State.Loading()
    val shown = androidx.compose.runtime.mutableStateOf(state)
    compose.setContent { HomeBarTheme { Catalog(shown.value) } }
    for (next in listOf(state, CatalogScreen.State.Empty, CatalogScreen.State.Error)) {
      state = next
      shown.value = next
      compose.waitForIdle()
      compose.onNodeWithText("Search recipes").assertDoesNotExist()
      compose.onNodeWithText("Recipes").assert(heading)
      compose.onNodeWithText("Favorites").assertDoesNotExist()
    }
  }
}
