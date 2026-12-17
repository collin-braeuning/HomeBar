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

    val circuit = (application as HomeBarApplication).graph.circuit

    // Debug builds only: `--es startDestination ingredients` seeds the first destination.
    val start =
      if (BuildConfig.DEBUG) parseStartDestination(intent?.getStringExtra(START_DESTINATION_EXTRA))
      else Destination.RECIPES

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
