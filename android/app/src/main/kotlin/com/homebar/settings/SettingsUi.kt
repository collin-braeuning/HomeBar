package com.homebar.settings

import android.graphics.Rect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.RecipeHeadingStyle
import com.homebar.ui.BesideFold
import com.homebar.ui.rememberFoldBounds

private val MaxWidth = 600.dp

/** Settings, scrolled (SHL-032) and kept on one side of [fold] (SHL-025). */
@Composable
fun Settings(state: SettingsScreen.State, modifier: Modifier = Modifier, fold: Rect? = rememberFoldBounds()) {
  BesideFold(fold, modifier) { placed ->
    // The scroll takes the whole side, and the rows at most 600 of it from the leading edge (SHL-061).
    Box(placed.fillMaxSize().verticalScroll(rememberScrollState())) {
      Column(Modifier.widthIn(max = MaxWidth).fillMaxWidth()) {
        // Lines the title up with the rows' text, which ListItem insets by 16.
        Text(
          text = stringResource(R.string.destination_settings),
          style = RecipeHeadingStyle,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() },
        )
        ListItem { Text(stringResource(R.string.settings_sent)) }
        // Underlined, as a link is (SHL-057).
        ListItem(
          modifier =
          Modifier.clickable(role = Role.Button) { state.eventSink(SettingsScreen.Event.PrivacyPolicyPressed) },
        ) {
          Text(stringResource(R.string.settings_privacy_policy), textDecoration = TextDecoration.Underline)
        }
        ListItem { Text(stringResource(R.string.settings_version, state.version)) }
        // The reporting test build only. Not copy: no person sees these.
        if (state.reportingTest) {
          TestRow("Test crash") { state.eventSink(SettingsScreen.Event.TestCrashPressed) }
          TestRow("Test error") { state.eventSink(SettingsScreen.Event.TestErrorPressed) }
        }
      }
    }
  }
}

@Composable
private fun TestRow(label: String, onClick: () -> Unit) {
  ListItem(modifier = Modifier.clickable(role = Role.Button, onClick = onClick)) { Text(label) }
}

@Preview
@Composable
private fun SettingsPreview() {
  HomeBarTheme { Settings(SettingsScreen.State(version = "0.1.0")) }
}
