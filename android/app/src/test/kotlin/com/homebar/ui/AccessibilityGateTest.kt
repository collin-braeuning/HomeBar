package com.homebar.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeDetailScreen
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.Ingredients
import com.homebar.ingredients.IngredientsScreen
import com.homebar.theme.HomeBarTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The gate for SC-007 ("no element announced as unlabelled") and FR-014/SC-003 (legible at the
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
@RunWith(RobolectricTestRunner::class)
// A realistic phone, not a generous one: Robolectric's default display is small enough that
// every text node reports overflow, which would make the clipping assertions meaningless. These
// are roughly a Pixel 8's dimensions, so a failure here is a failure a person would see.
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AccessibilityGateTest {

  @get:Rule val compose = createComposeRule()

  // ---- SC-007: nothing a screen reader stops on may be unlabelled ----

  @Test
  fun `catalog loading state labels everything a reader stops on`() {
    compose.setContent { HomeBarTheme { Catalog(CatalogScreen.State.Loading) } }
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
  fun `recipe detail labels everything a reader stops on, in every state`() {
    // Loading and Unavailable carry a back arrow and little else, so an unlabelled control
    // there would leave a reader with nothing to act on.
    compose.setContent {
      HomeBarTheme { RecipeDetail(RecipeDetailScreen.State.Loading(eventSink = {})) }
    }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `recipe detail loaded labels everything a reader stops on`() {
    compose.setContent {
      HomeBarTheme { RecipeDetail(RecipeDetailScreen.State.Loaded(daiquiri, names, eventSink = {})) }
    }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  @Test
  fun `recipe detail unavailable labels everything a reader stops on`() {
    compose.setContent {
      HomeBarTheme { RecipeDetail(RecipeDetailScreen.State.Unavailable(eventSink = {})) }
    }
    compose.assertNothingAnnouncedIsUnlabelled()
  }

  // ---- FR-014 / SC-003: content that outgrows the viewport stays reachable ----

  @Test
  fun `every full-screen state can scroll`() {
    // A proxy for "not clipped", and the strongest form available here: Robolectric does no
    // real text layout, so overflow cannot be measured (a probe had Text("Hi") report a width
    // of 2px and visual overflow at font scale 1.0). What *is* checkable is that content which
    // outgrows the viewport can still be reached, which is the operable half of FR-014 and the
    // exact defect found on iOS, where the empty and error states were unscrollable.
    //
    // Loading is exempt on purpose: a spinner has nothing to clip.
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
      HomeBarTheme { RecipeDetail(RecipeDetailScreen.State.Loaded(daiquiri, names, eventSink = {})) }
    }
    compose.assertSomethingScrollsVertically()
  }

  @Test
  fun `the recipe-unavailable state can scroll`() {
    compose.setContent {
      HomeBarTheme { RecipeDetail(RecipeDetailScreen.State.Unavailable(eventSink = {})) }
    }
    compose.assertSomethingScrollsVertically()
  }

  // ---- 002: the ingredient list (T047, FR-026) ----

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
    compose.onAllNodesWithContentDescription("Gin, Spirit").assertCountEquals(1)
    compose.onAllNodesWithContentDescription("Crème de cassis, Liqueur").assertCountEquals(1)
    // ...and no separate name or category node beside it (FR-026: not two elements).
    // (The "Spirit" category chip above the list is a control, not part of a row, so the check is
    // scoped to the row's own subtree rather than to the whole screen.)
    compose.onAllNodesWithText("Gin").assertCountEquals(0)
    compose.onNodeWithContentDescription("Gin, Spirit").onChildren().assertCountEquals(0)
  }

  @Test
  fun `an ingredient row exposes exactly one click action and no long-click`() {
    // T091a, FR-009, FR-026, FR-030: the row's one action is marking it owned. Asserted against the
    // live semantics tree, not by reading the view code: one click action on each row, labelled
    // with what it will do, and nothing else.
    compose.setContent { HomeBarTheme { Ingredients(ingredientsState()) } }
    compose.onAllNodesWithContentDescription("Gin, Spirit").assertCountEquals(1)
    // Scoped to rows: the search field above the list legitimately has its own long-click.
    val rows = compose.onAllNodesWithContentDescription("Gin, Spirit").fetchSemanticsNodes()
    assertTrue(rows.all { it.config.getOrNull(SemanticsActions.OnLongClick) == null })
    val label =
      compose
        .onAllNodesWithContentDescription("Gin, Spirit")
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
          )
        )
      }
    }
    val node = compose.onAllNodesWithContentDescription("Gin, Spirit, owned").fetchSemanticsNodes().single()
    assertEquals("Mark as not owned", node.config.getOrNull(SemanticsActions.OnClick)?.label)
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

  // ---- fixtures ----

  private val daiquiri =
    Recipe(
      id = "7c9e6679-7425-40de-944b-e07fc1f90ae7",
      name = "Daiquiri",
      // Deliberately long: short copy passes a clipping check for the wrong reason.
      descriptor = "Tart, bright and bracing, the three-ingredient benchmark every bar is judged by",
      ingredients =
        listOf(
          RecipeIngredientLine("rum", "2 oz", null),
          RecipeIngredientLine("lime-juice", "1 oz", null),
          RecipeIngredientLine("lime", null, "wheel"),
        ),
      steps = listOf("Shake hard with plenty of ice until the tin frosts over.", "Strain."),
      updatedAt = Instant.parse("2026-01-01T00:00:00Z"),
      deletedAt = null,
      ownerId = null,
    )

  private val names =
    mapOf(
      "rum" to "White rum",
      "lime-juice" to "Lime juice, freshly squeezed",
      "lime" to "Lime",
    )

  private fun ingredientsState(count: Int = 0) =
    IngredientsScreen.State.Loaded(
      listOf(
        Ingredient("1", "Gin", IngredientCategory.SPIRIT),
        Ingredient("2", "Crème de cassis", IngredientCategory.LIQUEUR),
      ) +
        (0 until count).map {
          Ingredient("x$it", "Filler ingredient number $it", IngredientCategory.OTHER)
        }
    )

  private fun loadedState() =
    CatalogScreen.State.Loaded(
      recipes = listOf(daiquiri),
      ingredientNames = names,
      selectedRecipeId = null,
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
private fun SemanticsNodeInteractionsProvider.assertNothingAnnouncedIsUnlabelled() {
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
        }
      )
      .fetchSemanticsNodes()
  assertTrue(
    "Unlabelled screen-reader stops: ${offenders.map { it.config }}",
    offenders.isEmpty(),
  )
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
        }
      )
      .fetchSemanticsNodes()
  assertTrue("Nothing on this screen scrolls vertically", scrollable.isNotEmpty())
}
