package com.homebar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.homebar.theme.HomeBarTheme
import com.slack.circuit.foundation.CircuitCompositionLocals

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val app = application as HomeBarApplication

    // Debug builds only: `--es startDestination ingredients` seeds the first destination, and
    // `--es startRecipe <id>` opens that recipe's detail (and implies the recipes destination).
    val startRecipe =
      if (BuildConfig.DEBUG) parseStartRecipe(intent?.getStringExtra(START_RECIPE_EXTRA)) else null
    val start =
      if (BuildConfig.DEBUG) {
        resolveStartDestination(
          intent?.getStringExtra(START_DESTINATION_EXTRA),
          intent?.getStringExtra(START_RECIPE_EXTRA),
        )
      } else {
        Destination.RECIPES
      }
    val scripted =
      BuildConfig.DEBUG &&
        (startRecipe != null || intent?.hasExtra(START_DESTINATION_EXTRA) == true)
    if (scripted) app.rebuildGraph(startRecipe)
    val circuit = app.graph.circuit

    setContent {
      HomeBarTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
          CircuitCompositionLocals(circuit) {
            // Presenters run in composition here, so the destination is saved with the
            // Activity's state. Back from a destination's root finishes the activity.
            HomeBarRoot(rememberRootState(start))
          }
        }
      }
    }
  }
}
