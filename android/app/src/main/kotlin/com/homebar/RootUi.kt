package com.homebar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.homebar.catalog.CatalogScreen
import com.homebar.ingredients.IngredientsScreen
import com.homebar.settings.SettingsScreen
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.retained.rememberRetainedStateHolder

/**
 * Top-level navigation: a [NavigationSuiteScaffold], which is a bottom bar on a phone and a
 * rail on a wide window (SHL-001; why: 002 research R10).
 *
 * Each destination has its own saveable nav stack. A recipe left open stays open (the recipe
 * selection of SHL-004), because its presenter saves the selection. Only the active destination is
 * composed. The inactive one leaves composition, and a `SaveableStateHolder` keyed by destination
 * keeps its saveable state, including its list's scroll position, until the reader returns. A
 * `RetainedStateHolder` keyed the same way does the same for retained state, which survives a
 * configuration change and this departure but not the process.
 *
 * Presenters restart on return and start in their final state from the shared load
 * (SHL-018 in specs/areas/app-shell.md), with no second read.
 */
@Composable
fun HomeBarRoot(state: RootState, modifier: Modifier = Modifier) {
  val recipesStack = rememberSaveableNavStack(root = CatalogScreen)
  val ingredientsStack = rememberSaveableNavStack(root = IngredientsScreen)
  val settingsStack = rememberSaveableNavStack(root = SettingsScreen)
  val recipesNavigator = rememberCircuitNavigator(recipesStack)
  val ingredientsNavigator = rememberCircuitNavigator(ingredientsStack)
  val settingsNavigator = rememberCircuitNavigator(settingsStack)
  val destinationState = rememberSaveableStateHolder()
  // The retained twin of the holder above, keyed the same way. It keeps what a presenter holds in
  // rememberRetained (the pantry's filter criteria, PAN-034) while its destination is out of
  // composition, and dies with the process, which is what iOS's in-memory store does.
  val destinationRetained = rememberRetainedStateHolder()

  // A destination that is not the start destination returns to it rather than exiting the app.
  // Only the active destination registers its own back handling, so a recipe left open under
  // recipes cannot swallow back from here.
  val goHome = { state.eventSink(RootEvent.Select(Destination.RECIPES)) }

  NavigationSuiteScaffold(
    modifier = modifier,
    navigationSuiteItems = {
      Destination.entries.forEach { destination ->
        item(
          selected = destination == state.destination,
          onClick = { state.eventSink(RootEvent.Select(destination)) },
          icon = { Icon(destination.icon(), contentDescription = null) },
          label = { Text(stringResource(destination.label())) },
        )
      }
    },
  ) {
    Box(Modifier.fillMaxSize()) {
      val content =
        Modifier.fillMaxSize()
          .windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
          )
      destinationState.SaveableStateProvider(state.destination.name) {
        destinationRetained.RetainedStateProvider(state.destination.name) {
          when (state.destination) {
            Destination.RECIPES -> NavigableCircuitContent(recipesNavigator, recipesStack, content)

            Destination.INGREDIENTS ->
              NavigableCircuitContent(ingredientsNavigator, ingredientsStack, content)

            Destination.SETTINGS -> NavigableCircuitContent(settingsNavigator, settingsStack, content)
          }
        }
      }
      BackHandler(enabled = state.destination != Destination.RECIPES, onBack = goHome)
    }
  }
}

private fun Destination.label(): Int = when (this) {
  Destination.RECIPES -> R.string.destination_recipes
  Destination.INGREDIENTS -> R.string.destination_ingredients
  Destination.SETTINGS -> R.string.destination_settings
}

private fun Destination.icon(): ImageVector = when (this) {
  Destination.RECIPES -> Icons.Filled.Home
  Destination.INGREDIENTS -> Icons.AutoMirrored.Filled.List
  Destination.SETTINGS -> Icons.Filled.Settings
}
