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
import com.homebar.welcome.GreetingProvider
import com.homebar.welcome.Welcome
import com.homebar.welcome.WelcomePresenter
import com.homebar.welcome.WelcomeScreen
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
  greetings: GreetingProvider,
) {
  val repository = CatalogRepository(catalogSource)

  val circuit: Circuit =
    Circuit.Builder()
      .addPresenter<WelcomeScreen, WelcomeScreen.State> { _, _, _ -> WelcomePresenter(greetings) }
      .addUi<WelcomeScreen, WelcomeScreen.State> { state, modifier -> Welcome(state, modifier) }
      .addPresenter<CatalogScreen, CatalogScreen.State> { _, navigator, _ ->
        CatalogPresenter(repository, diagnostics, navigator)
      }
      .addUi<CatalogScreen, CatalogScreen.State> { state, modifier -> Catalog(state, modifier) }
      .addPresenter<RecipeDetailScreen, RecipeDetailScreen.State> { screen, navigator, _ ->
        RecipeDetailPresenter(screen.recipeId, repository, navigator)
      }
      .addUi<RecipeDetailScreen, RecipeDetailScreen.State> { state, modifier ->
        RecipeDetail(state, modifier)
      }
      .addPresenter<IngredientsScreen, IngredientsScreen.State> { _, _, _ ->
        IngredientsPresenter(repository)
      }
      .addUi<IngredientsScreen, IngredientsScreen.State> { state, modifier ->
        Ingredients(state, modifier)
      }
      .build()
}
