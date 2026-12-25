package com.homebar.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.homebar.catalog.LineUnit
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeDetailScreen
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.theme.HomeBarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** The quantity control as a screen reader meets it (014 FR-009). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class RecipeDetailAccessibilityTest {

  @get:Rule val compose = createComposeRule()

  private val daiquiri =
    Recipe(
      id = "1",
      name = "Daiquiri",
      descriptor = "Tart and bright",
      source = null,
      ingredients = listOf(RecipeIngredientLine("rum", 240, LineUnit.ML, null)),
      steps = listOf("Shake."),
      updatedAt = Instant.EPOCH,
      deletedAt = null,
      ownerId = null,
    )

  /** A loaded detail whose quantity follows the two buttons. */
  private fun showDetail() {
    var quantity by mutableIntStateOf(1)
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          RecipeDetailScreen.State.Loaded(
            daiquiri,
            mapOf("rum" to "White rum"),
            owned = null,
            group = null,
            quantity = quantity,
            eventSink = {
              when (it) {
                RecipeDetailScreen.Event.QuantityDecreased -> quantity--
                RecipeDetailScreen.Event.QuantityIncreased -> quantity++
                else -> Unit
              }
            },
          ),
        )
      }
    }
  }

  private fun value(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

  @Test
  fun `both buttons are named, say the value and are large enough to tap`() {
    showDetail()
    compose.onNodeWithContentDescription("Quantity").assert(value("1 drink"))
    for (name in listOf("Decrease quantity", "Increase quantity")) {
      compose
        .onNodeWithContentDescription(name)
        .assert(value("1 drink"))
        .assertTouchWidthIsEqualTo(48.dp)
        .assertTouchHeightIsEqualTo(48.dp)
    }
    compose.onNodeWithContentDescription("Decrease quantity").assertIsNotEnabled()
    compose.onNodeWithContentDescription("Increase quantity").assertIsEnabled()
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `the number is not read on its own`() {
    showDetail()
    compose.onNodeWithText("1", useUnmergedTree = true).assertDoesNotExist()
  }

  @Test
  fun `adding a drink changes the value and the lines that are read`() {
    showDetail()
    compose.onNodeWithContentDescription("2 ounces White rum").assertExists()
    compose.onNodeWithContentDescription("Increase quantity").performClick()
    compose.onNodeWithContentDescription("4 ounces White rum").assertExists()
    compose.onNodeWithContentDescription("Increase quantity").assert(value("2 drinks"))
    compose.onNodeWithContentDescription("Decrease quantity").assertIsEnabled().performClick()
    compose.onNodeWithContentDescription("2 ounces White rum").assertExists()
  }

  @Test
  fun `the increase button is unavailable at 4`() {
    showDetail()
    repeat(3) { compose.onNodeWithContentDescription("Increase quantity").performClick() }
    compose.onNodeWithContentDescription("Increase quantity").assertIsNotEnabled().assert(value("4 drinks"))
  }
}
