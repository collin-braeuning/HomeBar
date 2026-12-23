package com.homebar

import com.homebar.catalog.CatalogPresenter
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.Catalog
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeDetailPresenter
import com.homebar.catalog.RecipeDetailScreen
import com.homebar.ingredients.FilterCriteria
import com.homebar.ingredients.Ingredients
import com.homebar.ingredients.IngredientsPresenter
import com.homebar.ingredients.IngredientsScreen
import com.homebar.pantry.PantryRepository
import com.slack.circuit.foundation.Circuit

/**
 * The whole object graph, wired by hand (research R5): one catalog repository, three
 * dependencies of it, one [Circuit]. Taking the catalog source and diagnostics as parameters is
 * what lets a test build the same graph over a fixture, so tests replace one object rather than
 * duplicating wiring.
 *
 * [initialRecipeId] and [initialCriteria] are a launch-time seed (005, debug only): a fresh
 * graph built with them opens straight into that state. Release wiring passes the defaults, so
 * this never behaves differently from a plain launch outside debug code.
 */
class HomeBarGraph(
  catalogSource: CatalogSource,
  diagnostics: Diagnostics,
  pantry: PantryRepository,
  initialRecipeId: String? = null,
  initialCriteria: FilterCriteria = FilterCriteria(),
) {
  val repository = CatalogRepository(catalogSource)

  val circuit: Circuit =
    Circuit.Builder()
      .addPresenter<CatalogScreen, CatalogScreen.State> { _, navigator, _ ->
        CatalogPresenter(repository, diagnostics, pantry, navigator, initialRecipeId)
      }
      .addUi<CatalogScreen, CatalogScreen.State> { state, modifier -> Catalog(state, modifier) }
      .addPresenter<RecipeDetailScreen, RecipeDetailScreen.State> { screen, navigator, _ ->
        RecipeDetailPresenter(screen.recipeId, repository, pantry, navigator)
      }
      .addUi<RecipeDetailScreen, RecipeDetailScreen.State> { state, modifier ->
        RecipeDetail(state, modifier)
      }
      .addPresenter<IngredientsScreen, IngredientsScreen.State> { _, _, _ ->
        IngredientsPresenter(repository, pantry, diagnostics, initialCriteria)
      }
      .addUi<IngredientsScreen, IngredientsScreen.State> { state, modifier ->
        Ingredients(state, modifier)
      }
      .build()
}
