package com.homebar.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.homebar.ingredients.FilterCriteria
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

/** PAN-070: the search field's clear button. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h800dp-mdpi")
class IngredientSearchClearTest {

  @get:Rule val compose = createComposeRule()

  private val events = mutableListOf<IngredientsScreen.Event>()
  private var criteria by mutableStateOf(FilterCriteria())

  private fun show(query: String) {
    criteria = FilterCriteria(query = query, categories = setOf(IngredientCategory.SPIRIT), ownedOnly = true)
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(emptyList(), criteria = criteria, total = 3) { event ->
            events += event
            if (event is IngredientsScreen.Event.QueryChanged) criteria = criteria.copy(query = event.query)
          },
        )
      }
    }
  }

  private fun clear() = compose.onNodeWithContentDescription("Clear text")

  @Test
  fun `there is no control while the field is empty`() {
    show("")

    clear().assertDoesNotExist()
  }

  @Test
  fun `spaces alone are text`() {
    show("  ")

    clear().assertExists()
  }

  @Test
  fun `it empties the search only and the field keeps focus`() {
    show("gin")
    compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.RequestFocus)

    clear().performClick()

    assertEquals(listOf<IngredientsScreen.Event>(IngredientsScreen.Event.QueryChanged("")), events)
    compose.onNode(hasSetTextAction()).assertIsFocused()
    clear().assertDoesNotExist()
  }

  @Test
  fun `its touch target is at least 48 by 48`() {
    show("gin")

    val bounds = clear().fetchSemanticsNode().touchBoundsInRoot
    assertTrue(bounds.width >= 48f && bounds.height >= 48f)
  }
}
