package com.homebar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.homebar.catalog.AssetCatalogSource
import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogPresenter
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogScreen
import com.homebar.catalog.LogDiagnostics
import com.homebar.catalog.RecipeDetail
import com.homebar.catalog.RecipeDetailPresenter
import com.homebar.catalog.RecipeDetailScreen
import com.homebar.theme.HomeBarTheme
import com.homebar.welcome.ResourceGreetingProvider
import com.homebar.welcome.WelcomePresenter
import com.homebar.welcome.WelcomeScreen
import com.homebar.welcome.Welcome
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val greetings = ResourceGreetingProvider(applicationContext)

    val repository = CatalogRepository(AssetCatalogSource(applicationContext.assets))
    val diagnostics = LogDiagnostics()

    // Wired by hand on purpose: the DI mechanism is still an open decision
    // (TODO(ANDROID_DI_MECHANISM) in the constitution), and a four-screen app
    // does not need a container to prove the dependency is injectable.
    val circuit =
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
        .build()

    setContent {
      HomeBarTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
          CircuitCompositionLocals(circuit) {
            // The nav stack is saveable, so rotation or a fold keeps the reader on the same
            // screen. Back from the root finishes the activity.
            val navStack = rememberSaveableNavStack(root = CatalogScreen)
            val navigator = rememberCircuitNavigator(navStack)
            NavigableCircuitContent(navigator, navStack, modifier = Modifier.safeDrawingPadding())
          }
        }
      }
    }
  }
}
