package com.homebar

import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogPresenter
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeDetailPresenter
import com.homebar.catalog.RecipeDetailScreen
import com.homebar.catalog.SharedCatalog
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.Ingredients
import com.homebar.ingredients.IngredientsPresenter
import com.homebar.ingredients.IngredientsScreen
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.RecipePreferencesRepository
import com.slack.circuit.foundation.Circuit

/**
 * The whole object graph, wired by hand (research R5): one [SharedCatalog], the three presenters
 * that read it, one [Circuit]. Taking the catalog source and diagnostics as parameters is
 * what lets a test build the same graph over a fixture, so tests replace one object rather than
 * duplicating wiring.
 *
 * [initialRecipeId], [initialCriteria], [initialFavoritesOnly] and [initialQuantity] are a launch-time seed (005, debug only): a fresh
 * graph built with them opens straight into that state. Release wiring passes the defaults, so
 * this never behaves differently from a plain launch outside debug code.
 *
 * [catalog] is the process's one catalog read
 * (specs/002-ingredient-pantry/contracts/catalog-loading.md). A rebuilt graph is handed the previous
 * one's, so it never reads or reports again.
 */
class HomeBarGraph(
  catalogSource: CatalogSource,
  diagnostics: Diagnostics,
  pantry: PantryRepository,
  preferences: RecipePreferencesRepository,
  openLink: (String) -> Unit,
  initialRecipeId: String? = null,
  initialCriteria: FilterCriteria = FilterCriteria(),
  initialFavoritesOnly: Boolean = false,
  initialQuantity: Int = 1,
  val catalog: SharedCatalog = SharedCatalog(CatalogRepository(catalogSource), diagnostics),
) {
  val circuit: Circuit =
    Circuit.Builder()
      .addPresenter<CatalogScreen, CatalogScreen.State> { _, navigator, _ ->
        CatalogPresenter(
          catalog,
          pantry,
          preferences,
          navigator,
          initialRecipeId,
          initialFavoritesOnly,
          initialQuantity,
        )
      }
      .addUi<CatalogScreen, CatalogScreen.State> { state, modifier -> Catalog(state, modifier) }
      .addPresenter<RecipeDetailScreen, RecipeDetailScreen.State> { screen, navigator, _ ->
        RecipeDetailPresenter(
          screen.recipeId,
          catalog,
          pantry,
          preferences,
          navigator,
          openLink,
          screen.initialQuantity,
        )
      }
      .addUi<RecipeDetailScreen, RecipeDetailScreen.State> { state, modifier ->
        RecipeDetail(state, modifier)
      }
      .addPresenter<IngredientsScreen, IngredientsScreen.State> { _, _, _ ->
        IngredientsPresenter(catalog, pantry, diagnostics, initialCriteria)
      }
      .addUi<IngredientsScreen, IngredientsScreen.State> { state, modifier ->
        Ingredients(state, modifier)
      }
      .build()
}
