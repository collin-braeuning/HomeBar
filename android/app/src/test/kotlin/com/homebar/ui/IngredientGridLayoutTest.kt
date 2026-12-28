package com.homebar.ui

import android.graphics.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Ingredients
import com.homebar.ingredients.IngredientsScreen
import com.homebar.theme.HomeBarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The tiles in their rows, and the screen's controls beside a hinge (PAN-066, PAN-068, SHL-025). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1000dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // Text has to be measured for real, or nothing wraps.
class IngredientGridLayoutTest {

  @get:Rule val compose = createComposeRule()

  private fun show(names: List<String>, fold: Rect? = null) {
    val ingredients = names.mapIndexed { i, name -> Ingredient("$i", name, IngredientCategory.SPIRIT) }
    compose.setContent {
      HomeBarTheme { Ingredients(IngredientsScreen.State.Loaded(ingredients), fold = fold) }
    }
  }

  private fun bounds(name: String) =
    compose.onNode(hasContentDescription("$name, Spirit, not owned")).fetchSemanticsNode().boundsInRoot

  @Test
  fun `a wrapped name makes its whole row taller`() {
    val long = "A very long ingredient name that cannot fit on one line of a tile"
    show(listOf("Gin", long, "Rum", "Rye", "Vodka"))

    assertTrue(bounds(long).height > bounds("Vodka").height)
    assertEquals(bounds(long).height, bounds("Gin").height)
  }

  @Test
  fun `beside a fold the search is on one side and the filters on the other`() {
    show(listOf("Gin"), fold = Rect(495, 0, 505, 800))

    compose.onNode(hasSetTextAction()).assertIsDisplayed()
    assertTrue(compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.right <= 495f)
    assertTrue(compose.onNodeWithText("Owned only").fetchSemanticsNode().boundsInRoot.left >= 505f)
  }

  @Test
  fun `with no column on one side of a fold the controls stay clear of the hinge on the other`() {
    show(listOf("Gin"), fold = Rect(100, 0, 110, 800))

    assertTrue(compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.left >= 110f)
    assertTrue(compose.onNodeWithText("Owned only").fetchSemanticsNode().boundsInRoot.left >= 110f)
  }
}
