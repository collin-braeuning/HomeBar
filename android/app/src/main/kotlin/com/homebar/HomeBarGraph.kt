package com.homebar

import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogPresenter
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.RecipeFilter
import com.homebar.catalog.SharedCatalog
import com.homebar.drawing.DrawingsFailure
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.Ingredients
import com.homebar.ingredients.IngredientsPresenter
import com.homebar.ingredients.IngredientsScreen
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.settings.ReportingTest
import com.homebar.settings.Settings
import com.homebar.settings.SettingsPresenter
import com.homebar.settings.SettingsScreen
import com.homebar.settings.reportingTestFor
import com.slack.circuit.foundation.Circuit

/**
 * The whole object graph, wired by hand (research R5): one [SharedCatalog], the two presenters
 * that read it, the one for Settings, one [Circuit]. Taking the catalog source and diagnostics as
 * parameters is what lets a test build the same graph over a fixture, so tests replace one object
 * rather than duplicating wiring.
 *
 * [initialRecipeId], [initialCriteria], [initialFilter], [initialQuantity], [initialSheetQuery] and [initialSearch] are a
 * launch-time seed (SCI-018, debug only): a fresh graph built with them opens straight into that
 * state. Release wiring passes the defaults, so this never behaves differently from a plain launch
 * outside debug code.
 *
 * [catalog] is the process's one catalog read
 * (SHL-012, SHL-019 in specs/areas/app-shell.md). A rebuilt graph is handed the previous
 * one's, so it never reads or reports again. [drawingsFailure] is what that load reports about the
 * drawings (SHL-016). [version] is the one Settings shows (SHL-059).
 */
class HomeBarGraph(
  catalogSource: CatalogSource,
  diagnostics: Diagnostics,
  pantry: PantryRepository,
  preferences: RecipePreferencesRepository,
  openLink: (String) -> Unit,
  initialRecipeId: String? = null,
  initialCriteria: FilterCriteria = FilterCriteria(),
  initialFilter: RecipeFilter = RecipeFilter(),
  initialQuantity: Int = 1,
  initialSheetQuery: String? = null,
  initialSearch: String = "",
  drawingsFailure: () -> DrawingsFailure? = { null },
  version: String = BuildConfig.VERSION_NAME,
  reportingTest: ReportingTest? = reportingTestFor(diagnostics),
  val catalog: SharedCatalog =
    SharedCatalog(CatalogRepository(catalogSource), diagnostics, drawingsFailure = drawingsFailure),
) {
  val circuit: Circuit =
    Circuit.Builder()
      .addPresenter<CatalogScreen, CatalogScreen.State> { _, _, _ ->
        CatalogPresenter(
          catalog,
          pantry,
          preferences,
          openLink,
          initialRecipeId,
          initialFilter,
          initialQuantity,
          initialSheetQuery,
          initialSearch,
        )
      }
      .addUi<CatalogScreen, CatalogScreen.State> { state, modifier -> Catalog(state, modifier) }
      .addPresenter<IngredientsScreen, IngredientsScreen.State> { _, _, _ ->
        IngredientsPresenter(catalog, pantry, diagnostics, initialCriteria)
      }
      .addUi<IngredientsScreen, IngredientsScreen.State> { state, modifier ->
        Ingredients(state, modifier)
      }
      .addPresenter<SettingsScreen, SettingsScreen.State> { _, _, _ ->
        SettingsPresenter(version, openLink, reportingTest)
      }
      .addUi<SettingsScreen, SettingsScreen.State> { state, modifier -> Settings(state, modifier) }
      .build()
}
