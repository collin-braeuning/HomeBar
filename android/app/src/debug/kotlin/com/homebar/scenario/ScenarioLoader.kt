package com.homebar.scenario

import com.homebar.Destination
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.RecipeFilter
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.IngredientsScreen
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.InMemoryRecipePreferencesRepository
import com.homebar.preferences.RecipePreferences
import com.homebar.preferences.RecipePreferencesRepository

/**
 * One scenario's inputs to the state layer (SCI-018; why: 005 research R6): the catalog source, an in-memory
 * pantry holding exactly the scenario's owned ids, the start destination, the initial recipe and
 * the initial filter criteria, plus the events to send once the ingredient list has loaded.
 * Everything else a screen shows — the filtered rows, the narrowed
 * indication, the detail content — is derived by the real reducer or presenter from these, never
 * built here (SCI-017).
 */
data class ScenarioInputs(
  val catalogSource: CatalogSource,
  val pantry: PantryRepository,
  /**
   * In memory and holding exactly the scenario's favorites and unit, so a scenario never reads or
   * writes the person's preferences. It has a current value at once, so no presenter draws a
   * default first.
   */
  val preferences: RecipePreferencesRepository,
  val startDestination: Destination,
  val initialRecipeId: String?,
  val initialCriteria: FilterCriteria,
  /** The filters that are on. */
  val initialFilter: RecipeFilter = RecipeFilter(),
  val initialQuantity: Int = 1,
  /** The open filter sheet's search, or null for a closed sheet. */
  val initialSheetQuery: String? = null,
  /** The list's search. */
  val initialSearch: String = "",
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
    val source = catalogSource(scenario.catalog, bundledCatalog, fixtureCatalog)
    val filter = recipeFilter(scenario, source)
    return ScenarioInputs(
      catalogSource = source,
      pantry = InMemoryPantryRepository(owned.toSet()),
      preferences =
      InMemoryRecipePreferencesRepository(
        RecipePreferences(scenario.favorites.mapTo(HashSet()) { it.lowercase() }, scenario.unit),
      ),
      startDestination =
      when (scenario.destination) {
        ScenarioDestination.RECIPES -> Destination.RECIPES
        ScenarioDestination.INGREDIENTS -> Destination.INGREDIENTS
        ScenarioDestination.SETTINGS -> Destination.SETTINGS
      },
      initialRecipeId = scenario.openRecipe,
      initialCriteria = if (afterLoad) FilterCriteria() else criteria,
      initialFilter = filter,
      initialQuantity = scenario.quantity,
      initialSheetQuery = scenario.filterSheet?.query,
      initialSearch = scenario.recipeFilter.search,
      afterLoadEvents = if (afterLoad) criteria.toEvents() else emptyList(),
    )
  }

  /**
   * The scenario's filters, by the catalog's own ids. A favorite, liquor or ingredient the scenario's
   * catalog lacks can't be rendered (SCI-021).
   */
  private fun recipeFilter(scenario: Scenario, source: CatalogSource): RecipeFilter {
    val wanted = scenario.recipeFilter
    val filter = RecipeFilter(wanted.favoritesOnly, wanted.liquors.toSet(), wanted.ingredients.toSet())
    // A pending catalog never loads, so there is nothing to check against, or to wait for here.
    if (scenario.catalog == CatalogRef.Pending) return filter
    if (scenario.favorites.isEmpty() && wanted.liquors.isEmpty() && wanted.ingredients.isEmpty()) return filter
    val loaded = CatalogRepository(source).load() as? CatalogLoadResult.Loaded

    fun missing(what: String, value: String): Nothing =
      throw ScenarioContractException("Scenario '${scenario.id}' names $what not in its catalog: $value")

    val recipes = loaded?.recipes.orEmpty().mapTo(HashSet()) { it.id.lowercase() }
    scenario.favorites.firstOrNull { it.lowercase() !in recipes }?.let { missing("a favorite", it) }
    val liquors = loaded?.liquors.orEmpty().mapTo(HashSet()) { it.name }
    wanted.liquors.firstOrNull { it !in liquors }?.let { missing("a liquor", it) }
    val ingredients = loaded?.ingredients.orEmpty().associate { it.id.lowercase() to it.id }
    return filter.copy(
      ingredients =
      wanted.ingredients.mapTo(HashSet()) { ingredients[it.lowercase()] ?: missing("an ingredient", it) },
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
        // completes and the screen stays in its loading state (SCI-019).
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
