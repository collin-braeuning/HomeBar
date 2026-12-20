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
 */
class HomeBarGraph(
  catalogSource: CatalogSource,
  diagnostics: Diagnostics,
  pantry: PantryRepository,
) {
  val repository = CatalogRepository(catalogSource)

  /** Debug-only: a recipe id for the catalog list to open once it has loaded. Null in release. */
  @Volatile var debugStartRecipeId: String? = null

  val circuit: Circuit =
    Circuit.Builder()
      .addPresenter<CatalogScreen, CatalogScreen.State> { _, navigator, _ ->
        CatalogPresenter(repository, diagnostics, pantry, navigator, debugStartRecipeId)
      }
      .addUi<CatalogScreen, CatalogScreen.State> { state, modifier -> Catalog(state, modifier) }
      .addPresenter<RecipeDetailScreen, RecipeDetailScreen.State> { screen, navigator, _ ->
        RecipeDetailPresenter(screen.recipeId, repository, pantry, navigator)
      }
      .addUi<RecipeDetailScreen, RecipeDetailScreen.State> { state, modifier ->
        RecipeDetail(state, modifier)
      }
      .addPresenter<IngredientsScreen, IngredientsScreen.State> { _, _, _ ->
        IngredientsPresenter(repository, pantry, diagnostics)
      }
      .addUi<IngredientsScreen, IngredientsScreen.State> { state, modifier ->
        Ingredients(state, modifier)
      }
      .build()
}
