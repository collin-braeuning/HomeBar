package com.homebar.ui

import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.homebar.HomeBarGraph
import com.homebar.HomeBarRoot
import com.homebar.catalog.CARD_DRAWING_TAG
import com.homebar.catalog.CARD_PLACEHOLDER_TAG
import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.FilterSheet
import com.homebar.catalog.FilterSheetContent
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.LineChoice
import com.homebar.catalog.LineUnit
import com.homebar.catalog.NothingListed
import com.homebar.catalog.OpenRecipe
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeFilter
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.catalog.RecipeSource
import com.homebar.catalog.RecordingDiagnostics
import com.homebar.drawing.MESSAGE_DRAWING_TAG
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.INGREDIENT_PLACEHOLDER_TAG
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Ingredients
import com.homebar.ingredients.IngredientsScreen
import com.homebar.ingredients.Liquor
import com.homebar.match.MatchEngine
import com.homebar.match.MatchGroup
import com.homebar.pantry.FakePantryRepository
import com.homebar.preferences.InMemoryRecipePreferencesRepository
import com.homebar.rememberRootState
import com.homebar.settings.Settings
import com.homebar.settings.SettingsScreen
import com.homebar.theme.CardTitleStyle
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.RecipeCardSize
import com.homebar.units.DisplayUnit
import com.slack.circuit.foundation.CircuitCompositionLocals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant

/**
 * The gate for SHL-029 ("no element announced as unlabelled") and SHL-032, SHL-033 (legible at the
 * largest system text size).
 *
 * These are assertions, not snapshots, on purpose. A snapshot records whatever the first run
 * produced as the baseline, so it cannot fail on a defect that was present from the first
 * commit — which is what every accessibility finding on PR #2 was. An invariant fails the
 * first time it is violated, including immediately.
 *
 * Pinned to API 35: Robolectric 4.15.1 refuses a targetSdk above it, and this module targets
 * 37. Semantics are resolved by Compose rather than the platform, so the pin does not weaken
 * what is being asserted — but it does mean these tests are blind to behaviour that only
 * appears on 36+.
 */
