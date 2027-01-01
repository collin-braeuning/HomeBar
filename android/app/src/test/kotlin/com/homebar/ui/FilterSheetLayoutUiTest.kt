package com.homebar.ui

import android.graphics.Rect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.homebar.catalog.FilterSheet
import com.homebar.catalog.FilterSheetContent
import com.homebar.catalog.RecipeFilter
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Liquor
import com.homebar.theme.HomeBarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REC-093: nothing of the filter sheet lies under a fold. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w841dp-h701dp-xxhdpi")
class FilterSheetLayoutUiTest {

  @get:Rule val compose = createComposeRule()

  private val sheet =
    FilterSheet(
      choices = RecipeFilter(),
      query = "",
      liquors = listOf("Brandy", "Gin", "Mezcal", "Tequila", "Vodka", "Whiskey").map { Liquor(it, 0x45C1DE) },
      ingredients = (1..8).map { Ingredient("$it", "Ingredient $it", IngredientCategory.OTHER) },
      shownCount = 105,
    )

  private fun bounds(): List<Pair<String, DpRect>> {
    val words = listOf("Cancel", "Filters", "Clear all", "Favorites", "Show 105 drinks")
    val headings =
      listOf("Liquors, any of these", "Ingredients, all of these")
        .map { it to compose.onNodeWithContentDescription(it).getUnclippedBounds() }
    val named = words.map { it to compose.onNodeWithText(it).getUnclippedBounds() } + headings
    val tiles =
      listOf(", liquor", ", ingredient").flatMap { kind ->
        val nodes = compose.onAllNodesWithContentDescription(kind, substring = true)
        (0 until nodes.fetchSemanticsNodes().size).map { "$kind $it" to nodes[it].getUnclippedBounds() }
      }
    return named + tiles
  }

  private fun androidx.compose.ui.test.SemanticsNodeInteraction.getUnclippedBounds() = with(compose.density) {
    val rect = fetchSemanticsNode().boundsInRoot
    DpRect(rect.left.toDp(), rect.top.toDp(), rect.right.toDp(), rect.bottom.toDp())
  }

  private fun assertClearOf(left: Int) {
    var hinge: Rect? by mutableStateOf(null)
    compose.setContent { HomeBarTheme { FilterSheetContent(sheet, hinge, send = {}) } }
    val density = compose.density.density
    hinge = Rect((left * density).toInt(), 0, ((left + 24) * density).toInt(), (2000 * density).toInt())
    compose.waitForIdle()
    val found = bounds()
    assertTrue(found.size > 10)
    for ((name, rect) in found) {
      assertTrue("$name at $rect", rect.right <= left.dp + 1.dp || rect.left >= (left + 24).dp - 1.dp)
    }
  }

  @Test
  fun `nothing is under a fold down the middle`() = assertClearOf(408)

  @Test
  fun `on two sides the ingredient search starts level with Favorites`() {
    compose.setContent {
      HomeBarTheme { FilterSheetContent(sheet, Rect(1224, 0, 1296, 6000), send = {}) }
    }
    compose.waitForIdle()
    val favorites = compose.onNode(isToggleable() and hasText("Favorites")).getUnclippedBounds()
    val search = compose.onNode(hasSetTextAction()).getUnclippedBounds()
    assertEquals(favorites.top.value, search.top.value, 1f)
  }

  @Test
  fun `a fold too near an edge leaves one side, clear of it`() = assertClearOf(180)
}
