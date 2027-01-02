package com.homebar.scenario

import com.homebar.catalog.CatalogFailure
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogPresenter
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SharedCatalog
import com.homebar.catalog.SkipRecord
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.IngredientsPresenter
import com.homebar.ingredients.IngredientsScreen
import com.homebar.ingredients.normalizeIngredientName
import com.homebar.settings.SettingsPresenter
import com.homebar.units.DisplayUnit
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * For every scenario in the shared contract, drives the real presenter from the loader's inputs
 * and asserts the settled state: the state kind the scenario's variant names, the owned count,
 * the filtered rows and the open recipe (SCI-017, SCI-022; why: 005 research R6). A `pending` catalog is
 * checked directly against its [com.homebar.catalog.CatalogSource], never by driving the
 * presenter under `runTest`: that source blocks its reading thread forever by design, and a
 * coroutine parked in an uninterruptible blocking call is exactly the shape `runTest` reports as
 * a leaked, uncompleted coroutine.
 */
@RunWith(Parameterized::class)
class ScenarioLoaderTest(private val scenario: Scenario) {

  private val diagnostics =
    object : Diagnostics {
      override fun recipeSkipped(record: SkipRecord) {}

      override fun ingredientSkipped(record: IngredientSkipRecord) {}

      override fun catalogFailed(failure: CatalogFailure) {}
    }

  private val inputs by lazy {
    ScenarioLoader.inputs(scenario, contract, FixtureLoader.shipped(), FixtureLoader.fixtures())
  }

  /** A new shared load per presenter, so each one starts from Loading. */
  private fun sharedCatalog() = SharedCatalog(CatalogRepository(inputs.catalogSource), diagnostics)

  @Test
  fun `settles into the state its variant names`() {
    if (scenario.variant == "loading") {
      assertNeverSettles()
      return
    }
    runTest {
      when (scenario.destination) {
        ScenarioDestination.RECIPES -> assertCatalog()
        ScenarioDestination.INGREDIENTS -> assertIngredients()
        ScenarioDestination.SETTINGS -> assertSettings()
      }
    }
  }

  /** Settings has one state, and nothing in it comes from the scenario. */
  private suspend fun assertSettings() {
    SettingsPresenter("1.2.3", openLink = {}).test {
      assertEquals("1.2.3", awaitItem().version)
      cancelAndIgnoreRemainingEvents()
    }
  }

  private fun assertNeverSettles() {
    val executor = Executors.newSingleThreadExecutor { Thread(it).apply { isDaemon = true } }
    try {
      val future = executor.submit<String> { inputs.catalogSource.read("catalog.json") }
      assertThrows(TimeoutException::class.java) { future.get(200, TimeUnit.MILLISECONDS) }
    } finally {
      executor.shutdownNow()
    }
  }