// A realistic phone, not a generous one: Robolectric's default display is small enough that
// every text node reports overflow, which would make the clipping assertions meaningless. These
// are roughly a Pixel 8's dimensions, so a failure here is a failure a person would see.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AccessibilityGateTest {

  @get:Rule val compose = createComposeRule()

  // ---- SHL-029: nothing a screen reader stops on may be unlabelled ----

  @Test
  fun `catalog loading state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Loading()) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `catalog empty state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Empty) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `catalog error state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Error) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `catalog loaded state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Catalog(loadedState()) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `an unread pantry shows its notice above the ungrouped list`() {
    // REC-013: a failed first read leaves no match, which is when the notice matters most.
    compose.setContent { HomeBarTheme { Catalog(loadedState().copy(pantryNotice = true)) } }
    compose
      .onNodeWithContentDescription(
        "Error. Couldn't read your bar, so drinks aren't grouped right now.",
      )
      .assertIsDisplayed()
    // The card: its heart is named for the recipe too.
    compose.onNodeWithContentDescription("Daiquiri.", substring = true).assertExists()
  }

  @Test
  fun `a stale pantry says the groups may be out of date`() {
    val match = MatchEngine.match(emptyList(), listOf(daiquiri), emptySet())
    compose.setContent {
      HomeBarTheme { Catalog(loadedState().copy(match = match, pantryNotice = true)) }
    }
    compose
      .onNodeWithContentDescription("Error. Couldn't refresh your bar, so these groups may be out of date.")
      .assertIsDisplayed()
  }

  // ---- Settings (SHL-025, SHL-029, SHL-032, SHL-033) ----

  private val settings = SettingsScreen.State(version = "1.2.3")

  @Test
  fun `settings labels everything a reader stops on, under a heading`() {
    compose.setContent { HomeBarTheme { Settings(settings) } }
    compose.onNodeWithText("Settings").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    compose.onNodeWithText("Privacy policy").assert(hasClickAction()).assertHeightIsAtLeast(48.dp)
    compose.onNodeWithText("Version 1.2.3").assertIsDisplayed()
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  @Config(qualifiers = "w640dp-h360dp-xxhdpi")
  fun `settings scrolls to its last row at the largest text size`() {
    val events = mutableListOf<SettingsScreen.Event>()
    compose.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
        HomeBarTheme { Settings(settings.copy(eventSink = { events += it })) }
      }
    }
    compose.onNodeWithText("Privacy policy").performScrollTo().assertIsDisplayed().performClick()
    compose.onNodeWithText("Version 1.2.3").performScrollTo().assertIsDisplayed()
    assertEquals(listOf<SettingsScreen.Event>(SettingsScreen.Event.PrivacyPolicyPressed), events)
  }

  @Test
  @Config(qualifiers = "w1333dp-h800dp-mdpi")
  fun `settings is at most 600 wide, from the leading edge`() {
    compose.setContent { HomeBarTheme { Settings(settings) } }
    val row = compose.onNodeWithText("Privacy policy").getUnclippedBoundsInRoot()
    assertEquals(0.dp, row.left)
    assertEquals(600.dp, row.right)
  }

  @Test
  fun `the reporting test build's rows can be pressed`() {
    val events = mutableListOf<SettingsScreen.Event>()
    compose.setContent {
      HomeBarTheme { Settings(settings.copy(reportingTest = true, eventSink = { events += it })) }
    }
    compose.onNodeWithText("Test crash").performClick()
    compose.onNodeWithText("Test error").performClick()
    assertEquals(
      listOf(SettingsScreen.Event.TestCrashPressed, SettingsScreen.Event.TestErrorPressed),
      events,
    )
  }

  @Test
  fun `settings takes one side of a hinge`() {
    var fold: Rect? by mutableStateOf(null)
    compose.setContent { HomeBarTheme { Settings(settings, fold = fold) } }
    // A hinge left of center, so the wider side is the trailing one (REC-067).
    val density = compose.density.density
    fold = Rect((100 * density).toInt(), 0, (120 * density).toInt(), (2000 * density).toInt())
    compose.waitForIdle()
    listOf("Settings", "Privacy policy", "Version 1.2.3").forEach {
      assertTrue(it, compose.onNodeWithText(it).getUnclippedBoundsInRoot().left >= 120.dp)
    }
  }

  // ---- REC-009, REC-020: match status is read in words (stands in for a TalkBack pass, 004 T030) ----

  @Test
  fun `the grouped list reads headers as headings and each status in words`() {
    val match = MatchEngine.match(daiquiriIngredients, listOf(daiquiri), setOf("rum"))
    compose.setContent { HomeBarTheme { Catalog(loadedState().copy(match = match)) } }
    val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    compose.onNodeWithText("One ingredient away").assert(isHeading)
    compose.onNodeWithText("Worth buying next").assert(isHeading)
    compose
      .onNodeWithContentDescription("Needs Lime juice, freshly squeezed.", substring = true)
      .assertExists()
    // One stop, not a name and a number read apart.
    compose
      .onNode(hasText("Lime juice, freshly squeezed") and hasText("Finishes 1 drink"))
      .assertExists()
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `a card reads its whole label, the lines joined as a list`() {
    compose.setContent { HomeBarTheme { Catalog(loadedState()) } }
    compose
      .onNodeWithContentDescription(
        "Daiquiri. ${daiquiri.descriptor}. Ingredients: 2 ounces White rum, " +
          "1 ounce Lime juice, freshly squeezed, and Lime wheel.",
      )
      .assertExists()
  }

  @Test
  fun `a near-miss card reads the list and then what it needs`() {
    val match = MatchEngine.match(daiquiriIngredients, listOf(daiquiri), setOf("rum"))
    compose.setContent { HomeBarTheme { Catalog(loadedState().copy(match = match)) } }
    compose
      .onNodeWithContentDescription(
        "Daiquiri. ${daiquiri.descriptor}. Ingredients: 2 ounces White rum, " +
          "1 ounce Lime juice, freshly squeezed, and Lime wheel. Needs Lime juice, freshly squeezed.",
      )
      .assertExists()
  }

  @Test
  fun `a card names only a line's own ingredient, and the recipe screen every choice (REC-018, REC-034)`() {
    val either =
      daiquiri.copy(
        ingredients = listOf(
          RecipeIngredientLine("rum", 240, LineUnit.ML, null, alternatives = listOf(LineChoice("lime"))),
        ),
      )
    var detail by mutableStateOf(false)
    compose.setContent {
      HomeBarTheme {
        if (detail) {
          RecipeDetail(recipeState(either, names, owned = null, group = null))
        } else {
          Catalog(loadedState().copy(recipes = listOf(either)))
        }
      }
    }
    compose
      .onNodeWithContentDescription("Daiquiri. ${daiquiri.descriptor}. Ingredients: 2 ounces White rum.")
      .assertExists()
    detail = true
    compose.onNodeWithContentDescription("2 ounces White rum or Lime").assertExists()
  }

  // ---- REC-077, REC-020: the card drawing is decoration, and gives way to large text ----

  @Test
  fun `a card drawing is no stop, and the card reads what it read without it`() {
    compose.setContent { HomeBarTheme { Catalog(loadedState()) } }
    val drawing = compose.onNodeWithTag(CARD_DRAWING_TAG, useUnmergedTree = true)
    drawing.assertExists()
    drawing.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    drawing.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
    drawing.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    drawing.onChildren().assertCountEquals(0)
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `a card drops its drawing from a font scale of one and a half`() {
    var fontScale by mutableStateOf(1.3f)
    compose.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        HomeBarTheme { Catalog(loadedState()) }
      }
    }
    fun drawings() = compose.onAllNodesWithTag(CARD_DRAWING_TAG, useUnmergedTree = true)
    drawings().assertCountEquals(1)
    for (large in listOf(1.5f, 2f)) {
      fontScale = large
      compose.waitForIdle()
      drawings().assertCountEquals(0)
    }
  }

  @Test
  fun `recipe detail reads the status, and each line as owned, not owned or optional`() {
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            daiquiri,
            names,
            owned = setOf("rum"),
            group = MatchGroup.ONE_AWAY,
            eventSink = {},
          ),
        )
      }
    }
    compose.onNodeWithText("You need one more ingredient").assertExists()
    compose.onNodeWithContentDescription("2 ounces White rum, In your bar").assertExists()
    compose
      .onNodeWithContentDescription("1 ounce Lime juice, freshly squeezed, Not in your bar")
      .assertExists()
    compose.onNodeWithContentDescription("Lime wheel, Optional, Not in your bar").assertExists()
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `a line reads its brand before Optional and the owned words (REC-035)`() {
    val branded =
      daiquiri.copy(
        ingredients =
        listOf(
          RecipeIngredientLine("rum", 240, LineUnit.ML, null, brand = "Goslings"),
          RecipeIngredientLine(
            "lime",
            null,
            null,
            "wheel",
            optional = true,
            brand = "First",
            alternatives = listOf(LineChoice("rum", "Second")),
          ),
        ),
      )
    compose.setContent {
      HomeBarTheme { RecipeDetail(recipeState(branded, names, owned = setOf("rum"), group = null)) }
    }
    compose.onNodeWithContentDescription("2 ounces White rum, Goslings suggested, In your bar").assertExists()
    compose
      .onNodeWithContentDescription(
        "Lime or White rum wheel, First or Second suggested, Optional, In your bar",
      )
      .assertExists()
  }

  @Test
  fun `a card shows and speaks no brand (REC-018)`() {
    val branded = daiquiri.copy(ingredients = daiquiri.ingredients.map { it.copy(brand = "Goslings") })
    compose.setContent { HomeBarTheme { Catalog(loadedState().copy(recipes = listOf(branded))) } }
    compose.onAllNodesWithText("Goslings", substring = true, useUnmergedTree = true).assertCountEquals(0)
    compose.onAllNodesWithContentDescription("Goslings", substring = true).assertCountEquals(0)
  }

  @Test
  fun `one ingredient on a required and an optional line labels only the optional line`() {
    val twice =
      daiquiri.copy(
        ingredients =
        listOf(
          RecipeIngredientLine("lime", 4, null, null),
          RecipeIngredientLine("lime", null, null, "wheel", optional = true),
        ),
      )
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(twice, names, owned = setOf("lime"), group = null, eventSink = {}),
        )
      }
    }
    compose.onNodeWithContentDescription("1 Lime, In your bar").assertExists()
    compose.onNodeWithContentDescription("Lime wheel, Optional, In your bar").assertExists()
  }

  private fun detailState(unit: DisplayUnit, chosen: MutableList<DisplayUnit> = mutableListOf()) =
    recipeState(daiquiri, names, owned = setOf("rum"), group = null, unit = unit) {
      if (it is CatalogScreen.Event.UnitChosen) chosen += it.unit
    }

  @Test
  fun `the unit control is named, speaks its options and sends the choice`() {
    val chosen = mutableListOf<DisplayUnit>()
    compose.setContent { HomeBarTheme { RecipeDetail(detailState(DisplayUnit.OZ, chosen)) } }
    compose.onNodeWithContentDescription("Units").assertExists()
    compose.onNodeWithContentDescription("Milliliters").assertIsNotSelected()
    compose.onNodeWithContentDescription("Ounces").assertIsSelected()
    compose.onNodeWithContentDescription("Parts").assertIsNotSelected().performClick()
    assertEquals(listOf(DisplayUnit.PARTS), chosen)
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `a recipe with no volume lines has no unit control`() {
    val counted = daiquiri.copy(ingredients = listOf(RecipeIngredientLine("lime", 8, LineUnit.DASH, null)))
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(recipeState(counted, names, owned = null, group = null, eventSink = {}))
      }
    }
    compose.onNodeWithContentDescription("2 dashes Lime").assertExists()
    compose.onNodeWithContentDescription("Units").assertDoesNotExist()
    compose.onNodeWithContentDescription("Ounces").assertDoesNotExist()
  }

  @Test
  fun `detail lines are spoken in ounces`() {
    compose.setContent { HomeBarTheme { RecipeDetail(detailState(DisplayUnit.OZ)) } }
    compose.onNodeWithContentDescription("2 ounces White rum, In your bar").assertExists()
    compose
      .onNodeWithContentDescription("1 ounce Lime juice, freshly squeezed, Not in your bar")
      .assertExists()
  }

  @Test
  fun `each card takes its parts from its own smallest volume`() {
    val doubled =
      daiquiri.copy(
        id = "2",
        name = "Doubled",
        ingredients =
        listOf(
          RecipeIngredientLine("rum", 400, LineUnit.ML, null),
          RecipeIngredientLine("lime-juice", 100, LineUnit.ML, null),
        ),
      )
    compose.setContent {
      HomeBarTheme {
        Catalog(loadedState().copy(recipes = listOf(daiquiri, doubled), unit = DisplayUnit.PARTS))
      }
    }
    // 60 over 30 and 100 over 25: one shared base would give neither both of these.
    compose
      .onNodeWithContentDescription("2 parts White rum, 1 part Lime juice", substring = true)
      .assertExists()
    compose
      .onNodeWithContentDescription("4 parts White rum and 1 part Lime juice", substring = true)
      .assertExists()
  }

  @Test
  fun `choosing milliliters on one recipe changes every card and the next recipe opened`() {
    val graph =
      HomeBarGraph(
        CatalogSource { FixtureLoader.fixtures().read("valid-minimal.json") },
        RecordingDiagnostics(),
        FakePantryRepository(),
        InMemoryRecipePreferencesRepository(),
        openLink = {},
      )
    var back: OnBackPressedDispatcher? = null
    compose.setContent {
      HomeBarTheme {
        back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
        CircuitCompositionLocals(graph.circuit) { HomeBarRoot(rememberRootState()) }
      }
    }
    fun waitFor(description: String) = compose.waitUntil(10_000) {
      compose.onAllNodesWithContentDescription(description, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    waitFor("2 ounces White rum")
    compose.onNodeWithContentDescription("Daiquiri.", substring = true).performClick()
    waitFor("Milliliters")
    compose.onNodeWithContentDescription("Milliliters").performClick()
    waitFor("60 milliliters White rum")

    compose.runOnUiThread { back!!.onBackPressed() }
    waitFor("60 milliliters White rum")
    compose.onNodeWithContentDescription("30 milliliters Gin", substring = true).assertExists()

    compose.onNodeWithContentDescription("Negroni.", substring = true).performClick()
    waitFor("Milliliters")
    waitFor("30 milliliters Gin")
    compose.onNodeWithContentDescription("Milliliters").assertIsSelected()
  }

  private fun hasState(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

  @Test
  fun `each card's heart is its own element, named and stated, and does not open the recipe`() {
    val events = mutableListOf<CatalogScreen.Event>()
    val other = daiquiri.copy(id = "2", name = "Gimlet")
    compose.setContent {
      HomeBarTheme {
        Catalog(
          loadedState()
            .copy(recipes = listOf(daiquiri, other), favorites = setOf(other.id), eventSink = { events += it }),
        )
      }
    }
    compose.onNodeWithContentDescription("Remove Gimlet from favorites").assert(hasState("Favorite"))
    val heart = compose.onNodeWithContentDescription("Add Daiquiri to favorites")
    heart.assert(hasState("Not a favorite")).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)

    // A real touch, not the semantics action: the heart lies over the card.
    heart.performTouchInput { click() }

    assertEquals(listOf<CatalogScreen.Event>(CatalogScreen.Event.FavoriteTapped(daiquiri.id)), events)
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `a card's heart is centred on the name's first line`() {
    var fontScale by mutableStateOf(1f)
    var nameLine = 0.dp
    compose.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        HomeBarTheme {
          nameLine = with(LocalDensity.current) { CardTitleStyle.lineHeight.toDp() }
          Catalog(loadedState())
        }
      }
    }
    for (scale in listOf(1f, 2f)) {
      fontScale = scale
      compose.waitForIdle()
      val card = compose.onNodeWithContentDescription("Daiquiri.", substring = true).getUnclippedBoundsInRoot()
      val heart = compose.onNodeWithContentDescription("Add Daiquiri to favorites").getUnclippedBoundsInRoot()
      // The card's inset, then half of the name's first line.
      val expected = card.top + RecipeCardSize.Inset + nameLine / 2
      val centre = (heart.top + heart.bottom) / 2
      assertTrue("at $scale: $centre, not $expected", (centre - expected).value in -1f..1f)
    }
  }

  @Test
  fun `the Filter button says how many are on and opens the sheet`() {
    var filter by mutableStateOf(RecipeFilter())
    val events = mutableListOf<CatalogScreen.Event>()
    compose.setContent {
      HomeBarTheme { Catalog(loadedState().copy(filter = filter, total = 3, eventSink = { events += it })) }
    }
    val button = compose.onNode(hasText("Filter") and hasClickAction())
    button.assert(hasState("None on")).assertHeightIsAtLeast(40.dp).performClick()
    filter = RecipeFilter(favoritesOnly = true, liquors = setOf("Gin"))
    button.assert(hasState("2 on"))
    // The count is only spoken, and clearing is offered under "No matches" alone (REC-094).
    compose.onNodeWithText("Showing", substring = true).assertDoesNotExist()
    compose.onNodeWithText("Clear filters").assertDoesNotExist()
    assertEquals(
      listOf<CatalogScreen.Event>(CatalogScreen.Event.FiltersOpened),
      events.filterNot { it is CatalogScreen.Event.PaneCountChanged },
    )
  }

  @Test
  fun `the count is announced when it changes, and only with a filter or search on`() {
    lateinit var accessibility: AccessibilityManager
    var state by mutableStateOf(loadedState().copy(total = 3))
    compose.setContent {
      accessibility = LocalContext.current.getSystemService(AccessibilityManager::class.java)
      HomeBarTheme { Catalog(state) }
    }
    compose.waitForIdle()
    shadowOf(accessibility).setEnabled(true)
    @Suppress("DEPRECATION")
    fun announced() = shadowOf(accessibility).sentAccessibilityEvents
      .filter { it.eventType == AccessibilityEvent.TYPE_ANNOUNCEMENT }
      .map { it.text.joinToString() }

    fun show(next: CatalogScreen.State.Loaded) {
      state = next
      compose.waitForIdle()
    }
    // The catalog grows with nothing on.
    show(state.copy(total = 4))
    assertEquals(emptyList<String>(), announced())
    show(state.copy(filter = RecipeFilter(liquors = setOf("Gin"))))
    assertEquals(listOf("Showing 1 of 4 recipes"), announced())
    // Another choice that leaves the same count.
    show(state.copy(filter = RecipeFilter(liquors = setOf("Gin", "Vodka"))))
    assertEquals(listOf("Showing 1 of 4 recipes"), announced())
    show(state.copy(recipes = emptyList()))
    assertEquals(listOf("Showing 1 of 4 recipes", "Showing 0 of 4 recipes"), announced())
    show(state.copy(filter = RecipeFilter(), recipes = listOf(daiquiri)))
    assertEquals(2, announced().size)
    show(state.copy(search = "daiq"))
    assertEquals("Showing 1 of 4 recipes", announced().last())
    assertEquals(3, announced().size)
  }

  @Test
  fun `with nothing to show the filter gives the empty note and stays reachable`() {
    val events = mutableListOf<CatalogScreen.Event>()
    compose.setContent {
      HomeBarTheme {
        Catalog(
          loadedState().copy(
            recipes = emptyList(),
            total = 1,
            filter = RecipeFilter(favoritesOnly = true),
            nothingListed = NothingListed.NO_FAVORITES,
            eventSink = { events += it },
          ),
        )
      }
    }
    compose.onNodeWithText("No favorites yet", substring = true).assertExists()
    compose.onNodeWithText("Tap the heart on a recipe to add it here.", substring = true).assertExists()
    compose.onNode(hasText("Filter") and hasClickAction()).performClick()
    assertEquals(
      listOf<CatalogScreen.Event>(CatalogScreen.Event.FiltersOpened),
      events.filterNot { it is CatalogScreen.Event.PaneCountChanged },
    )
    compose.assertSomethingScrollsVertically()
  }

  @Test
  fun `filters that list nothing announce it and offer to clear`() {
    val events = mutableListOf<CatalogScreen.Event>()
    compose.setContent {
      HomeBarTheme {
        Catalog(
          loadedState().copy(
            recipes = emptyList(),
            total = 1,
            filter = RecipeFilter(liquors = setOf("Gin")),
            nothingListed = NothingListed.NO_MATCHES,
            eventSink = { events += it },
          ),
        )
      }
    }
    assertAnnounced("No matches. No recipes match the current search and filters.", LiveRegionMode.Polite)
    compose.onNode(hasText("Clear filters") and hasClickAction()).performScrollTo().performClick()
    assertTrue(CatalogScreen.Event.FiltersCleared in events)
  }

  @Test
  fun `the empty note stands under the notices and next bottles, not instead of them`() {
    // Rum owned: the Daiquiri is one bottle away. The filter then leaves no recipe to list.
    val match = MatchEngine.match(daiquiriIngredients, listOf(daiquiri), setOf("rum"))
    compose.setContent {
      HomeBarTheme {
        Catalog(
          loadedState()
            .copy(
              recipes = emptyList(),
              match = match.copy(oneAway = emptyList()),
              filter = RecipeFilter(favoritesOnly = true),
              nothingListed = NothingListed.NO_FAVORITES,
              pantryNotice = true,
              emptyPantry = true,
            ),
        )
      }
    }
    compose
      .onNodeWithContentDescription("Error. Couldn't refresh your bar, so these groups may be out of date.")
      .assertIsDisplayed()
    compose.onNodeWithText("Mark what you own", substring = true).assertIsDisplayed()
    compose.onNodeWithText("Worth buying next").assertIsDisplayed()
    compose.onNodeWithText("Finishes 1 drink", substring = true).assertIsDisplayed()
    compose.onNodeWithText("No favorites yet", substring = true).assertIsDisplayed()
    compose.onNodeWithText("Filter").assertIsDisplayed()
  }

  // ---- The filter sheet (REC-090) ----

  private val sheet =
    FilterSheet(
      choices = RecipeFilter(liquors = setOf("Gin")),
      query = "",
      liquors = listOf(Liquor("Gin", 0x45C1DE), Liquor("Vodka", 0x78B4FA)),
      ingredients = listOf(Ingredient("lime", "Lime juice", IngredientCategory.JUICE)),
      shownCount = 1,
    )

  @Test
  fun `the sheet names every control, says what is chosen and sends each choice`() {
    val events = mutableListOf<CatalogScreen.Event>()
    compose.setContent {
      HomeBarTheme { Catalog(loadedState().copy(sheet = sheet, eventSink = { events += it })) }
    }
    compose.onNodeWithContentDescription("Gin, liquor").assertIsSelected().assertHeightIsAtLeast(48.dp).performClick()
    compose.onNodeWithContentDescription("Vodka, liquor").assertIsNotSelected()
    compose.onNodeWithContentDescription("Lime juice, ingredient").assertIsNotSelected().performClick()
    compose.onNode(hasText("Favorites") and isToggleable()).assertIsOff().performClick()
    compose.onNodeWithText("Clear all").performClick()
    compose.assertNothingAnnouncedIsUnlabelled()
    assertEquals(
      listOf(
        CatalogScreen.Event.LiquorChoiceToggled("Gin"),
        CatalogScreen.Event.IngredientChoiceToggled("lime"),
        CatalogScreen.Event.FavoritesChoiceToggled,
        CatalogScreen.Event.ChoicesCleared,
      ),
      events.filterNot { it is CatalogScreen.Event.PaneCountChanged },
    )
    // Cancel and Show slide the sheet away first.
    compose.onNodeWithText("Show 1 drink").assertIsDisplayed().performClick()
    compose.waitForIdle()
    assertTrue(CatalogScreen.Event.ShowTapped in events)
  }

  @Test
  fun `the sheet keeps its title, its actions and Show in view at the largest text`() {
    compose.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
        HomeBarTheme { FilterSheetContent(sheet.copy(shownCount = 105), hinge = null, send = {}) }
      }
    }
    for (words in listOf("Cancel", "Filters", "Clear all", "Show 105 drinks")) {
      compose.onNodeWithText(words).assertIsDisplayed()
    }
  }

  @Test
  fun `each section's heading says how its choices combine, as one heading`() {
    compose.setContent { HomeBarTheme { FilterSheetContent(sheet, hinge = null, send = {}) } }
    for (spoken in listOf("Liquors, any of these", "Ingredients, all of these")) {
      compose.onNodeWithContentDescription(spoken).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }
    for (part in listOf("Liquors", "Ingredients", "any of these", "all of these")) {
      compose.onNodeWithText(part, substring = true).assertDoesNotExist()
    }
  }

  @Test
  fun `a search that finds no ingredient says so`() {
    compose.setContent {
      HomeBarTheme { FilterSheetContent(sheet.copy(query = "zzz", ingredients = emptyList()), hinge = null, send = {}) }
    }
    compose.onNodeWithText("No ingredients match the current search.").assertExists()
  }

  @Test
  fun `the detail heart says what it does and which way it is`() {
    var favorite by mutableStateOf(false)
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          detailState(DisplayUnit.ML)
            .copy(favorites = if (favorite) setOf(daiquiri.id) else emptySet(), eventSink = { favorite = !favorite }),
        )
      }
    }
    val add = compose.onNodeWithContentDescription("Add to favorites")
    add.assert(hasState("Not a favorite")).assertWidthIsAtLeast(48.dp).performClick()
    compose.onNodeWithContentDescription("Remove from favorites").assert(hasState("Favorite"))
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `favorites from a row and a detail filter the list, and the filter survives a visit`() {
    val preferences = InMemoryRecipePreferencesRepository()
    val graph =
      HomeBarGraph(
        CatalogSource { FixtureLoader.fixtures().read("valid-minimal.json") },
        RecordingDiagnostics(),
        FakePantryRepository(),
        preferences,
        openLink = {},
      )
    var back: OnBackPressedDispatcher? = null
    compose.setContent {
      HomeBarTheme {
        back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
        CircuitCompositionLocals(graph.circuit) { HomeBarRoot(rememberRootState()) }
      }
    }
    fun waitFor(description: String) = compose.waitUntil(10_000) {
      compose.onAllNodesWithContentDescription(description, substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    fun open(name: String) = compose.onNodeWithContentDescription("$name.", substring = true).performClick()
    fun goBack() = compose.runOnUiThread { back!!.onBackPressed() }

    waitFor("Add Negroni to favorites")
    compose.onNodeWithContentDescription("Add Negroni to favorites").performClick()
    waitFor("Remove Negroni from favorites")

    compose.onNodeWithText("Filter").performClick()
    compose.onNode(hasText("Favorites") and isToggleable()).performClick()
    compose.onNodeWithText("Show 1 drink").performClick()
    compose.waitForIdle()
    compose.onNodeWithContentDescription("Daiquiri.", substring = true).assertDoesNotExist()

    // Unfavoriting on the detail leaves it open; the list is then empty behind it.
    open("Negroni")
    waitFor("Remove from favorites")
    compose.onNodeWithContentDescription("Remove from favorites").performClick()
    waitFor("Add to favorites")
    compose.onNode(hasText("Negroni")).assertExists()

    goBack()
    compose.waitUntil(10_000) { compose.onAllNodesWithText("No favorites yet").fetchSemanticsNodes().isNotEmpty() }
    compose.onNode(hasText("Filter") and hasClickAction()).assert(hasState("1 on")).performClick()
    compose.onNode(hasText("Favorites") and isToggleable()).assertIsOn().performClick()
    compose.onNodeWithText("Show 2 drinks").performClick()
    waitFor("Add Daiquiri to favorites")
    waitFor("Add Negroni to favorites")
  }

  @Test
  fun `a card and an unread detail line speak milliliters`() {
    var detail by mutableStateOf(false)
    compose.setContent {
      HomeBarTheme {
        if (detail) {
          RecipeDetail(
            recipeState(
              daiquiri,
              names,
              owned = null,
              group = null,
              unit = DisplayUnit.ML,
              eventSink = {},
            ),
          )
        } else {
          Catalog(loadedState().copy(unit = DisplayUnit.ML))
        }
      }
    }
    compose.onNodeWithContentDescription("60 milliliters White rum", substring = true).assertExists()
    detail = true
    compose.onNodeWithContentDescription("60 milliliters White rum").assertExists()
  }

  @Test
  fun `an optional line is spoken as optional while the pantry is unread`() {
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(daiquiri, names, owned = null, group = null, eventSink = {}),
        )
      }
    }
    // Exact matches: nothing about ownership is said, and only the optional line says Optional.
    compose.onNodeWithContentDescription("Lime wheel, Optional").assertExists()
    compose.onNodeWithContentDescription("2 ounces White rum").assertExists()
  }

  @Test
  fun `recipe detail loaded labels everything a reader stops on`() {
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            daiquiri,
            names,
            owned = null,
            group = null,
            eventSink = {},
          ),
        )
      }
    }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  // ---- 009: the source line on detail (REC-056, REC-057; none on cards, REC-018) ----

  @Test
  fun `the source is one plain element and the last on detail, with steps and without`() {
    // Inline: every shipped recipe has steps, and a source with a link.
    var recipe by mutableStateOf(daiquiri)
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            recipe,
            names,
            owned = emptySet(),
            group = MatchGroup.NOT_YET,
            eventSink = {},
          ),
        )
      }
    }
    for (steps in listOf(daiquiri.steps, emptyList())) {
      recipe = daiquiri.copy(steps = steps)
      compose.waitForIdle()
      compose.onAllNodesWithContentDescription("Source, HomeBar").assertCountEquals(1)
      compose
        .onNodeWithContentDescription("Source, HomeBar")
        .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))
      compose.assertIsLastOnScreen("Source, HomeBar")
    }
  }

  @Test
  fun `a shipped recipe's source is a link and the last on detail`() {
    val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    fun named(name: String) = shipped.recipes.single { it.name == name }
    var recipe by mutableStateOf(named("Daiquiri"))
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            recipe,
            shipped.ingredientNames,
            owned = emptySet(),
            group = MatchGroup.NOT_YET,
            eventSink = {},
          ),
        )
      }
    }
    val words = "Source, IBA Official Cocktails, 2023"
    for (name in listOf("Daiquiri", "Old Fashioned")) {
      recipe = named(name)
      compose.waitForIdle()
      compose.onAllNodesWithContentDescription(words).assertCountEquals(1)
      compose
        .onNodeWithContentDescription(words)
        .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
        .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))
      compose.assertIsLastOnScreen(words)
    }
  }

  @Test
  fun `a source with all three fields is read with commas`() {
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            daiquiri.copy(source = fullSource),
            names,
            owned = null,
            group = null,
            eventSink = {},
          ),
        )
      }
    }
    compose
      .onAllNodesWithContentDescription("Source, IBA Official Cocktails, 2023, The Unforgettables")
      .assertCountEquals(1)
  }

  @Test
  fun `a linked source is one element with the same words, an action and room to tap`() {
    val recipe = daiquiri.copy(source = fullSource.copy(url = "https://iba-world.com"))
    val events = mutableListOf<CatalogScreen.Event>()
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(recipe, names, owned = null, group = null, eventSink = { events += it }),
        )
      }
    }
    val words = "Source, IBA Official Cocktails, 2023, The Unforgettables"
    compose.onAllNodesWithContentDescription(words).assertCountEquals(1)
    compose
      .onNodeWithContentDescription(words)
      .assert(
        SemanticsMatcher("is clicked to open link") {
          it.config.getOrNull(SemanticsActions.OnClick)?.label == "open link"
        },
      )
      .assertHeightIsAtLeast(48.dp)
      .performScrollTo()
      .performClick()
    assertEquals(listOf<CatalogScreen.Event>(CatalogScreen.Event.SourceTapped), events)
    compose.assertIsLastOnScreen(words)
  }

  @Test
  fun `a recipe with no source has no element that mentions one`() {
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            daiquiri.copy(source = null),
            names,
            owned = null,
            group = null,
            eventSink = {},
          ),
        )
      }
    }
    compose.onNodeWithContentDescription("Step 1.", substring = true).assertExists()
    compose.onAllNodesWithContentDescription("Source", substring = true).assertCountEquals(0)
    compose.onAllNodesWithText("Source", substring = true, useUnmergedTree = true).assertCountEquals(0)
  }

  @Test
  fun `no element of the recipe list mentions the source`() {
    val recipe = daiquiri.copy(source = fullSource)
    var state by mutableStateOf(loadedState().copy(recipes = listOf(recipe)))
    compose.setContent { HomeBarTheme { Catalog(state) } }
    val grouped = state.copy(match = MatchEngine.match(daiquiriIngredients, listOf(recipe), setOf("rum")))
    for (next in listOf(state, grouped)) {
      state = next
      compose.waitForIdle()
      compose.onNodeWithContentDescription("Daiquiri.", substring = true).assertExists()
      val mentions =
        compose
          .onAllNodes(
            SemanticsMatcher("mentions the source") { node ->
              val spoken = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
              val shown = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
              (spoken + shown).any { said ->
                listOf("Source", "IBA", "2023", "Unforgettables").any { it in said }
              }
            },
            useUnmergedTree = true,
          )
          .fetchSemanticsNodes()
      assertTrue("The list mentions the source: ${mentions.map { it.config }}", mentions.isEmpty())
    }
  }

  // ---- SHL-032: content that outgrows the viewport stays reachable ----

  @Test
  fun `every full-screen state can scroll`() {
    // A proxy for "not clipped", and the strongest form available here: Robolectric does no
    // real text layout, so overflow cannot be measured (a probe had Text("Hi") report a width
    // of 2px and visual overflow at font scale 1.0). What *is* checkable is that content which
    // outgrows the viewport can still be reached, which is the operable half of SHL-033 and the
    // exact defect found on iOS, where the empty and error states were unscrollable.
    //
    // Loading is exempt on purpose: its placeholders are not content to reach.
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Empty) } }
    compose.assertSomethingScrollsVertically()
  }

  @Test
  fun `the error state can scroll`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Error) } }
    compose.assertSomethingScrollsVertically()
  }

  @Test
  fun `the loaded catalog can scroll`() {
    compose.setContent { HomeBarTheme { Catalog(loadedState()) } }
    compose.assertSomethingScrollsVertically()
  }

  @Test
  fun `recipe detail can scroll`() {
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            daiquiri,
            names,
            owned = null,
            group = null,
            eventSink = {},
          ),
        )
      }
    }
    compose.assertSomethingScrollsVertically()
  }

  // ---- 002: the ingredient list (T047, PAN-009) ----

  @Test
  fun `ingredients loading state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Loading) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `ingredients empty state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Empty) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `ingredients error state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Error) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `ingredients loaded state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Ingredients(ingredientsState()) } }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `each ingredient row is one element reading name, category`() {
    compose.setContent { HomeBarTheme { Ingredients(ingredientsState()) } }
    // One node carrying the whole label, in sentence case...
    compose.onAllNodesWithContentDescription("Gin, Spirit, not owned").assertCountEquals(1)
    compose.onAllNodesWithContentDescription("Crème de cassis, Liqueur, not owned").assertCountEquals(1)
    // ...and no separate name or category node beside it (PAN-008: not two elements).
    // (The "Spirit" category chip above the list is a control, not part of a row, so the check is
    // scoped to the row's own subtree rather than to the whole screen.)
    compose.onAllNodesWithText("Gin").assertCountEquals(0)
    compose.onNodeWithContentDescription("Gin, Spirit, not owned").onChildren().assertCountEquals(0)
  }

  @Test
  fun `an ingredient row exposes exactly one click action and no long-click`() {
    // T091a, PAN-006 to PAN-008: the row's one action is marking it owned. Asserted against the
    // live semantics tree, not by reading the view code: one click action on each row, labelled
    // with what it will do, and nothing else.
    compose.setContent { HomeBarTheme { Ingredients(ingredientsState()) } }
    compose.onAllNodesWithContentDescription("Gin, Spirit, not owned").assertCountEquals(1)
    // Scoped to rows: the search field above the list legitimately has its own long-click.
    val rows = compose.onAllNodesWithContentDescription("Gin, Spirit, not owned").fetchSemanticsNodes()
    assertTrue(rows.all { it.config.getOrNull(SemanticsActions.OnLongClick) == null })
    val label =
      compose
        .onAllNodesWithContentDescription("Gin, Spirit, not owned")
        .fetchSemanticsNodes()
        .single()
        .config
        .getOrNull(SemanticsActions.OnClick)
        ?.label
    assertEquals("Mark as owned", label)
  }

  @Test
  fun `an owned row says so and offers to unmark`() {
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            listOf(Ingredient("1", "Gin", IngredientCategory.SPIRIT)),
            owned = setOf("1"),
          ),
        )
      }
    }
    val node = compose.onAllNodesWithContentDescription("Gin, Spirit, owned").fetchSemanticsNodes().single()
    assertEquals("Mark as not owned", node.config.getOrNull(SemanticsActions.OnClick)?.label)
  }

  @Test
  fun `both row labels name the ownership state, in the words copy md fixes`() {
    // T101: only the owned reading used to be pinned, which is how a row announcing nothing about
    // being unowned survived. Exact match: a label that merely starts with the name would pass a
    // substring check.
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            listOf(
              Ingredient("1", "Gin", IngredientCategory.SPIRIT),
              Ingredient("2", "Campari", IngredientCategory.LIQUEUR),
            ),
            owned = setOf("1"),
          ),
        )
      }
    }
    compose.onAllNodesWithContentDescription("Gin, Spirit, owned").assertCountEquals(1)
    compose.onAllNodesWithContentDescription("Campari, Liqueur, not owned").assertCountEquals(1)
    // And neither row reads as the other.
    compose.onAllNodesWithContentDescription("Gin, Spirit, not owned").assertCountEquals(0)
    compose.onAllNodesWithContentDescription("Campari, Liqueur, owned").assertCountEquals(0)
  }

  @Test
  fun `one activation marks a row, with no confirmation step and no mode`() {
    // T103, PAN-044, PAN-006, PAN-007. One click on the row is one event, and nothing else appears:
    // no dialog, no new node, no selection state. The state is static here, so a node count that
    // changed after the click would be something the click itself put on screen.
    val events = mutableListOf<IngredientsScreen.Event>()
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            ingredients = listOf(Ingredient("1", "Gin", IngredientCategory.SPIRIT)),
            eventSink = { events += it },
          ),
        )
      }
    }
    val row = SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Gin, Spirit, not owned"))
    val before = compose.onAllNodes(SemanticsMatcher("any node") { true }).fetchSemanticsNodes().size

    // The row exposes the one click action and nothing else a reader could be offered.
    val config = compose.onAllNodes(row).fetchSemanticsNodes().single().config
    assertTrue(config.getOrNull(SemanticsActions.OnClick) != null)
    assertTrue(config.getOrNull(SemanticsActions.OnLongClick) == null)
    assertTrue(config.getOrNull(SemanticsActions.CustomActions).isNullOrEmpty())
    assertTrue(config.getOrNull(SemanticsActions.Dismiss) == null)
    assertTrue(config.getOrNull(SemanticsProperties.Selected) == null)

    compose.onAllNodes(row).onFirst().performClick()
    compose.waitForIdle()

    assertEquals(listOf<IngredientsScreen.Event>(IngredientsScreen.Event.ToggleOwned("1")), events)
    compose.onAllNodes(isDialog()).assertCountEquals(0)
    assertEquals(before, compose.onAllNodes(SemanticsMatcher("any node") { true }).fetchSemanticsNodes().size)
  }

  @Test
  fun `an empty bar and no matches are different messages on screen`() {
    // T105, PAN-012: both strings exist, and nothing else asserted which one is served where.
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            ingredients = emptyList(),
            criteria = FilterCriteria(ownedOnly = true),
            total = 2,
          ),
        )
      }
    }
    compose.onAllNodesWithContentDescription("Your bar is empty", substring = true).assertCountEquals(1)
    compose.onAllNodesWithContentDescription("No matches", substring = true).assertCountEquals(0)
  }

  @Test
  fun `a search that matches nothing says no matches, not that the bar is empty`() {
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            ingredients = emptyList(),
            criteria = FilterCriteria(query = "zzzz"),
            total = 2,
          ),
        )
      }
    }
    compose.onAllNodesWithContentDescription("No matches", substring = true).assertCountEquals(1)
    compose.onAllNodesWithContentDescription("Your bar is empty", substring = true).assertCountEquals(0)
  }

  @Test
  fun `ingredients empty state can scroll`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Empty) } }
    compose.assertSomethingScrollsVertically()
  }

  @Test
  fun `ingredients error state can scroll`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Error) } }
    compose.assertSomethingScrollsVertically()
  }

  @Test
  fun `the loaded ingredient list can scroll`() {
    compose.setContent { HomeBarTheme { Ingredients(ingredientsState(count = 60)) } }
    compose.assertSomethingScrollsVertically()
  }

  // ---- PAN-029: the category chips are one named group ----

  @Test
  fun `the category chips are a group named for filtering, each still its own control`() {
    val events = mutableListOf<IngredientsScreen.Event>()
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            ingredients = listOf(Ingredient("1", "Gin", IngredientCategory.SPIRIT)),
            criteria = FilterCriteria(categories = setOf(IngredientCategory.MIXER)),
            total = 1,
            eventSink = { events += it },
          ),
        )
      }
    }
    compose.onAllNodesWithContentDescription("Filter by category").assertCountEquals(1)
    val chips = compose.onNodeWithContentDescription("Filter by category").onChildren()
    val names = listOf("Spirit", "Liqueur", "Mixer", "Juice", "Syrup", "Bitters", "Garnish", "Other")
    chips.assertCountEquals(names.size)
    names.forEachIndexed { index, name ->
      chips[index].assert(hasText(name))
      if (name == "Mixer") chips[index].assertIsSelected() else chips[index].assertIsNotSelected()
      chips[index].performScrollTo().performClick()
    }
    assertEquals(
      IngredientCategory.entries.map { IngredientsScreen.Event.CategoryToggled(it) },
      events,
    )
    compose.onNodeWithText("Owned only").assert(!hasAnyAncestor(hasContentDescription("Filter by category")))
  }

  // ---- SHL-034: empty messages wait their turn, errors interrupt ----

  private fun assertAnnounced(words: String, mode: LiveRegionMode) {
    compose
      .onNodeWithContentDescription(words)
      .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, mode))
  }

  @Test
  fun `the empty recipe list announces politely`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Empty) } }
    assertAnnounced("No recipes yet. The catalog is empty.", LiveRegionMode.Polite)
  }

  @Test
  fun `the recipe list error announces assertively`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Error) } }
    assertAnnounced(
      "Error. Couldn't load recipes. Something went wrong reading the catalog.",
      LiveRegionMode.Assertive,
    )
  }

  @Test
  fun `the empty ingredient catalog announces politely`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Empty) } }
    assertAnnounced("No ingredients yet. The ingredient list is empty.", LiveRegionMode.Polite)
  }

  @Test
  fun `the ingredient list error announces assertively`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Error) } }
    assertAnnounced(
      "Error. Couldn't load ingredients. Something went wrong reading the catalog.",
      LiveRegionMode.Assertive,
    )
  }

  @Test
  fun `nothing matching announces politely`() {
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            ingredients = emptyList(),
            criteria = FilterCriteria(query = "zzzz"),
            total = 2,
          ),
        )
      }
    }
    assertAnnounced("No matches. No ingredients match the current search and filters.", LiveRegionMode.Polite)
  }

  @Test
  fun `an empty bar announces politely`() {
    compose.setContent {
      HomeBarTheme {
        Ingredients(
          IngredientsScreen.State.Loaded(
            ingredients = emptyList(),
            criteria = FilterCriteria(ownedOnly = true),
            total = 2,
          ),
        )
      }
    }
    assertAnnounced("Your bar is empty. Mark ingredients you own and they'll appear here.", LiveRegionMode.Polite)
  }

  // ---- PAN-072: Clear filters stays in reach under its two messages ----

  private fun assertClearFiltersUnderMessage(criteria: FilterCriteria, fontScale: Float, message: String) {
    val events = mutableListOf<IngredientsScreen.Event>()
    compose.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        HomeBarTheme {
          Ingredients(
            IngredientsScreen.State.Loaded(
              ingredients = emptyList(),
              criteria = criteria,
              total = 2,
              eventSink = { events.add(it) },
            ),
          )
        }
      }
    }
    // The narrowing text has one too, above (PAN-031). The message's is the last.
    val buttons = compose.onAllNodes(hasText("Clear filters") and hasClickAction())
    buttons.assertCountEquals(2)
    val button = buttons[1]
    button.performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(40.dp)
    val words = compose.onNodeWithContentDescription(message, substring = true).getUnclippedBoundsInRoot()
    assertTrue(button.getUnclippedBoundsInRoot().top >= words.bottom)
    button.performClick()
    assertEquals(listOf<IngredientsScreen.Event>(IngredientsScreen.Event.ClearFilters), events)
  }

  @Test
  fun `clear filters is in reach under no matches`() =
    assertClearFiltersUnderMessage(FilterCriteria(query = "zzzz"), 1f, "No matches")

  @Test
  fun `clear filters is in reach under no matches at the largest text size`() =
    assertClearFiltersUnderMessage(FilterCriteria(query = "zzzz"), 2f, "No matches")

  @Test
  fun `clear filters is in reach under an empty bar`() =
    assertClearFiltersUnderMessage(FilterCriteria(ownedOnly = true), 1f, "Your bar is empty")

  @Test
  fun `clear filters is in reach under an empty bar at the largest text size`() =
    assertClearFiltersUnderMessage(FilterCriteria(ownedOnly = true), 2f, "Your bar is empty")

  // ---- REC-086, PAN-071: one drawing to a message, and no stop ----

  private fun assertOneSilentDrawing(content: @Composable () -> Unit) {
    compose.setContent { HomeBarTheme { content() } }
    val drawings = compose.onAllNodesWithTag(MESSAGE_DRAWING_TAG, useUnmergedTree = true)
    drawings.assertCountEquals(1)
    val config = drawings[0].fetchSemanticsNode().config
    assertTrue(config.getOrNull(SemanticsProperties.ContentDescription) == null)
    assertTrue(config.getOrNull(SemanticsProperties.Text) == null)
    assertTrue(config.getOrNull(SemanticsActions.OnClick) == null)
  }

  @Test
  fun `the drawing over no recipes is no stop`() = assertOneSilentDrawing { Catalog(CatalogScreen.State.Empty) }

  @Test
  fun `the drawing over the recipe error is no stop`() = assertOneSilentDrawing { Catalog(CatalogScreen.State.Error) }

  @Test
  fun `the drawing over no ingredients is no stop`() =
    assertOneSilentDrawing { Ingredients(IngredientsScreen.State.Empty) }

  @Test
  fun `the drawing over the ingredient error is no stop`() =
    assertOneSilentDrawing { Ingredients(IngredientsScreen.State.Error) }

  @Test
  fun `the drawing over no matches is no stop`() = assertOneSilentDrawing {
    Ingredients(IngredientsScreen.State.Loaded(emptyList(), criteria = FilterCriteria(query = "zzzz"), total = 2))
  }

  @Test
  fun `the drawing over an empty bar is no stop`() = assertOneSilentDrawing {
    Ingredients(IngredientsScreen.State.Loaded(emptyList(), criteria = FilterCriteria(ownedOnly = true), total = 2))
  }

  // ---- PAN-073: an ingredient message takes one side of a hinge ----

  private fun assertBesideHinge(state: IngredientsScreen.State, message: String) {
    var fold: Rect? by mutableStateOf(null)
    compose.setContent { HomeBarTheme { Ingredients(state, fold = fold) } }
    val whole = compose.onRoot().getUnclippedBoundsInRoot().right
    // A hinge left of center, so the wider side is the trailing one (REC-067).
    val density = compose.density.density
    fold = Rect((100 * density).toInt(), 0, (120 * density).toInt(), (2000 * density).toInt())
    compose.waitForIdle()
    val words = compose.onNodeWithContentDescription(message, substring = true).getUnclippedBoundsInRoot()
    assertTrue("${words.left} of $whole", words.left >= 120.dp)
  }

  @Test
  fun `no ingredients takes one side of a hinge`() =
    assertBesideHinge(IngredientsScreen.State.Empty, "No ingredients yet")

  @Test
  fun `the ingredient error takes one side of a hinge`() =
    assertBesideHinge(IngredientsScreen.State.Error, "Couldn't load ingredients")

  @Test
  fun `no matches takes one side of a hinge`() = assertBesideHinge(
    IngredientsScreen.State.Loaded(emptyList(), criteria = FilterCriteria(query = "zzzz"), total = 2),
    "No matches",
  )

  @Test
  fun `an empty bar takes one side of a hinge`() = assertBesideHinge(
    IngredientsScreen.State.Loaded(emptyList(), criteria = FilterCriteria(ownedOnly = true), total = 2),
    "Your bar is empty",
  )

  // ---- REC-087, PAN-013, PAN-074, PAN-075, SHL-030: loading placeholders ----

  private fun assertOneLabelledElement(label: String) {
    val loading = compose.onNodeWithContentDescription(label)
    loading.assertIsDisplayed()
    // In the merged tree, which is what a screen reader walks, nothing is inside it.
    loading.onChildren().assertCountEquals(0)
  }

  @Test
  fun `recipe loading is one element and no placeholder is a stop`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Loading()) } }
    assertOneLabelledElement("Loading recipes")
    val cards = compose.onAllNodesWithTag(CARD_PLACEHOLDER_TAG, useUnmergedTree = true)
    assertTrue(cards.fetchSemanticsNodes().isNotEmpty())
  }

  @Test
  fun `ingredient loading is one element and no placeholder is a stop`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Loading) } }
    assertOneLabelledElement("Loading ingredients")
    assertTrue(
      compose.onAllNodesWithTag(INGREDIENT_PLACEHOLDER_TAG, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
    )
  }

  @Test
  fun `the search field and chips show disabled while the ingredients load`() {
    compose.setContent { HomeBarTheme { Ingredients(IngredientsScreen.State.Loading) } }
    compose.onNodeWithText("Search ingredients").assertIsDisplayed().assertIsNotEnabled()
    compose.onNodeWithText("Owned only").assertIsDisplayed().assertIsNotEnabled()
    compose.onNodeWithText("Spirit").assertIsDisplayed().assertIsNotEnabled()
  }

  /** The position and size, in pixels, of the first [count] nodes matching [matcher]. */
  private fun boxes(matcher: SemanticsMatcher, count: Int, unmerged: Boolean = false): List<List<Float>> {
    val nodes = compose.onAllNodes(matcher, useUnmergedTree = unmerged).fetchSemanticsNodes()
    assertTrue("${nodes.size} of $count", nodes.size >= count)
    return nodes.take(count).map {
      listOf(it.positionInRoot.x, it.positionInRoot.y, it.size.width.toFloat(), it.size.height.toFloat())
    }
  }

  /** PAN-074: each placeholder is where its tile will be. [fold] is in dp. */
  private fun assertPlaceholdersMatchTiles(fold: IntRange? = null) {
    var state: IngredientsScreen.State by mutableStateOf(IngredientsScreen.State.Loading)
    val density = compose.density.density
    val hinge =
      fold?.let { Rect((it.first * density).toInt(), 0, (it.last * density).toInt(), (2000 * density).toInt()) }
    compose.setContent { HomeBarTheme { Ingredients(state, fold = hinge) } }
    compose.waitForIdle()
    val placeholders = boxes(hasTestTag(INGREDIENT_PLACEHOLDER_TAG), 8, unmerged = true)

    state = IngredientsScreen.State.Loaded((0 until 12).map { Ingredient("$it", "Gin", IngredientCategory.SPIRIT) })
    compose.waitForIdle()
    val tiles = boxes(hasContentDescription(", not owned", substring = true), 8)

    tiles.zip(placeholders).forEach { (tile, placeholder) ->
      tile.zip(placeholder).forEach { (expected, actual) ->
        assertEquals("tile $tile, placeholder $placeholder", expected, actual, 1f)
      }
    }
  }

  @Test
  fun `ingredient placeholders are where the tiles will be on a phone`() = assertPlaceholdersMatchTiles()

  @Test
  @Config(qualifiers = "w1333dp-h800dp-mdpi")
  fun `ingredient placeholders are where the tiles will be on a wide window`() = assertPlaceholdersMatchTiles()

  @Test
  @Config(qualifiers = "w841dp-h673dp-mdpi")
  fun `ingredient placeholders are where the tiles will be beside a fold`() =
    assertPlaceholdersMatchTiles(fold = 420..440)

  /** REC-087: the cards' placeholders take the list's width and place, across. */
  private fun assertPlaceholdersTakeTheList(fold: IntRange? = null) {
    var state: CatalogScreen.State by mutableStateOf(CatalogScreen.State.Loading())
    val density = compose.density.density
    val hinge =
      fold?.let { Rect((it.first * density).toInt(), 0, (it.last * density).toInt(), (2000 * density).toInt()) }
    compose.setContent { HomeBarTheme { Catalog(state, fold = hinge) } }
    compose.waitForIdle()
    val placeholder = boxes(hasTestTag(CARD_PLACEHOLDER_TAG), 1, unmerged = true).single()

    state = loadedState()
    compose.waitForIdle()
    val card = boxes(hasContentDescription("Daiquiri.", substring = true), 1).single()

    assertEquals("left", card[0], placeholder[0], 1f)
    assertEquals("width", card[2], placeholder[2], 1f)
  }

  @Test
  fun `recipe placeholders take the list's width on a phone`() = assertPlaceholdersTakeTheList()

  @Test
  @Config(qualifiers = "w1333dp-h800dp-mdpi")
  fun `recipe placeholders take the list's column on a wide window`() = assertPlaceholdersTakeTheList()

  @Test
  @Config(qualifiers = "w841dp-h673dp-mdpi")
  fun `recipe placeholders take the list's column beside a fold`() = assertPlaceholdersTakeTheList(fold = 420..440)

  // ---- fixtures ----

  private val daiquiri =
    Recipe(
      id = "7c9e6679-7425-40de-944b-e07fc1f90ae7",
      name = "Daiquiri",
      // Deliberately long: short copy passes a clipping check for the wrong reason.
      descriptor = "Tart, bright and bracing, the three-ingredient benchmark every bar is judged by",
      source = RecipeSource("HomeBar", null, null),
      ingredients =
      listOf(
        RecipeIngredientLine("rum", 240, LineUnit.ML, null),
        RecipeIngredientLine("lime-juice", 120, LineUnit.ML, null),
        RecipeIngredientLine("lime", null, null, "wheel", optional = true),
      ),
      steps = listOf("Shake hard with plenty of ice until the tin frosts over.", "Strain."),
      updatedAt = Instant.parse("2026-01-01T00:00:00Z"),
      deletedAt = null,
      ownerId = null,
    )

  private val fullSource = RecipeSource("IBA Official Cocktails", "2023", "The Unforgettables")

  private val daiquiriIngredients =
    listOf(
      Ingredient("rum", "White rum", IngredientCategory.SPIRIT),
      Ingredient("lime-juice", "Lime juice, freshly squeezed", IngredientCategory.OTHER),
      Ingredient("lime", "Lime", IngredientCategory.GARNISH),
    )

  private val names =
    mapOf(
      "rum" to "White rum",
      "lime-juice" to "Lime juice, freshly squeezed",
      "lime" to "Lime",
    )

  private fun ingredientsState(count: Int = 0) = IngredientsScreen.State.Loaded(
    listOf(
      Ingredient("1", "Gin", IngredientCategory.SPIRIT),
      Ingredient("2", "Crème de cassis", IngredientCategory.LIQUEUR),
    ) +
      (0 until count).map {
        Ingredient("x$it", "Filler ingredient number $it", IngredientCategory.OTHER)
      },
  )

  /** The catalog's state with [recipe] open. */
  private fun recipeState(
    recipe: Recipe,
    ingredientNames: Map<String, String>,
    owned: Set<String>?,
    group: MatchGroup?,
    unit: DisplayUnit = DisplayUnit.DEFAULT,
    eventSink: (CatalogScreen.Event) -> Unit = {},
  ) = CatalogScreen.State.Loaded(
    recipes = listOf(recipe),
    ingredientNames = ingredientNames,
    selectedRecipeId = recipe.id,
    match = null,
    pantryNotice = false,
    emptyPantry = false,
    unit = unit,
    openRecipe = OpenRecipe(recipe, owned, group),
    eventSink = eventSink,
  )

  private fun loadedState() = CatalogScreen.State.Loaded(
    recipes = listOf(daiquiri),
    ingredientNames = names,
    selectedRecipeId = null,
    match = null,
    pantryNotice = false,
    emptyPantry = false,
    eventSink = {},
  )
}

