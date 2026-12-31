package com.homebar

import android.app.Application
import com.homebar.catalog.AssetCatalogSource
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.LogDiagnostics
import com.homebar.drawing.Drawings
import com.homebar.ingredients.FilterCriteria
import com.homebar.pantry.FallbackPantryRepository
import com.homebar.pantry.PantryDatabase
import com.homebar.pantry.PantryRepository
import com.homebar.pantry.PreferencesOwnerIdentity
import com.homebar.pantry.RoomPantryRepository
import com.homebar.preferences.FallbackRecipePreferencesRepository
import com.homebar.preferences.InMemoryRecipePreferencesRepository
import com.homebar.preferences.RecipePreferencesDatabase
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.preferences.RoomRecipePreferencesRepository

/**
 * Production wiring (research R5). The graph lives here rather than in the Activity so it is
 * built once per process: the Activity is recreated on configuration changes it does not
 * handle, and a graph rebuilt each time would hand presenters fresh dependencies.
 *
 * Reopen manual DI if any of R5's four triggers becomes true: wiring past roughly fifteen
 * constructions, a scope between application and presenter, one object built twice, or test
 * setup duplicating production wiring.
 */
class HomeBarApplication : Application() {

  private lateinit var catalogSource: CatalogSource
  private lateinit var diagnostics: LogDiagnostics
  private lateinit var pantry: PantryRepository
  private lateinit var preferences: RecipePreferencesRepository

  // What a scripted launch uses in place of the person's saved preferences. One per process, so a
  // recreated Activity keeps what was chosen.
  private val launchPreferences by lazy { InMemoryRecipePreferencesRepository() }

  lateinit var graph: HomeBarGraph
    private set

  override fun onCreate() {
    super.onCreate()
    diagnostics = LogDiagnostics()
    val owner = PreferencesOwnerIdentity(getSharedPreferences("homebar", MODE_PRIVATE))
    catalogSource = AssetCatalogSource(assets)
    pantry =
      FallbackPantryRepository(
        primary = { RoomPantryRepository.forDatabase(PantryDatabase.open(this), owner) },
        fallback = { RoomPantryRepository.forDatabase(PantryDatabase.inMemory(this), owner) },
        diagnostics = diagnostics,
      )
    preferences =
      FallbackRecipePreferencesRepository(
        primary = {
          RoomRecipePreferencesRepository(
            RecipePreferencesDatabase.open(this).dao(),
            owner,
            onObserveFailure = {
              diagnostics.recipePreferencesFailed("observe", it::class.java.simpleName.ifEmpty { "Throwable" })
            },
          )
        },
        fallback = { InMemoryRecipePreferencesRepository() },
        diagnostics = diagnostics,
      )
    graph =
      HomeBarGraph(
        catalogSource,
        diagnostics,
        pantry,
        preferences,
        ::openInBrowser,
        drawingsFailure = { Drawings.shared(assets).failure?.reason },
      )
  }

  /**
   * Debug builds only (SCI-038): rebuilds the graph with a launch-time recipe, quantity and filter seed,
   * reusing the same catalog source, diagnostics, pantry and shared catalog production wiring
   * already built, so a catalog already read is neither read nor reported again. A launch like
   * this is how screenshots are scripted, so it gets in-memory preferences, never the saved ones.
   */
  fun rebuildGraph(
    initialRecipeId: String?,
    initialCriteria: FilterCriteria = FilterCriteria(),
    initialQuantity: Int = 1,
  ) {
    graph =
      HomeBarGraph(
        catalogSource,
        diagnostics,
        pantry,
        launchPreferences,
        ::openInBrowser,
        initialRecipeId,
        initialCriteria,
        initialQuantity = initialQuantity,
        catalog = graph.catalog,
      )
  }
}
