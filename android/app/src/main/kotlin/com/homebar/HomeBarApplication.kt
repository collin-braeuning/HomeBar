package com.homebar

import android.app.Application
import com.homebar.catalog.AssetCatalogSource
import com.homebar.catalog.LogDiagnostics
import com.homebar.welcome.ResourceGreetingProvider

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
    graph =
      HomeBarGraph(
        catalogSource = AssetCatalogSource(assets),
        diagnostics = LogDiagnostics(),
        greetings = ResourceGreetingProvider(this),
      )
  }
}
