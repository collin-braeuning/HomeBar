package com.homebar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import com.homebar.catalog.CatalogScreen
import com.homebar.ingredients.IngredientsScreen
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator

/**
 * Keeps a destination composed and measured but never placed, so it draws nothing, takes no
 * touches and exposes no semantics bounds, while its presenters, scroll state and retained
 * catalog stay alive. Hiding from accessibility alone is not enough: the content still drew
 * through the gaps of the active destination.
 */
private fun Modifier.unplaced(): Modifier =
  layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {}
  }
  .semantics { hideFromAccessibility() }
  .focusProperties { canFocus = false }

/**
 * Top-level navigation: a [NavigationSuiteScaffold], which is a bottom bar on a phone and a
 * rail on a wide window (research R10).
 *
 * Each destination has its own saveable nav stack, so a recipe left open stays open (the
 * recipe selection of FR-025). Both destinations also stay composed: the inactive one is measured
 * but not placed, so it is invisible and inert, rather than removed. Removing
 * it would drop its scroll position, its retained catalog and its presenters, and re-reading
 * the asset would re-report every skip. This is the Android half of "neither may be torn down"
 * and any third destination should follow the same shape.
 */
@Composable
fun HomeBarRoot(state: RootState, modifier: Modifier = Modifier) {
  val recipesStack = rememberSaveableNavStack(root = CatalogScreen)
  val ingredientsStack = rememberSaveableNavStack(root = IngredientsScreen)
  val recipesNavigator = rememberCircuitNavigator(recipesStack)
  val ingredientsNavigator = rememberCircuitNavigator(ingredientsStack)

  // Registered after both destinations' own handlers so it takes priority over them: a
  // recipe left open under the other destination must not swallow back from here. A
  // destination that is not the start destination returns to it rather than exiting the app.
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
      // Inactive first so the active destination is drawn, and hit-tested, on top. `key`
      // keeps each destination's composition identity when the order flips.
      Destination.entries.sortedBy { it == state.destination }.forEach { destination ->
        key(destination) {
          val active = destination == state.destination
          val content =
            Modifier.fillMaxSize()
              .then(if (active) Modifier else Modifier.unplaced())
              .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
              )
          when (destination) {
            Destination.RECIPES -> NavigableCircuitContent(recipesNavigator, recipesStack, content)
            Destination.INGREDIENTS ->
              NavigableCircuitContent(ingredientsNavigator, ingredientsStack, content)
          }
        }
      }
      BackHandler(enabled = state.destination != Destination.RECIPES, onBack = goHome)
    }
  }
}

private fun Destination.label(): Int =
  when (this) {
    Destination.RECIPES -> R.string.destination_recipes
    Destination.INGREDIENTS -> R.string.destination_ingredients
  }

private fun Destination.icon(): ImageVector =
  when (this) {
    Destination.RECIPES -> Icons.Filled.Home
    Destination.INGREDIENTS -> Icons.AutoMirrored.Filled.List
  }
