package com.homebar.ui

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Ingredients
import com.homebar.ingredients.IngredientsScreen
import com.homebar.theme.HomeBarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** PAN-029: on Android, "Owned only" is the first chip of the filter row, before the categories. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1200dp-h800dp")
class IngredientFilterOrderTest {

  @get:Rule val compose = createComposeRule()

  private fun SemanticsNode.text(): String? = config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text

  @Test
  fun `the chips read Owned only and then the categories in order`() {
    compose.setContent {
      HomeBarTheme { Ingredients(IngredientsScreen.State.Loaded(emptyList())) }
    }
    val expected = listOf("Owned only") +
      IngredientCategory.entries.map { it.name.lowercase().replaceFirstChar(Char::uppercase) }

    // Wide enough that every chip is laid out in one row, so left to right is the reading order.
    val chips =
      compose.onAllNodes(SemanticsMatcher("is a chip") { it.text() in expected }, useUnmergedTree = true)
        .fetchSemanticsNodes()
        .sortedBy { it.boundsInRoot.left }

    assertEquals(expected, chips.map { it.text() })
  }
}
