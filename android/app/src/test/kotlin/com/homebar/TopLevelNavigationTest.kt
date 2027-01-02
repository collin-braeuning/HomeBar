package com.homebar

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.homebar.catalog.CatalogFailure
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SkipRecord
import com.homebar.ingredients.FilterCriteria
import com.homebar.theme.HomeBarTheme
import com.slack.circuit.foundation.CircuitCompositionLocals
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/**
 * SHL-004 / T037: moving between the two top-level destinations preserves each destination's
 * scroll position and the recipe selection.
 *
 * The destination itself is state-layer and is asserted against [RootPresenter] in
 * [RootPresenterTest]. Scroll position and the open recipe cannot be: a scroll offset lives in
 * Compose's `LazyListState`, and the selection is saved by the presenter, so both are kept only
 * inside a composition. This drives the real root, real presenters and real Circuit
 * navigation over a catalog large enough to scroll, and asserts what is on screen afterwards.
 * The inactive destination leaves composition (SHL-005; why: 002 research R10), so a regression that dropped its
 * saved state on switch would put the first row back at the top.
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

    override fun catalogFailed(failure: CatalogFailure) {
      reports += "failed: $failure"
    }
  }

  private val diagnostics = RecordingDiagnostics()

  private val reads = AtomicInteger()

  private val opened = mutableListOf<String>()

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
          ),
        )
      }
    val recipes =
      (0 until 40).map { i ->
        JsonObject(
          mapOf(
            "id" to JsonPrimitive("c3000000-0000-4000-8000-0000000000${two(i)}"),
            "name" to JsonPrimitive("Recipe ${two(i)}"),
            "descriptor" to JsonPrimitive("A drink."),
            "source" to JsonObject(mapOf("name" to JsonPrimitive("HomeBar"))),
            "ingredients" to
              JsonArray(
                listOf(
                  JsonObject(
                    mapOf(
                      "ingredientId" to JsonPrimitive("b3000000-0000-4000-8000-0000000000${two(i)}"),
                      "amount" to JsonPrimitive(30),
                      "unit" to JsonPrimitive("ml"),
                    ),
                  ),
                ),
              ),
            "steps" to JsonArray(listOf(JsonPrimitive("Stir."))),
            "updatedAt" to JsonPrimitive("2026-12-16T00:00:00Z"),
            "deletedAt" to kotlinx.serialization.json.JsonNull,
            "ownerId" to kotlinx.serialization.json.JsonNull,
          ),
        )
      }
    return JsonObject(
      mapOf(
        "schemaVersion" to JsonPrimitive(11),
        "ingredients" to JsonArray(ingredients),
        // One malformed recipe, so there is exactly one skip to be reported (or re-reported).
        "recipes" to JsonArray(recipes + JsonObject(mapOf("id" to JsonPrimitive("not-a-recipe")))),
      ),
    )
      .toString()
  }

  private var backDispatcher: OnBackPressedDispatcher? = null

  private fun pressBack() {
    compose.runOnUiThread { backDispatcher!!.onBackPressed() }
    compose.waitForIdle()
  }

  private fun recipeId(n: Int) = "c3000000-0000-4000-8000-0000000000${n.toString().padStart(2, '0')}"

  private fun launch(
    initialRecipeId: String? = null,
    initialCriteria: FilterCriteria = FilterCriteria(),
    start: Destination = Destination.RECIPES,
    json: String = largeCatalog(),
  ) {
    val graph =
      HomeBarGraph(
        CatalogSource {
          reads.incrementAndGet()
          json
        },
        diagnostics,
        com.homebar.pantry.FakePantryRepository(),
        com.homebar.preferences.InMemoryRecipePreferencesRepository(),
        openLink = { opened += it },
        initialRecipeId = initialRecipeId,
        initialCriteria = initialCriteria,
      )
    compose.setContent {
      HomeBarTheme {
        backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
        CircuitCompositionLocals(graph.circuit) { HomeBarRoot(rememberRootState(start)) }
      }
    }
    // An initial recipe opens as soon as the catalog loads, over the list in one pane, so the list row
    // never renders; recipes are otherwise never filtered, so the first row is the sign the
    // list has loaded. Ingredients may be narrowed by `initialCriteria`, so any row (every one
    // ends in "owned" or "not owned") is the generic sign that list has loaded.
    val readyRow =
      when {
        start == Destination.SETTINGS -> null
        initialRecipeId != null -> "Back to recipes"
        start == Destination.RECIPES -> "Recipe 00. "
        else -> "owned"
      }
    if (readyRow != null) {
      compose.waitUntil(10_000) {
        compose.onAllNodesWithContentDescription(readyRow, substring = true).fetchSemanticsNodes().isNotEmpty()
      }
    }
  }

  private fun switchTo(label: String) {
    compose.onNode(hasText(label) and hasClickAction()).performClick()
    compose.waitForIdle()
  }

  /**
   * For a destination's first entry, whose rows can arrive a frame or more later. A return to one
   * needs no wait: its presenter restarts already loaded from the shared catalog.
   */
  private fun awaitRow(row: SemanticsMatcher) {
    compose.waitUntil(10_000) { compose.onAllNodes(row).fetchSemanticsNodes().isNotEmpty() }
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

  private fun ingredientRow(n: Int) =
    hasContentDescription("Ingredient ${n.toString().padStart(2, '0')}, ", substring = true)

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
    awaitRow(ingredientRow(0))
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
  fun `an open recipe keeps its quantity across a round trip, and takes no focus`() {
    launch()
    compose.onNode(recipeRow(0)).performClick()
    compose.waitUntil(10_000) {
      compose.onAllNodesWithContentDescription("Increase quantity").fetchSemanticsNodes().isNotEmpty()
    }
    compose.onNodeWithContentDescription("Increase quantity").performClick()
    compose.onNodeWithContentDescription("Quantity").assert(quantity("2 drinks"))

    switchTo("Ingredients")
    switchTo("Recipes")

    compose.onNodeWithContentDescription("Quantity").assert(quantity("2 drinks"))
    compose.onNode(hasText("Recipe 00")).assertIsNotFocused()
  }

  private fun quantity(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

  @Test
  fun `search, category and owned-only survive a round trip through recipes`() {
    // T096, PAN-034, SHL-004. Filters are held by the destination, so leaving it composes them
    // away: this fails if they live in state that dies with the composition (rememberRetained does).
    launch()
    switchTo("Ingredients")
    awaitRow(ingredientRow(0))
    compose.onNode(hasSetTextAction()).performTextInput("Ingredient 1")
    compose.onNode(hasText("Spirit") and hasClickAction()).performClick()
    // The chips sit in one row that scrolls sideways (PAN-009), so the last is reached by scrolling.
    compose.onNode(hasText("Owned only") and hasClickAction()).performScrollTo().performClick()
    compose.waitForIdle()
    compose.onNode(hasText("Spirit") and hasClickAction() and isSelected()).assertExists()
    compose.onNode(hasText("Owned only") and hasClickAction() and isSelected()).assertExists()

    switchTo("Recipes")
    // The recipes' own search is another one, and took none of this (REC-091's like for the two lists).
    compose.onNode(hasSetTextAction()).assert(hasText("Search recipes"))
    switchTo("Ingredients")
    // The controls are there at once, and the criteria come back with them.
    compose.onNode(hasSetTextAction()).assert(hasText("Ingredient 1"))
    compose.onNode(hasText("Spirit") and hasClickAction() and isSelected()).assertExists()
    compose.onNode(hasText("Owned only") and hasClickAction() and isSelected()).assertExists()
  }

  @Test
  fun `switching destinations does not re-read the catalog or re-report its problems`() {
    launch()
    repeat(5) {
      switchTo("Ingredients")
      awaitRow(ingredientRow(0))
      switchTo("Recipes")
      compose.onAllNodes(recipeRow(0)).assertCountEquals(1)
    }
    compose.onNode(recipeRow(0)).performClick()
    compose.waitUntil(10_000) {
      compose.onAllNodesWithContentDescription("Back to recipes").fetchSemanticsNodes().isNotEmpty()
    }
    pressBack()
    compose.onAllNodes(recipeRow(0)).assertCountEquals(1)

    assertEquals(1, reads.get())
    assertEquals(1, diagnostics.reports.size)
  }

  @Test
  fun `starting at ingredients reports every problem once without recipes`() {
    launch(start = Destination.INGREDIENTS)
    awaitRow(ingredientRow(0))

    assertEquals(listOf("recipe skip 40"), diagnostics.reports.toList())
    assertEquals(1, reads.get())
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

  @Test
  fun `a round trip through settings changes nothing in the other two`() {
    // SHL-004, FR-017.
    launch()
    scrollerShowing(recipeRow(0)).performScrollToNode(recipeRow(30))
    switchTo("Ingredients")
    awaitRow(ingredientRow(0))
    compose.onNode(hasSetTextAction()).performTextInput("Ingredient 1")

    switchTo("Settings")
    compose.onNodeWithText("Privacy policy").assertIsDisplayed()
    switchTo("Ingredients")
    compose.onNode(hasSetTextAction()).assert(hasText("Ingredient 1"))
    switchTo("Settings")
    switchTo("Recipes")

    compose.onAllNodes(recipeRow(0)).assertCountEquals(0)
    compose.onAllNodes(recipeRow(30)).assertCountEquals(1)
    assertEquals(1, reads.get())
  }

  @Test
  fun `back from settings returns to recipes rather than leaving`() {
    launch()
    switchTo("Settings")
    compose.onNode(hasText("Settings") and hasClickAction() and isSelected()).assertExists()

    pressBack()

    compose.onNode(hasText("Recipes") and hasClickAction() and isSelected()).assertExists()
  }

  @Test
  fun `a build without the reporting test flag has neither of its rows`() {
    launch(start = Destination.SETTINGS)

    compose.onNodeWithText("Privacy policy").assertIsDisplayed()
    compose.onNodeWithText("Test crash").assertDoesNotExist()
    compose.onNodeWithText("Test error").assertDoesNotExist()
  }

  @Test
  fun `a catalog that can't be read leaves settings as it is`() {
    launch(start = Destination.SETTINGS, json = "not a catalog")

    compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
    compose.onNodeWithText("Privacy policy").performClick()

    assertEquals(1, opened.size)
  }

  @Test
  fun `a seeded initial recipe opens straight away`() {
    // 005: HomeBarGraph's initialRecipeId constructor parameter, exercised through the real
    // root rather than CatalogPresenterTest's presenter alone, proves it reaches the screen a
    // person would actually see.
    launch(initialRecipeId = recipeId(5))
    compose.onNodeWithContentDescription("Back to recipes").assertExists()
  }

  @Test
  fun `seeded initial filter criteria narrow the ingredient list from the first frame`() {
    // 005: HomeBarGraph's initialCriteria constructor parameter.
    launch(initialCriteria = FilterCriteria(query = "Ingredient 1"), start = Destination.INGREDIENTS)
    awaitRow(ingredientRow(10))
    compose.onAllNodes(ingredientRow(0)).assertCountEquals(0)
  }

  @Test
  fun `only the active destination is composed`() {
    launch()

    // Recipes active: its rows are on screen, and the ingredients destination is not composed.
    compose.onNode(recipeRow(0)).assertIsDisplayed()
    compose.onAllNodes(ingredientRow(0)).assertCountEquals(0)

    switchTo("Ingredients")
    awaitRow(ingredientRow(0))
    compose.onNode(ingredientRow(0)).assertIsDisplayed()
    compose.onAllNodes(recipeRow(0)).assertCountEquals(0)
  }
}
