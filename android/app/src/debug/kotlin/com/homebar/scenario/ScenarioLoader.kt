package com.homebar.scenario

import com.homebar.Destination
import com.homebar.catalog.CatalogSource
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.IngredientsScreen
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.InMemoryRecipePreferencesRepository
import com.homebar.preferences.RecipePreferencesRepository

/**
 * One scenario's inputs to the state layer (research R6): the catalog source, an in-memory
 * pantry holding exactly the scenario's owned ids, the start destination, the initial recipe and
 * the initial filter criteria, plus the events to send once the ingredient list has loaded.
 * Everything else a screen shows — the filtered rows, the narrowed
 * indication, the detail content — is derived by the real reducer or presenter from these, never
 * built here (spec FR-004).
 */
data class ScenarioInputs(
  val catalogSource: CatalogSource,
  val pantry: PantryRepository,
  /** Always empty and in memory: a scenario never reads or writes the person's preferences. */
  val preferences: RecipePreferencesRepository,
  val startDestination: Destination,
  val initialRecipeId: String?,
  val initialCriteria: FilterCriteria,
  /** For `"filtersApplied": "afterLoad"`: the events the controls would send, in order. */
  val afterLoadEvents: List<IngredientsScreen.Event> = emptyList(),
)

object ScenarioLoader {
  /**
   * [bundledCatalog] answers a `"bundled"` scenario; [fixtureCatalog] resolves a
   * `{ "fixture": … }` scenario by file name. Callers supply both so this loader stays free of
   * asset or file-system access of its own: a unit test passes
   * [com.homebar.catalog.FixtureLoader]'s sources, a device build passes its own once it bundles
   * the contract (User Story 3).
   */
  fun inputs(
    scenario: Scenario,
    contract: ScenarioContract,
    bundledCatalog: CatalogSource,
    fixtureCatalog: CatalogSource,
  ): ScenarioInputs {
    val owned =
      scenario.pantry?.let {
        contract.pantries[it] ?: throw ScenarioContractException(
          "Scenario '${scenario.id}' names unknown pantry '$it'",
        )
      } ?: emptyList()
    val criteria = scenario.filters?.toFilterCriteria() ?: FilterCriteria()
    val afterLoad = scenario.filtersApplied == FiltersApplied.AFTER_LOAD
    return ScenarioInputs(
      catalogSource = catalogSource(scenario.catalog, bundledCatalog, fixtureCatalog),
      pantry = InMemoryPantryRepository(owned.toSet()),
      preferences = InMemoryRecipePreferencesRepository(),
      startDestination =
      when (scenario.destination) {
        ScenarioDestination.RECIPES -> Destination.RECIPES
        ScenarioDestination.INGREDIENTS -> Destination.INGREDIENTS
      },
      initialRecipeId = scenario.openRecipe,
      initialCriteria = if (afterLoad) FilterCriteria() else criteria,
      afterLoadEvents = if (afterLoad) criteria.toEvents() else emptyList(),
    )
  }

  private fun catalogSource(
    ref: CatalogRef,
    bundledCatalog: CatalogSource,
    fixtureCatalog: CatalogSource,
  ): CatalogSource = when (ref) {
    CatalogRef.Bundled -> bundledCatalog

    is CatalogRef.Fixture -> CatalogSource { fixtureCatalog.read(ref.fileName) }

    CatalogRef.Pending ->
      CatalogSource {
        // Blocks the reading thread forever, so the state layer's load effect never
        // completes and the screen stays in its loading state (contract, catalog "pending").
        Thread.sleep(Long.MAX_VALUE)
        error("unreachable")
      }
  }
}

/** `categories` keeps the contract's order: `toSet()` preserves it. */
private fun FilterCriteria.toEvents(): List<IngredientsScreen.Event> = buildList {
  if (query.isNotEmpty()) add(IngredientsScreen.Event.QueryChanged(query))
  categories.forEach { add(IngredientsScreen.Event.CategoryToggled(it)) }
  if (ownedOnly) add(IngredientsScreen.Event.OwnedOnlyChanged(true))
}

private fun ScenarioFilters.toFilterCriteria(): FilterCriteria = FilterCriteria(
  query = query,
  categories =
  categories
    .map { IngredientCategory.fromWire(it) ?: error("Unknown filter category: $it") }
    .toSet(),
  ownedOnly = ownedOnly,
)
