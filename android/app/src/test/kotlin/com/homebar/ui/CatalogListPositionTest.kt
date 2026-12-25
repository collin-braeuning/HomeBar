package com.homebar.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.LineUnit
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.match.MatchEngine
import com.homebar.theme.HomeBarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** #59: where the recipe list sits when something arrives above what it is showing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class CatalogListPositionTest {

  @get:Rule val compose = createComposeRule()

  // Only the last recipe is ready, so grouping moves the first one below several headers.
  private val recipes = (1..20).map { recipe(it, if (it == 20) "rum" else "gin") }
  private val match =
    MatchEngine.match(
      listOf(Ingredient("rum", "Rum", IngredientCategory.SPIRIT), Ingredient("gin", "Gin", IngredientCategory.SPIRIT)),
      recipes,
      setOf("rum"),
    )
  private val ungrouped =
    CatalogScreen.State.Loaded(
      recipes = recipes,
      ingredientNames = mapOf("rum" to "Rum", "gin" to "Gin"),
      selectedRecipeId = null,
      match = null,
      pantryNotice = false,
      emptyPantry = false,
      eventSink = {},
    )
  private val grouped = ungrouped.copy(match = match)

  @Test
  fun `a list left at the top stays there when the groups arrive`() {
    var state by mutableStateOf(ungrouped)
    compose.setContent { HomeBarTheme { Catalog(state) } }
    card(1).assertIsDisplayed()

    state = grouped

    compose.onNodeWithText("Worth buying next").assertIsDisplayed()
    card(20).assertIsDisplayed()
  }

  @Test
  fun `a list already scrolled keeps its place when the groups arrive`() {
    var state by mutableStateOf(ungrouped)
    compose.setContent { HomeBarTheme { Catalog(state) } }
    compose.onNode(hasScrollToIndexAction()).performScrollToIndex(9)
    card(10).assertIsDisplayed()

    state = grouped

    card(10).assertIsDisplayed()
  }

  // A notice above the screen is not composed, so TalkBack would not announce it either.
  @Test
  fun `a list at the top shows the notice of a failed first read`() {
    var state by mutableStateOf(ungrouped)
    compose.setContent { HomeBarTheme { Catalog(state) } }
    card(1).assertIsDisplayed()

    state = ungrouped.copy(pantryNotice = true)

    notice("read your bar, so drinks aren't grouped").assertWhollyOnScreen()
  }

  @Test
  fun `a list at the top shows the notice that its groups are stale`() {
    var state by mutableStateOf(grouped)
    compose.setContent { HomeBarTheme { Catalog(state) } }
    compose.onNodeWithText("Worth buying next").assertIsDisplayed()

    state = grouped.copy(pantryNotice = true)

    notice("refresh your bar, so these groups may be out of date").assertWhollyOnScreen()
  }

  @Test
  fun `a scrolled list keeps its place when a notice appears`() {
    var state by mutableStateOf(grouped)
    compose.setContent { HomeBarTheme { Catalog(state) } }
    compose.onNode(hasScrollToIndexAction()).performScrollToIndex(12)
    card(9).assertIsDisplayed()

    state = grouped.copy(pantryNotice = true)

    card(9).assertIsDisplayed()
  }

  @Test
  fun `a scrolled list comes back where it was`() {
    val restoration = StateRestorationTester(compose)
    restoration.setContent { HomeBarTheme { Catalog(grouped) } }
    compose.onNode(hasScrollToIndexAction()).performScrollToIndex(12)
    card(9).assertIsDisplayed()

    restoration.emulateSavedInstanceStateRestore()

    card(9).assertIsDisplayed()
  }

  // assertIsDisplayed accepts a sliver showing in the list's top padding.
  private fun SemanticsNodeInteraction.assertWhollyOnScreen() {
    val top = getUnclippedBoundsInRoot().top
    assertTrue("starts above the screen, at $top", top >= 0.dp)
  }

  private fun notice(text: String) = compose.onNodeWithContentDescription(text, substring = true)

  private fun card(number: Int) = compose.onNodeWithContentDescription("Drink $number.", substring = true)

  private fun recipe(number: Int, ingredient: String) = Recipe(
    id = "%02d".format(number),
    name = "Drink $number",
    descriptor = "Number $number.",
    ingredients = listOf(RecipeIngredientLine(ingredient, 30, LineUnit.ML, null)),
    steps = emptyList(),
    updatedAt = Instant.EPOCH,
    deletedAt = null,
    ownerId = null,
  )
}
