package com.homebar

import android.app.Application
import com.homebar.catalog.AssetCatalogSource
import com.homebar.catalog.LogDiagnostics
import com.homebar.pantry.FallbackPantryRepository
import com.homebar.pantry.PantryDatabase
import com.homebar.pantry.PreferencesOwnerIdentity
import com.homebar.pantry.RoomPantryRepository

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

  lateinit var graph: HomeBarGraph
    private set

  override fun onCreate() {
    super.onCreate()
    val diagnostics = LogDiagnostics()
    val owner = PreferencesOwnerIdentity(getSharedPreferences("homebar", MODE_PRIVATE))
    graph =
      HomeBarGraph(
        catalogSource = AssetCatalogSource(assets),
        diagnostics = diagnostics,
        pantry =
          FallbackPantryRepository(
            primary = { RoomPantryRepository.forDatabase(PantryDatabase.open(this), owner) },
            fallback = { RoomPantryRepository.forDatabase(PantryDatabase.inMemory(this), owner) },
            diagnostics = diagnostics,
          ),
      )
  }
}