  private suspend fun assertCatalog() {
    val presenter =
      CatalogPresenter(
        sharedCatalog(),
        inputs.pantry,
        inputs.preferences,
        openLink = {},
        inputs.initialRecipeId,
        inputs.initialFilter,
        inputs.initialQuantity,
        inputs.initialSheetQuery,
        inputs.initialSearch,
      )
    presenter.test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      when (scenario.variant) {
        "empty" -> assertEquals(CatalogScreen.State.Empty, awaitItem())

        "failed" -> assertEquals(CatalogScreen.State.Error, awaitItem())

        else -> {
          // The catalog, the owned set (004) and the initial recipe each arrive on their own.
          var state = awaitItem() as CatalogScreen.State.Loaded
          while (state.match == null || state.selectedRecipeId != inputs.initialRecipeId) {
            state = awaitItem() as CatalogScreen.State.Loaded
          }
          // Preferences are there from the first loaded state, and are exactly the scenario's.
          assertEquals(scenario.unit ?: DisplayUnit.DEFAULT, state.unit)
          assertEquals(scenario.favorites.toSet(), state.favorites)
          assertEquals(inputs.initialFilter, state.filter)
          assertEquals(scenario.recipeFilter.search, state.search)
          assertEquals(scenario.filterSheet != null, state.sheet != null)
          if (scenario.recipeFilter.favoritesOnly) assertTrue(state.recipes.all { it.id in state.favorites })
          inputs.initialRecipeId?.let {
            assertEquals(it, state.openRecipe?.recipe?.id)
            assertEquals(scenario.quantity, state.openRecipe?.quantity)
          }
        }
      }
      cancelAndIgnoreRemainingEvents()
    }
  }

  private fun ingredientsPresenter(criteria: FilterCriteria) = IngredientsPresenter(
    sharedCatalog(),
    inputs.pantry,
    diagnostics,
    criteria,
  )

  private suspend fun assertIngredients() {
    // What the scenario asks for, whether it is given initially or applied after load.
    val criteria =
      FilterCriteria(
        query = scenario.filters?.query.orEmpty(),
        categories =
        scenario.filters?.categories.orEmpty().map { IngredientCategory.fromWire(it)!! }.toSet(),
        ownedOnly = scenario.filters?.ownedOnly ?: false,
      )
    var settled: IngredientsScreen.State.Loaded? = null
    ingredientsPresenter(inputs.initialCriteria).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      when (scenario.variant) {
        "empty" -> assertEquals(IngredientsScreen.State.Empty, awaitItem())

        "failed" -> assertEquals(IngredientsScreen.State.Error, awaitItem())

        else -> {
          var state = awaitItem() as IngredientsScreen.State.Loaded
          for (event in inputs.afterLoadEvents) {
            val before = state.criteria
            state.eventSink(event)
            while (state.criteria == before) state = awaitItem() as IngredientsScreen.State.Loaded
          }
          settled = state
          assertEquals(criteria, state.criteria)
          assertEquals(inputs.pantry.owned(), state.owned)
          if (criteria.ownedOnly) assertTrue(state.ingredients.all { it.id in state.owned })
          if (criteria.categories.isNotEmpty()) {
            assertTrue(state.ingredients.all { it.category in criteria.categories })
          }
          val needle = normalizeIngredientName(criteria.query)
          if (needle.isNotEmpty()) {
            assertTrue(state.ingredients.all { normalizeIngredientName(it.name).contains(needle) })
          }

          // Issue #20: the emptiness message and the row count, checked against the shipped
          // catalog filtered here independently of the presenter (005 T043, mirrors T042).
          val shipped =
            (FixtureLoader.loadShipped() as CatalogLoadResult.Loaded).ingredients.filterNot { it.alwaysOwned }
          val expectedRows =
            shipped.filter { ingredient ->
              (needle.isEmpty() || normalizeIngredientName(ingredient.name).contains(needle)) &&
                (criteria.categories.isEmpty() || ingredient.category in criteria.categories) &&
                (!criteria.ownedOnly || ingredient.id in state.owned)
            }
          when (scenario.variant) {
            "search-empty" ->
              assertEquals(IngredientsScreen.Emptiness.NO_MATCHES, state.emptiness)

            "bar-empty" -> assertEquals(IngredientsScreen.Emptiness.BAR_IS_EMPTY, state.emptiness)

            else -> assertEquals(null, state.emptiness)
          }
          assertEquals(expectedRows.size, state.ingredients.size)
        }
      }
      cancelAndIgnoreRemainingEvents()
    }
    if (scenario.filtersApplied == FiltersApplied.AFTER_LOAD) assertMatchesInitially(settled!!, criteria)
  }

  /** SCI-020, SCI-022: applying filters after load ends in the state that giving them initially does. */
  private suspend fun assertMatchesInitially(after: IngredientsScreen.State.Loaded, criteria: FilterCriteria) {
    ingredientsPresenter(criteria).test {
      assertEquals(IngredientsScreen.State.Loading, awaitItem())
      val initially = awaitItem() as IngredientsScreen.State.Loaded
      assertEquals(initially.criteria, after.criteria)
      assertEquals(initially.ingredients.map { it.id }, after.ingredients.map { it.id })
      assertEquals(initially.ingredients.size, after.ingredients.size)
      assertEquals(initially.total, after.total)
      assertEquals(initially.emptiness, after.emptiness)
      assertEquals(initially.owned, after.owned)
      cancelAndIgnoreRemainingEvents()
    }
  }

  companion object {
    private val contract = ScenarioContract.parse(FixtureLoader.scenariosFile.readText())

    @JvmStatic
    @Parameterized.Parameters(name = "{0}")
    fun scenarios(): List<Array<Any>> = contract.scenarios.map { arrayOf<Any>(it) }
  }
}