/**
 * Fails if any node a screen reader would stop on carries no text and no content description.
 *
 * "Stops on" is approximated by the node exposing something to act on or report: a click
 * action, a role, or progress info. That last one is what the loading spinner published before
 * `clearAndSetSemantics` — a focusable, unlabelled node sitting beside the real label.
 */
internal fun SemanticsNodeInteractionsProvider.assertNothingAnnouncedIsUnlabelled() {
  val offenders =
    onAllNodes(
      SemanticsMatcher("is an unlabelled screen-reader stop") { node ->
        val config = node.config
        val labelled =
          config.getOrNull(SemanticsProperties.ContentDescription)?.isNotEmpty() == true ||
            config.getOrNull(SemanticsProperties.Text)?.isNotEmpty() == true
        val isStop =
          config.getOrNull(SemanticsProperties.ProgressBarRangeInfo) != null ||
            config.getOrNull(SemanticsProperties.Role) != null ||
            config.getOrNull(SemanticsActions.OnClick) != null
        isStop && !labelled
      },
    )
      .fetchSemanticsNodes()
  assertTrue(
    "Unlabelled screen-reader stops: ${offenders.map { it.config }}",
    offenders.isEmpty(),
  )
}

/**
 * Fails if any other element with something to read starts below the top of the one described
 * [description], or overlaps it. Positions are unclipped, so content scrolled out of view counts.
 */
private fun SemanticsNodeInteractionsProvider.assertIsLastOnScreen(description: String) {
  val last = onNodeWithContentDescription(description).fetchSemanticsNode()
  val later =
    onAllNodes(
      SemanticsMatcher("is read, and is not above $description") { node ->
        val read =
          node.config.getOrNull(SemanticsProperties.ContentDescription)?.isNotEmpty() == true ||
            node.config.getOrNull(SemanticsProperties.Text)?.isNotEmpty() == true
        read && node.id != last.id && node.positionInRoot.y + node.size.height > last.positionInRoot.y
      },
    )
      .fetchSemanticsNodes()
  assertTrue("Elements at or below $description: ${later.map { it.config }}", later.isEmpty())
}

/**
 * Fails if nothing on screen scrolls vertically, so content taller than the viewport would be
 * unreachable rather than merely off-screen.
 */
private fun SemanticsNodeInteractionsProvider.assertSomethingScrollsVertically() {
  val scrollable =
    onAllNodes(
      SemanticsMatcher("scrolls vertically") { node ->
        node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null
      },
    )
      .fetchSemanticsNodes()
  assertTrue("Nothing on this screen scrolls vertically", scrollable.isNotEmpty())
}
