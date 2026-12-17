package com.homebar

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.SemanticsMatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SkipRecord
import com.homebar.theme.HomeBarTheme
import com.slack.circuit.foundation.CircuitCompositionLocals
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * FR-025 / T037: moving between the two top-level destinations preserves each destination's
 * scroll position and the recipe selection.
 *
 * The destination itself is state-layer and is asserted against [RootPresenter] in
 * [RootPresenterTest]. Scroll position and the open recipe cannot be: a scroll offset lives in
 * Compose's `LazyListState`, and the selection is the top of a navigation stack, so both exist
 * only inside a composition. This drives the real root, real presenters and real Circuit
 * navigation over a catalog large enough to scroll, and asserts what is on screen afterwards —
 * a regression that rebuilt a destination on switch would put the first row back at the top.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class TopLevelNavigationTest {

  @get:Rule val compose = createComposeRule()

  private class RecordingDiagnostics : Diagnostics {
    val reports = CopyOnWriteArrayList<String>()

    override fun recipeSkipped(record: SkipRecord) {
      reports += "recipe skip ${record.index}"
    }

    override fun ingredientSkipped(record: IngredientSkipRecord) {
      reports += "ingredient skip ${record.index}"
    }

    override fun catalogFailed(reason: String) {
      reports += "failed: $reason"
    }
  }

  private val diagnostics = RecordingDiagnostics()

  /** 60 ingredients and 40 recipes (plus one broken): both lists run past one phone screen. */
  private fun largeCatalog(): String {
    fun two(i: Int) = i.toString().padStart(2, '0')
    val ingredients =
      (0 until 60).map { i ->
        JsonObject(
          mapOf(
            "id" to JsonPrimitive("b3000000-0000-4000-8000-0000000000${two(i)}"),
            "name" to JsonPrimitive("Ingredient ${two(i)}"),
            "category" to JsonPrimitive(if (i % 2 == 0) "spirit" else "mixer"),
          )
        )
      }
    val recipes =
      (0 until 40).map { i ->
        JsonObject(
          mapOf(
            "id" to JsonPrimitive("c3000000-0000-4000-8000-0000000000${two(i)}"),
            "name" to JsonPrimitive("Recipe ${two(i)}"),
            "descriptor" to JsonPrimitive("A drink."),
            "ingredients" to
              JsonArray(
                listOf(
                  JsonObject(
                    mapOf(
                      "ingredientId" to JsonPrimitive("b3000000-0000-4000-8000-0000000000${two(i)}"),
                      "measure" to JsonPrimitive("1 oz"),
                    )
                  )
                )
              ),
            "steps" to JsonArray(listOf(JsonPrimitive("Stir."))),
            "updatedAt" to JsonPrimitive("2026-12-16T00:00:00Z"),
            "deletedAt" to kotlinx.serialization.json.JsonNull,
            "ownerId" to kotlinx.serialization.json.JsonNull,
          )
        )
      }
    return JsonObject(
        mapOf(
          "schemaVersion" to JsonPrimitive(2),
          "ingredients" to JsonArray(ingredients),
          // One malformed recipe, so there is exactly one skip to be reported (or re-reported).
          "recipes" to JsonArray(recipes + JsonObject(mapOf("id" to JsonPrimitive("not-a-recipe")))),
        )
      )
      .toString()
  }

  private var backDispatcher: OnBackPressedDispatcher? = null

  private fun pressBack() {
    compose.runOnUiThread { backDispatcher!!.onBackPressed() }
    compose.waitForIdle()
  }

  private fun launch() {
    val json = largeCatalog()
    val graph = HomeBarGraph(CatalogSource { json }, diagnostics)
    compose.setContent {
      HomeBarTheme {
        backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
        CircuitCompositionLocals(graph.circuit) { HomeBarRoot(rememberRootState()) }
      }
    }
    compose.waitUntil(10_000) {
      compose.onAllNodesWithContentDescription("Recipe 00. ", substring = true).fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun switchTo(label: String) {
    compose.onNode(hasText(label) and hasClickAction()).performClick()
    compose.waitForIdle()
  }

  /**
   * The scrollable currently containing [row], pinned by node id. Matching on the row each time
   * would stop finding the list the moment it scrolled that row away.
   */
  private fun scrollerShowing(row: SemanticsMatcher): androidx.compose.ui.test.SemanticsNodeInteraction {
    val id = compose.onNode(hasScrollAction() and hasAnyDescendant(row)).fetchSemanticsNode().id
    return compose.onNode(SemanticsMatcher("scroller #$id") { it.id == id })
  }

  private fun recipeRow(n: Int) = hasContentDescription("Recipe ${n.toString().padStart(2, '0')}. ", substring = true)

  private fun ingredientRow(n: Int) = hasContentDescription("Ingredient ${n.toString().padStart(2, '0')}, ", substring = true)

  @Test
  fun `the recipe list keeps its scroll position across a round trip`() {
    launch()
    scrollerShowing(recipeRow(0)).performScrollToNode(recipeRow(30))
    compose.onAllNodes(recipeRow(0)).assertCountEquals(0)

    switchTo("Ingredients")
    switchTo("Recipes")

    compose.onAllNodes(recipeRow(0)).assertCountEquals(0)
    compose.onAllNodes(recipeRow(30)).assertCountEquals(1)
  }

  @Test
  fun `the ingredient list keeps its scroll position across a round trip`() {
    launch()
    switchTo("Ingredients")
    compose.waitUntil(10_000) { compose.onAllNodes(ingredientRow(0)).fetchSemanticsNodes().isNotEmpty() }
    scrollerShowing(ingredientRow(0)).performScrollToNode(ingredientRow(50))
    compose.onAllNodes(ingredientRow(0)).assertCountEquals(0)

    switchTo("Recipes")
    switchTo("Ingredients")

    compose.onAllNodes(ingredientRow(0)).assertCountEquals(0)
    compose.onAllNodes(ingredientRow(50)).assertCountEquals(1)
  }

  @Test
  fun `an open recipe is still open after a round trip`() {
    launch()
    compose.onNode(recipeRow(0)).performClick()
    compose.waitUntil(10_000) {
      compose.onAllNodesWithContentDescription("Back to recipes").fetchSemanticsNodes().isNotEmpty()
    }

    switchTo("Ingredients")
    switchTo("Recipes")

    compose.onNodeWithContentDescription("Back to recipes").assertExists()
    compose.onAllNodes(recipeRow(0)).assertCountEquals(0)
  }

  @Test
  fun `switching destinations does not re-read the catalog or re-report its problems`() {
    launch()
    switchTo("Ingredients")
    switchTo("Recipes")
    switchTo("Ingredients")
    assertEquals(1, diagnostics.reports.size)
  }

  @Test
  fun `back from ingredients returns to recipes rather than leaving`() {
    launch()
    switchTo("Ingredients")
    compose.onNode(hasText("Ingredients") and hasClickAction() and isSelected()).assertExists()

    pressBack()

    compose.onNode(hasText("Recipes") and hasClickAction() and isSelected()).assertExists()
  }

  @Test
  fun `back from ingredients does not close a recipe left open under recipes`() {
    launch()
    compose.onNode(recipeRow(0)).performClick()
    compose.waitUntil(10_000) {
      compose.onAllNodesWithContentDescription("Back to recipes").fetchSemanticsNodes().isNotEmpty()
    }
    switchTo("Ingredients")

    pressBack()

    compose.onNode(hasText("Recipes") and hasClickAction() and isSelected()).assertExists()
    compose.onNodeWithContentDescription("Back to recipes").assertExists()
  }

  /** Every node matching [m] must exist (so the check is not vacuous) and be off screen. */
  private fun assertOnlyOffScreen(m: SemanticsMatcher) {
    val n = compose.onAllNodes(m).fetchSemanticsNodes().size
    assert(n > 0) { "expected the inactive destination to stay composed, found no nodes" }
    repeat(n) { compose.onAllNodes(m)[it].assertIsNotDisplayed() }
  }

  @Test
  fun `only the active destination is shown`() {
    launch()
    compose.waitUntil(10_000) { compose.onAllNodes(ingredientRow(0)).fetchSemanticsNodes().isNotEmpty() }

    // Recipes active: its rows are on screen, the ingredient rows are composed but not shown.
    compose.onNode(recipeRow(0)).assertIsDisplayed()
    assertOnlyOffScreen(ingredientRow(0))

    switchTo("Ingredients")
    compose.onNode(ingredientRow(0)).assertIsDisplayed()
    assertOnlyOffScreen(recipeRow(0))
  }
}
