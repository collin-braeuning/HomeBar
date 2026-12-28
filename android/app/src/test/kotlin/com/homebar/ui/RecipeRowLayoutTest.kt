package com.homebar.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.LineUnit
import com.homebar.catalog.OpenRecipe
import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.catalog.displayText
import com.homebar.theme.HomeBarTheme
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** Where the measures and names of the ingredient rows sit (REC-084). */
// Real text measurement: the default graphics mode gives text almost no width.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecipeRowLayoutTest {

  @get:Rule val compose = createComposeRule()

  private val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded

  private var state by mutableStateOf<CatalogScreen.State.Loaded?>(null)

  private fun stateOf(recipe: Recipe, names: Map<String, String>, unit: DisplayUnit, quantity: Int) =
    CatalogScreen.State.Loaded(
      recipes = listOf(recipe),
      ingredientNames = names,
      selectedRecipeId = recipe.id,
      match = null,
      pantryNotice = false,
      emptyPantry = false,
      unit = unit,
      openRecipe = OpenRecipe(recipe, owned = null, group = null, quantity = quantity),
      eventSink = {},
    )

  private fun setContent() = compose.setContent { HomeBarTheme { state?.let { RecipeDetail(it) } } }

  /** The text that is exactly [words], inside the row that reads [row]. */
  private fun textIn(row: String, words: String): SemanticsNodeInteraction = compose.onNode(
    hasText(words) and hasAnyAncestor(hasContentDescription(row, substring = true)),
    useUnmergedTree = true,
  )

  private fun left(row: String, words: String) = textIn(row, words).getUnclippedBoundsInRoot().left

  /** Every line with a measure starts its name at one place, and a line without one at the measures' edge. */
  private fun assertAligned(recipe: Recipe, unit: DisplayUnit, quantity: Int) {
    val base = MeasureFormatter.base(recipe.ingredients)
    // Each line's name as drawn, which is all of it but the measure, and its measure.
    val lines =
      recipe.ingredients.map {
        val measure = MeasureFormatter.text(it, unit, base, quantity)
        val line = it.displayText(shipped.ingredientNames, unit, base, quantity)
        line.removePrefix(measure.orEmpty()).trim() to measure
      }
    val measured = lines.filter { it.second != null }
    val unmeasured = lines.filter { it.second == null }
    assertTrue("$lines", measured.size > 1 && unmeasured.isNotEmpty())

    val names = measured.map { (name, _) -> name to left(name, name) }
    val measures = measured.map { (name, measure) -> textIn(name, measure!!).getUnclippedBoundsInRoot() }
    names.forEach { (name, at) -> assertEquals("$unit x$quantity $name", names.first().second.value, at.value, 0.5f) }

    // The column is as wide as the widest measure: the names start just after it.
    val widest = measures.maxOf { it.right - it.left }
    val column = measures.first().left + widest + PART_GAP
    assertEquals("$unit x$quantity column", column.value, names.first().second.value, 1f)

    unmeasured.forEach { (name, _) ->
      assertEquals("$unit x$quantity $name", measures.first().left.value, left(name, name).value, 0.5f)
    }
  }

  @Test
  fun `names line up after the widest measure, in every unit and quantity`() {
    val recipe = shipped.recipes.single { it.name == "Old Fashioned" }
    state = stateOf(recipe, shipped.ingredientNames, DisplayUnit.OZ, 1)
    setContent()
    for (unit in DisplayUnit.entries) {
      for (quantity in listOf(1, 4)) {
        state = stateOf(recipe, shipped.ingredientNames, unit, quantity)
        compose.waitForIdle()
        assertAligned(recipe, unit, quantity)
      }
    }
  }

  @Test
  fun `a name that wraps stays in its column`() {
    val long = "Freshly squeezed juice from the ripest limes that anyone could find at the market"
    val recipe =
      Recipe(
        id = "1",
        name = "Daiquiri",
        descriptor = "Tart",
        source = null,
        ingredients =
        listOf(
          RecipeIngredientLine("rum", 240, LineUnit.ML, null),
          RecipeIngredientLine("lime", 80, LineUnit.ML, null),
        ),
        steps = emptyList(),
        updatedAt = Instant.EPOCH,
        deletedAt = null,
        ownerId = null,
      )
    state = stateOf(recipe, mapOf("rum" to "White rum", "lime" to long), DisplayUnit.OZ, 1)
    setContent()

    val short = textIn("White rum", "White rum").getUnclippedBoundsInRoot()
    val wrapped = textIn(long, long).getUnclippedBoundsInRoot()
    // One text, more than a line tall, so every line starts at its left edge.
    assertTrue("$wrapped against $short", wrapped.bottom - wrapped.top > (short.bottom - short.top) * 1.5f)
    assertEquals(short.left.value, wrapped.left.value, 0.5f)
    assertTrue("$wrapped", wrapped.right <= 411.dp)
  }

  private companion object {
    val PART_GAP = 6.dp
  }
}
