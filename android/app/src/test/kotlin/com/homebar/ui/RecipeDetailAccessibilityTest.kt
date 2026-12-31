package com.homebar.ui

import android.graphics.Rect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.Fruit
import com.homebar.catalog.Garnish
import com.homebar.catalog.GarnishShape
import com.homebar.catalog.Glass
import com.homebar.catalog.HEADER_DRAWING_TAG
import com.homebar.catalog.HEADER_FILL_TAG
import com.homebar.catalog.LineUnit
import com.homebar.catalog.Look
import com.homebar.catalog.NOT_OWNED_MARK_TAG
import com.homebar.catalog.OWNED_MARK_TAG
import com.homebar.catalog.OpenRecipe
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeCard
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.catalog.RecipeSource
import com.homebar.catalog.shades
import com.homebar.drawing.DRAWING_HEADROOM
import com.homebar.drawing.DRAWING_WIDTH
import com.homebar.match.MatchGroup
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.rgb
import com.homebar.units.DisplayUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** The quantity control (REC-047) and the two columns (REC-050 to REC-055) as a screen reader meets them. */
// Real text measurement: the default graphics mode gives text almost no width, so nothing would wrap.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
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

  private val twoLines =
    daiquiri.copy(
      source = RecipeSource("HomeBar", null, null),
      ingredients = daiquiri.ingredients + RecipeIngredientLine("lime", 80, LineUnit.ML, null),
      steps = listOf("Shake.", "Strain."),
    )

  /** The catalog's state with [recipe] open. */
  private fun recipeState(
    recipe: Recipe,
    ingredientNames: Map<String, String>,
    owned: Set<String>?,
    group: MatchGroup?,
    quantity: Int = 1,
    eventSink: (CatalogScreen.Event) -> Unit = {},
  ) = CatalogScreen.State.Loaded(
    recipes = listOf(recipe),
    ingredientNames = ingredientNames,
    selectedRecipeId = recipe.id,
    match = null,
    pantryNotice = false,
    emptyPantry = false,
    openRecipe = OpenRecipe(recipe, owned, group, quantity),
    eventSink = eventSink,
  )

  private fun show(recipe: Recipe, fontScale: Float = 1f) {
    compose.setContent {
      val density = LocalDensity.current.density
      CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
        HomeBarTheme {
          RecipeDetail(
            recipeState(
              recipe,
              mapOf("rum" to "White rum", "lime" to "Lime juice"),
              owned = null,
              group = null,
              eventSink = {},
            ),
          )
        }
      }
    }
  }

  /** A recipe whose lines outside the columns are each longer than a column, to be laid out twice. */
  private val wordy =
    twoLines.copy(
      name = "A Daiquiri " + "with a very long name ".repeat(4),
      descriptor = "Tart, bright and bracing. ".repeat(12),
      source = RecipeSource("A very long source name ".repeat(6), null, null),
    )

  @Test
  @Config(sdk = [35], qualifiers = "w1333dp-h800dp-hdpi")
  fun `at a hinge the lines outside the columns stay within the leading one`() {
    var fold by mutableStateOf<Rect?>(null)
    compose.setContent {
      val density = LocalDensity.current.density
      // Twice the text size, so that even the short status line is longer than the column.
      CompositionLocalProvider(LocalDensity provides Density(density, 2f)) {
        HomeBarTheme {
          RecipeDetail(
            recipeState(
              wordy,
              mapOf("rum" to "White rum", "lime" to "Lime juice"),
              owned = emptySet(),
              group = MatchGroup.NOT_YET,
              eventSink = {},
            ),
            fold = fold,
          )
        }
      }
    }
    val outside =
      mapOf(
        "name" to hasText(wordy.name),
        "descriptor" to hasText(wordy.descriptor),
        "status" to hasText("You need three or more ingredients"),
        "source" to hasContentDescription("Source, ${wordy.source?.name}"),
      )

    fun rightEdges() = outside.mapValues { compose.onNode(it.value).getUnclippedBoundsInRoot().right }

    // With no hinge the width splits the columns, at 638.5 dp each, and these lines run past that.
    val leadingByWidth = 16.dp + 638.5.dp
    assertTrue("${rightEdges()}", rightEdges().getValue("descriptor") > leadingByWidth)

    // A hinge from 400 to 420 dp into the content, which starts after 16 dp of padding; hdpi is 1.5 px per dp.
    fold = Rect((416 * 1.5).toInt(), 0, (436 * 1.5).toInt(), 1200)
    compose.waitForIdle()
    val edges = rightEdges()
    for ((line, right) in edges) assertTrue("$line passes the hinge: $edges", right <= 416.5.dp)
    // And the columns did split at it.
    assertTrue(bounds("Step 1. Shake.").left >= 436.dp - 0.5.dp)
  }

  private fun bounds(description: String) = compose.onNodeWithContentDescription(description).getUnclippedBoundsInRoot()

  @Test
  @Config(sdk = [35], qualifiers = "w1333dp-h800dp-hdpi")
  fun `on a wide area every ingredient is read before the first step, beside it`() {
    show(twoLines)
    val read =
      compose
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
        .fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.ContentDescription].first() }
    val firstStep = read.indexOfFirst { it.startsWith("Step 1.") }
    assertTrue("no first step in $read", firstStep >= 0)
    for (line in listOf("2 ounces White rum", "three quarters of an ounce Lime juice")) {
      assertTrue("$line is not before the steps in $read", read.indexOf(line) in 0 until firstStep)
    }

    // One traversal group for each column, so TalkBack does not read across them.
    val isGroup = SemanticsMatcher.expectValue(SemanticsProperties.IsTraversalGroup, true)
    compose.onNodeWithContentDescription("2 ounces White rum").assert(hasAnyAncestor(isGroup))
    compose.onNodeWithContentDescription("Step 1. Shake.").assert(hasAnyAncestor(isGroup))

    val line = bounds("2 ounces White rum")
    val step = bounds("Step 1. Shake.")
    assertTrue("the step is not beside the line: $line, $step", step.left >= line.right)
    // The source spans both columns, below them.
    val source = bounds("Source, HomeBar")
    assertTrue(source.top >= bounds("Step 2. Strain.").bottom)
    assertTrue(source.top >= bounds("three quarters of an ounce Lime juice").bottom)
  }

  @Test
  @Config(sdk = [35], qualifiers = "w1333dp-h800dp-hdpi")
  fun `on a wide area the unit control is only as wide as its options need`() {
    show(twoLines)
    val units = bounds("Units")
    val root = compose.onRoot().getUnclippedBoundsInRoot()
    // A quarter of the screen is half a column, so a control that filled its column fails.
    assertTrue("$units in $root", units.right - units.left < (root.right - root.left) / 4)
  }

  @Test
  fun `at the normal text size on a phone the quantity is beside the unit control`() {
    show(twoLines)
    assertTrue("${bounds("Quantity")} ${bounds("Units")}", bounds("Quantity").left >= bounds("Units").right)
  }

  @Test
  fun `at twice the text size on a phone the quantity wraps below the unit control`() {
    show(twoLines, fontScale = 2f)
    assertTrue(bounds("Quantity").top >= bounds("Units").bottom)
  }

  @Test
  @Config(sdk = [35], qualifiers = "w1333dp-h800dp-hdpi")
  fun `a recipe with no steps keeps the leading column and shows no Steps heading`() {
    show(twoLines.copy(steps = emptyList()))
    compose.onNodeWithText("Ingredients").assertExists()
    compose.onNodeWithText("Steps").assertDoesNotExist()
    val root = compose.onRoot().getUnclippedBoundsInRoot()
    assertTrue(bounds("2 ounces White rum").right <= root.right / 2)
  }

  /** A loaded detail whose quantity follows the two buttons. */
  private fun showDetail() {
    var quantity by mutableIntStateOf(1)
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(
          recipeState(
            daiquiri,
            mapOf("rum" to "White rum"),
            owned = null,
            group = null,
            quantity = quantity,
            eventSink = {
              when (it) {
                CatalogScreen.Event.QuantityDecreased -> quantity--
                CatalogScreen.Event.QuantityIncreased -> quantity++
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

  /** A recipe with an owned line, a line not owned and every part of the screen. */
  private fun showAll(
    fontScale: Float = 1f,
    owned: Set<String>? = setOf("rum"),
    group: MatchGroup? = MatchGroup.ONE_AWAY,
  ) {
    compose.setContent {
      val density = LocalDensity.current.density
      CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
        HomeBarTheme {
          RecipeDetail(
            recipeState(
              twoLines,
              mapOf("rum" to "White rum", "lime" to "Lime juice"),
              owned = owned,
              group = group,
            ),
          )
        }
      }
    }
  }

  @Test
  fun `the screen reads in the order it always has`() {
    showAll()
    val read =
      compose.onRoot().fetchSemanticsNode().let { root ->
        fun walk(node: SemanticsNode): List<String> = listOfNotNull(
          node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
            ?: node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text,
        ) + node.children.flatMap(::walk)
        walk(root)
      }
    val expected =
      listOf(
        "Daiquiri",
        "Tart and bright",
        "You need one more ingredient",
        "Ingredients",
        "Units",
        "Quantity",
        "2 ounces White rum, In your bar",
        "three quarters of an ounce Lime juice, Not in your bar",
        "Steps",
        "Step 1. Shake.",
        "Step 2. Strain.",
        "Source, HomeBar",
      )
    assertEquals(expected, read.filter { it in expected })
    compose.onNodeWithText("Daiquiri").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
  }

  @Test
  fun `the way back and the heart are large enough to tap`() {
    showAll()
    for (name in listOf("Back to recipes", "Add to favorites")) {
      compose
        .onNodeWithContentDescription(name)
        .assertTouchWidthIsEqualTo(48.dp)
        .assertTouchHeightIsEqualTo(48.dp)
    }
  }

  private fun tagged(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true)

  @Test
  fun `the header drawing is no stop`() {
    showAll()
    tagged(HEADER_DRAWING_TAG).assertCountEquals(1)
    val drawing = tagged(HEADER_DRAWING_TAG)[0].fetchSemanticsNode()
    assertEquals(listOf(SemanticsProperties.TestTag), drawing.config.map { it.key })
    assertTrue(drawing.children.isEmpty())
  }

  @Test
  fun `there is no drawing from a font scale of one and a half`() {
    var fontScale by mutableStateOf(1.3f)
    compose.setContent {
      val density = LocalDensity.current.density
      CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
        HomeBarTheme { RecipeDetail(recipeState(daiquiri, mapOf("rum" to "White rum"), null, null)) }
      }
    }
    tagged(HEADER_DRAWING_TAG).assertCountEquals(1)
    for (large in listOf(1.5f, 2f)) {
      fontScale = large
      compose.waitForIdle()
      tagged(HEADER_DRAWING_TAG).assertCountEquals(0)
    }
  }

  @Test
  fun `no row has a mark while the owned set is unread`() {
    showAll(owned = null, group = null)
    tagged(OWNED_MARK_TAG).assertCountEquals(0)
    tagged(NOT_OWNED_MARK_TAG).assertCountEquals(0)
    compose.onNodeWithContentDescription("2 ounces White rum").assertExists()
  }

  @Test
  fun `once the owned set is read each row has its mark`() {
    showAll()
    tagged(OWNED_MARK_TAG).assertCountEquals(1)
    tagged(NOT_OWNED_MARK_TAG).assertCountEquals(1)
  }

  @Test
  fun `with one pane the status sits across the edge of the header`() {
    showAll()
    val header = tagged(HEADER_FILL_TAG)[0].getUnclippedBoundsInRoot()
    val status = compose.onNodeWithText("You need one more ingredient").getUnclippedBoundsInRoot()
    assertTrue("$status over $header", status.top < header.bottom && status.bottom > header.bottom)
  }

  @Test
  fun `at a large font scale the status is inside the header`() {
    showAll(fontScale = 2f)
    val header = tagged(HEADER_FILL_TAG)[0].getUnclippedBoundsInRoot()
    val status = compose.onNodeWithText("You need one more ingredient").getUnclippedBoundsInRoot()
    assertTrue("$status in $header", status.bottom < header.bottom)
  }

  /** REC-082: at rest the drawing, with the room a leaf tip takes above it, is clear of both buttons. */
  private fun assertDrawingClearOfButtons(showsBack: Boolean) {
    var recipe by mutableStateOf(daiquiri)
    compose.setContent {
      HomeBarTheme {
        RecipeDetail(recipeState(recipe, mapOf("rum" to "White rum"), null, null), showsBack = showsBack)
      }
    }
    val buttons = listOfNotNull("Back to recipes".takeIf { showsBack }, "Add to favorites")
    val garnishes =
      listOf(Garnish(GarnishShape.CELERY), Garnish(GarnishShape.MINT), Garnish(GarnishShape.PEEL, Fruit.LEMON))
    for (garnish in garnishes) {
      for (name in listOf("Daiquiri", "Hemingway Daiquiri Boulevardier")) {
        recipe = daiquiri.copy(name = name, look = Look(Glass.HIGHBALL, listOf(garnish), 0xD32F4A))
        compose.waitForIdle()
        val drawing = tagged(HEADER_DRAWING_TAG)[0].getUnclippedBoundsInRoot()
        val leafTip = drawing.top - (drawing.right - drawing.left) * (DRAWING_HEADROOM / DRAWING_WIDTH)
        for (button in buttons) {
          val it = bounds(button)
          val clear = leafTip >= it.bottom || drawing.left >= it.right || drawing.right <= it.left
          assertTrue("$garnish under $button: $drawing, $it", clear)
        }
      }
    }
  }

  @Test
  fun `at rest no drawing is under either button on a phone`() = assertDrawingClearOfButtons(showsBack = true)

  @Test
  @Config(sdk = [35], qualifiers = "w320dp-h640dp-xhdpi")
  fun `nor on a narrow phone`() = assertDrawingClearOfButtons(showsBack = true)

  @Test
  @Config(sdk = [35], qualifiers = "w393dp-h800dp-xxhdpi")
  fun `nor in a pane beside the list`() = assertDrawingClearOfButtons(showsBack = false)

  @Test
  @Config(sdk = [35], qualifiers = "w833dp-h800dp-hdpi")
  fun `nor in a wide pane`() = assertDrawingClearOfButtons(showsBack = false)

  /** Whether the header's fill covers its two bottom corners, or they are rounded off (REC-080). */
  private fun bottomCornersFilled(): List<Boolean> {
    val pixels = tagged(HEADER_FILL_TAG)[0].captureToImage().toPixelMap()
    val header = rgb(daiquiri.look.shades.light.header).toArgb()
    return listOf(0, pixels.width - 1).map { pixels[it, pixels.height - 1].toArgb() == header }
  }

  @Test
  fun `with one pane the header ends in a straight edge across the screen`() {
    showAll()
    val fill = tagged(HEADER_FILL_TAG)[0].getUnclippedBoundsInRoot()
    val root = compose.onRoot().getUnclippedBoundsInRoot()
    assertEquals(root.left, fill.left)
    assertEquals(root.right, fill.right)
    assertEquals(listOf(true, true), bottomCornersFilled())
  }

  @Test
  fun `beside the list the header keeps its round corners`() {
    compose.setContent {
      HomeBarTheme { RecipeDetail(recipeState(daiquiri, mapOf("rum" to "White rum"), null, null), showsBack = false) }
    }
    assertEquals(listOf(false, false), bottomCornersFilled())
  }

  @Test
  fun `a card's heart is large enough to tap and says its state, favorite or not`() {
    var isFavorite by mutableStateOf(false)
    compose.setContent {
      HomeBarTheme {
        RecipeCard(
          daiquiri,
          mapOf("rum" to "White rum"),
          DisplayUnit.OZ,
          nearMiss = null,
          isFavorite = isFavorite,
          isSelected = false,
          onFavorite = {},
        ) {}
      }
    }
    for ((favorite, label, state) in listOf(
      Triple(false, "Add Daiquiri to favorites", "Not a favorite"),
      Triple(true, "Remove Daiquiri from favorites", "Favorite"),
    )) {
      isFavorite = favorite
      compose.waitForIdle()
      compose
        .onNodeWithContentDescription(label)
        .assert(value(state))
        .assertTouchWidthIsEqualTo(48.dp)
        .assertTouchHeightIsEqualTo(48.dp)
    }
  }
}
