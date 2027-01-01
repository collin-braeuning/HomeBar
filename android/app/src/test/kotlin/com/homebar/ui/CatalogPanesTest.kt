package com.homebar.ui

import android.content.Context
import android.graphics.Rect
import android.view.accessibility.AccessibilityManager
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.homebar.HomeBarGraph
import com.homebar.HomeBarRoot
import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.OpenRecipe
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecordingDiagnostics
import com.homebar.catalog.SCREEN_READER_FOCUS_DELAY_MILLIS
import com.homebar.pantry.FakePantryRepository
import com.homebar.preferences.InMemoryRecipePreferencesRepository
import com.homebar.rememberRootState
import com.homebar.theme.HomeBarTheme
import com.slack.circuit.foundation.CircuitCompositionLocals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** The list and the recipe in one pane or two, over the real root, presenter and catalog. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1333dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CatalogPanesTest {

  @get:Rule val compose = createComposeRule()

  private var back: OnBackPressedDispatcher? = null

  private fun launch(ready: () -> Unit = { waitFor("Daiquiri.") }) {
    val graph =
      HomeBarGraph(
        CatalogSource { FixtureLoader.fixtures().read("valid-minimal.json") },
        RecordingDiagnostics(),
        FakePantryRepository(),
        InMemoryRecipePreferencesRepository(),
        openLink = {},
      )
    compose.setContent {
      HomeBarTheme {
        back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
        CircuitCompositionLocals(graph.circuit) { HomeBarRoot(rememberRootState()) }
      }
    }
    ready()
  }

  private fun waitFor(description: String) = compose.waitUntil(10_000) {
    compose.onAllNodesWithContentDescription(description, substring = true).fetchSemanticsNodes().isNotEmpty()
  }

  private fun card(name: String) = compose.onNodeWithContentDescription("$name.", substring = true)

  /** A recipe's name as the open recipe's heading. A card speaks its name and does not show it as text. */
  private fun heading(name: String) =
    compose.onNode(hasText(name) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))

  private val prompt = "Choose a drink. Pick a recipe from the list to see how to make it."

  private val isSelected = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

  private val saysNothingOfSelection = SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected)

  private fun bounds(description: String) = compose.onNodeWithContentDescription(description).getUnclippedBoundsInRoot()

  private fun open(name: String) {
    card(name).performClick()
    compose.waitForIdle()
  }

  private fun pressBack() {
    compose.runOnUiThread { back!!.onBackPressed() }
    compose.waitForIdle()
  }

  /** A focus request waits before it is made (SCREEN_READER_FOCUS_DELAY_MILLIS). */
  private fun letFocusMove() {
    compose.mainClock.advanceTimeBy(SCREEN_READER_FOCUS_DELAY_MILLIS * 2)
    compose.waitForIdle()
  }

  /** Touch exploration, which is what a screen reader turns on. */
  private fun turnOnScreenReader() {
    val manager =
      ApplicationProvider.getApplicationContext<Context>().getSystemService(AccessibilityManager::class.java)
    shadowOf(manager).setEnabled(true)
    shadowOf(manager).setTouchExplorationEnabled(true)
  }

  @Test
  fun `with no screen reader, selecting a recipe leaves focus where it was`() {
    launch()
    open("Daiquiri")
    letFocusMove()
    heading("Daiquiri").assertIsNotFocused()

    open("Negroni")
    letFocusMove()
    heading("Negroni").assertIsNotFocused()
    // Nor does the name take it when asked, so it is no stop of its own for the Tab key.
    heading("Negroni").performSemanticsAction(SemanticsActions.RequestFocus)
    compose.waitForIdle()
    heading("Negroni").assertIsNotFocused()
  }

  @Test
  fun `with no screen reader a focus request is still taken, so none waits for one`() {
    val events = mutableListOf<CatalogScreen.Event>()
    val nothing = stateWithNothingSelected()
    val recipe = nothing.recipes.single()
    val state =
      nothing.copy(
        selectedRecipeId = recipe.id,
        openRecipe = OpenRecipe(recipe, owned = null, group = null),
        showsTwoPanes = true,
        focusRequest = recipe.id,
        eventSink = { events += it },
      )
    compose.setContent { HomeBarTheme { Catalog(state, fold = null) } }
    letFocusMove()

    assertTrue(CatalogScreen.Event.FocusTaken in events)
    heading("Drink").assertIsNotFocused()
  }

  @Test
  fun `with no screen reader, unfavoriting the open recipe leaves focus off the prompt`() {
    launch()
    compose.onNodeWithContentDescription("Add Daiquiri to favorites").performClick()
    waitFor("Remove Daiquiri from favorites")
    showFavoritesOnly()
    open("Daiquiri")

    compose.onNodeWithContentDescription("Remove from favorites").performClick()
    compose.waitForIdle()

    letFocusMove()
    compose.onNodeWithContentDescription(prompt).assertIsDisplayed().assertIsNotFocused()
  }

  @Test
  fun `on a wide window the prompt, then the recipe, sits beside the list`() {
    turnOnScreenReader()
    launch()
    val prompted = bounds(prompt)
    assertTrue(prompted.left >= card("Daiquiri").getUnclippedBoundsInRoot().right)
    // Neither takes focus nor is announced by itself.
    letFocusMove()
    compose
      .onNodeWithContentDescription(prompt)
      .assertIsNotFocused()
      .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    compose.assertNothingAnnouncedIsUnlabelled()

    open("Daiquiri")

    compose.onNodeWithContentDescription(prompt).assertDoesNotExist()
    val line = bounds("2 ounces White rum, Not in your bar")
    assertTrue(line.left >= card("Daiquiri").getUnclippedBoundsInRoot().right)
    compose.onNodeWithContentDescription("Back to recipes").assertDoesNotExist()
    card("Daiquiri").assert(isSelected)
    card("Negroni").assert(saysNothingOfSelection)
    // A newly selected recipe's name takes focus.
    letFocusMove()
    heading("Daiquiri").assertIsFocused()

    open("Negroni")
    letFocusMove()
    heading("Negroni").assertIsFocused()
    card("Negroni").assert(isSelected)
    card("Daiquiri").assert(saysNothingOfSelection)
  }

  @Test
  @Config(sdk = [35], qualifiers = "w1333dp-h120dp-mdpi")
  fun `the prompt scrolls when it does not fit`() {
    compose.setContent { HomeBarTheme { Catalog(stateWithNothingSelected()) } }
    compose
      .onNodeWithContentDescription(prompt)
      .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
  }

  @Test
  @Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
  fun `on a phone there is one pane, no prompt and no selected card`() {
    launch()
    compose.onNodeWithContentDescription(prompt).assertDoesNotExist()
    card("Daiquiri").assert(saysNothingOfSelection)

    open("Daiquiri")

    card("Negroni").assertDoesNotExist()
    compose.onNodeWithContentDescription("Back to recipes").assertIsDisplayed()
    letFocusMove()
    heading("Daiquiri").assertIsNotFocused()

    pressBack()
    card("Daiquiri").assert(saysNothingOfSelection)
    compose.onNodeWithContentDescription("Back to recipes").assertDoesNotExist()
    compose.onNodeWithContentDescription(prompt).assertDoesNotExist()
  }

  @Test
  @Config(sdk = [35], qualifiers = "w600dp-h960dp-mdpi")
  fun `a medium width shows two panes`() {
    launch()
    compose.onNodeWithContentDescription(prompt).assertIsDisplayed()
    card("Daiquiri").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
  fun `back with one pane clears the selection, and the recipe can be opened again`() {
    launch()
    open("Daiquiri")
    pressBack()
    card("Negroni").assertIsDisplayed()

    open("Daiquiri")

    heading("Daiquiri").assertIsDisplayed()
  }

  @Test
  fun `back with two panes does not clear the selection`() {
    launch()
    open("Daiquiri")

    // At the root destination nothing else takes back, so it would leave the app.
    assertTrue(!back!!.hasEnabledCallbacks())
    card("Daiquiri").assert(isSelected)
  }

  @Test
  fun `empty and error show alone at a wide width`() {
    val state = mutableStateOf<CatalogScreen.State>(CatalogScreen.State.Empty)
    compose.setContent { HomeBarTheme { Catalog(state.value) } }
    for (
    (shown, description) in
    listOf(
      CatalogScreen.State.Empty to "No recipes",
      CatalogScreen.State.Error to "Error",
    )
    ) {
      state.value = shown
      val message = boundsOf(description)
      assertEquals(0.dp, message.left)
      assertEquals(1333.dp, message.right)
      compose.onNodeWithContentDescription(prompt).assertDoesNotExist()
      compose.onNodeWithText("Filter").assertDoesNotExist()
    }
  }

  /** Turns the Favorites filter on through the sheet. */
  private fun showFavoritesOnly() {
    compose.onNodeWithText("Filter").performClick()
    compose.onNode(hasText("Favorites") and isToggleable()).performClick()
    compose.onNodeWithText("Show", substring = true).performClick()
    compose.waitForIdle()
  }

  private fun boundsOf(description: String) =
    compose.onNodeWithContentDescription(description, substring = true).getUnclippedBoundsInRoot()

  @Test
  fun `the pane count is reported while the catalog is loading`() {
    val events = mutableListOf<CatalogScreen.Event>()
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Loading { events += it }) } }
    compose.waitForIdle()
    assertEquals(listOf<CatalogScreen.Event>(CatalogScreen.Event.PaneCountChanged(true)), events)
  }

  @Test
  fun `the list comes before the recipe in reading order`() {
    launch()
    open("Daiquiri")
    val list = compose.onAllNodes(traversalGroupAt(null) and hasAnyDescendantCard())
    val recipe = compose.onAllNodes(traversalGroupAt(1f))
    list.assertCountEquals(1)
    recipe.assertCountEquals(1)
    // The same order on screen: the list is at the leading side.
    assertTrue(list[0].getUnclippedBoundsInRoot().right <= recipe[0].getUnclippedBoundsInRoot().left)
  }

  private fun traversalGroupAt(index: Float?) = SemanticsMatcher("is a traversal group at $index") {
    it.config.getOrElse(SemanticsProperties.IsTraversalGroup) { false } &&
      it.config.getOrElseNullable(SemanticsProperties.TraversalIndex) { null } == index
  }

  private fun hasAnyDescendantCard() = hasAnyDescendant(hasContentDescription("Negroni.", substring = true)) and
    hasAnyAncestor(traversalGroupAt(null)).not()

  @Test
  @Config(sdk = [35], qualifiers = "w1333dp-h300dp-mdpi")
  fun `a newly selected recipe starts at its top`() {
    // So short that the first card starts below the window.
    launch {
      val card = hasContentDescription("Daiquiri.", substring = true)
      compose.waitUntil(10_000) { compose.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().isNotEmpty() }
      compose.waitUntil(10_000) {
        runCatching { compose.onNode(hasScrollToIndexAction()).performScrollToNode(card) }.isSuccess
      }
    }
    open("Daiquiri")
    compose.onNodeWithContentDescription("Source,", substring = true).performScrollTo()
    compose.waitForIdle()
    heading("Daiquiri").assertIsNotDisplayed()

    compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasContentDescription("Negroni.", substring = true))
    open("Negroni")

    heading("Negroni").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [35], qualifiers = "w900dp-h800dp-mdpi")
  fun `a recipe pane under 600 dp in a wider window uses one column`() {
    launch()
    open("Daiquiri")
    val line = boundsOf("2 ounces White rum, Not in your bar")
    val step = boundsOf("Step 1.")
    assertTrue("$line, $step", step.top >= line.bottom)
    assertEquals(line.left, step.left)
  }

  @Test
  fun `a wide recipe pane uses two columns`() {
    launch()
    open("Daiquiri")
    assertTrue(boundsOf("Step 1.").left >= boundsOf("2 ounces White rum, Not in your bar").right)
  }

  @Test
  fun `a recipe closed by unfavoriting while it holds focus hands focus to the prompt`() {
    turnOnScreenReader()
    launch()
    compose.onNodeWithContentDescription("Add Daiquiri to favorites").performClick()
    waitFor("Remove Daiquiri from favorites")
    showFavoritesOnly()
    open("Daiquiri")

    compose.onNodeWithContentDescription("Remove from favorites").performClick()
    compose.waitForIdle()

    letFocusMove()
    compose.onNodeWithContentDescription(prompt).assertIsFocused()
    // The screen reader's focus too, which is not the same thing and which TalkBack goes by.
    val node = compose.onNodeWithContentDescription(prompt).fetchSemanticsNode()
    val view = (node.root as ViewRootForTest).view
    assertTrue(view.accessibilityNodeProvider.createAccessibilityNodeInfo(node.id)!!.isAccessibilityFocused)
  }

  @Test
  fun `a recipe closed by the filter leaves focus alone`() {
    turnOnScreenReader()
    launch()
    open("Daiquiri")
    // A heart tap that left the recipe open must not count later.
    compose.onNodeWithContentDescription("Add to favorites").performClick()
    waitFor("Remove from favorites")
    compose.onNodeWithContentDescription("Remove from favorites").performClick()
    waitFor("Add to favorites")

    showFavoritesOnly()

    letFocusMove()
    compose.onNodeWithContentDescription(prompt).assertIsNotFocused()
  }

  // mdpi is one pixel per dp. The window's content starts after the navigation rail.
  @Test
  fun `the panes are placed at the edges of a hinge`() {
    val state = stateWithNothingSelected()
    compose.setContent { HomeBarTheme { Catalog(state, fold = Rect(600, 0, 610, 800)) } }
    compose.waitForIdle()
    assertEquals(600.dp, compose.onNode(hasScrollAction() and hasAnyCard()).getUnclippedBoundsInRoot().right)
    assertEquals(610.dp, bounds(prompt).left)
    assertEquals(1333.dp, bounds(prompt).right)
  }

  private fun hasAnyCard() = hasAnyDescendant(hasContentDescription("Drink.", substring = true))

  private fun stateWithNothingSelected() = CatalogScreen.State.Loaded(
    recipes =
    listOf(
      Recipe(
        id = "1",
        name = "Drink",
        descriptor = "A drink.",
        source = null,
        ingredients = emptyList(),
        steps = emptyList(),
        updatedAt = Instant.EPOCH,
        deletedAt = null,
        ownerId = null,
      ),
    ),
    ingredientNames = emptyMap(),
    selectedRecipeId = null,
    match = null,
    pantryNotice = false,
    emptyPantry = false,
    eventSink = {},
  )
}
