package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Derives [CatalogScreen.State] from its dependencies. There is no load event: state is a
 * function of the repository, computed here, and the UI only renders it (Principle III).
 *
 * TODO(ANDROID_DI_MECHANISM): constructor injection only until research R1 is settled.
 */
class CatalogPresenter(
  private val repository: CatalogRepository,
  private val diagnostics: Diagnostics,
  private val navigator: Navigator,
  /**
   * Debug-only launch seed: a recipe to open as soon as the catalog has loaded. It goes through
   * the same select-and-`goTo` path as a tap, so detail sits on the ordinary nav stack. An id
   * that is not in the loaded set is ignored and the list simply shows.
   */
  private val startRecipeId: String? = null,
) : Presenter<CatalogScreen.State> {

  @Composable
  override fun present(): CatalogScreen.State {
    // `load()` is blocking I/O, so it runs off the composition thread. Skips and failure are
    // reported here, not in the repository, which returns them as data. Reporting happens
    // before the result is published so state never precedes its diagnostics.
    // Retained, not plain, state. Navigating to detail removes this presenter from
    // composition, and a plain produceState would restart at null on the way back — a
    // spinner flash and a second read of the same asset on every back navigation. Retained
    // state is scoped to this screen's nav-stack record, which outlives the hop.
    val result by
      produceRetainedState<CatalogLoadResult?>(initialValue = null) {
        // Deliberately unkeyed. Keying on `repository`/`diagnostics` would tie retention to
        // their object identity, and MainActivity builds fresh instances in onCreate. Any
        // configuration change this Activity does not itself handle recreates it, the keys
        // compare unequal, and the retained catalog is discarded: a spinner flash, a second
        // read of the asset, and every skip re-reported. Neither dependency can be swapped
        // at runtime, so there is nothing for a key to invalidate.
        //
        // produceRetainedState retains the *value* but its LaunchedEffect is not retained,
        // so the producer does re-run on re-entry. Without this guard the catalog would be
        // re-read and every skip re-reported to diagnostics, duplicating the log.
        if (value != null) return@produceRetainedState
        value =
          withContext(Dispatchers.IO) {
            repository.load().also { loaded ->
              when (loaded) {
                is CatalogLoadResult.Loaded -> {
                  loaded.ingredientSkips.forEach(diagnostics::ingredientSkipped)
                  loaded.skips.forEach(diagnostics::recipeSkipped)
                }
                is CatalogLoadResult.Failed -> diagnostics.catalogFailed(loaded.reason)
              }
            }
          }
      }

    // Selection lives only in this state layer: it is not saved, retained or persisted
    // (data-model.md). Leaving the list composition, as navigating to detail does, drops it,
    // which is the "back deselects" transition.
    var selectedId by remember { mutableStateOf<String?>(null) }

    return when (val r = result) {
      null -> CatalogScreen.State.Loading
      is CatalogLoadResult.Failed -> CatalogScreen.State.Error
      is CatalogLoadResult.Loaded ->
        if (r.isEmpty) CatalogScreen.State.Empty
        else {
          val loadedIds = remember(r) { r.recipes.mapTo(HashSet()) { it.id } }
          // Saved, so a rotation (or coming back from detail) does not apply the seed again.
          // The flag is spent whether or not the id matched: one attempt per launch.
          var startSpent by rememberSaveable { mutableStateOf(false) }
          LaunchedEffect(r) {
            if (!startSpent) {
              startSpent = true
              if (startRecipeId != null && startRecipeId in loadedIds) {
                selectedId = startRecipeId
                navigator.goTo(RecipeDetailScreen(startRecipeId))
              }
            }
          }
          CatalogScreen.State.Loaded(
            recipes = r.recipes,
            ingredientNames = r.ingredientNames,
            // Re-checked on the way out as well as on the way in: the invariant holds even
            // if `selectedId` were ever written by some future path that skipped the guard.
            selectedRecipeId = selectedId?.takeIf { it in loadedIds },
            eventSink = { event ->
              when (event) {
                is CatalogScreen.Event.Select ->
                  // The invariant: only a recipe in the loaded set can be selected. A skipped
                  // recipe is not in that set, so it is refused here and never navigated to.
                  // The `selectedId` half also makes a repeat select idempotent. Circuit's
                  // goTo does not dedupe, so a double-tap landing before the transition
                  // completes would push two detail records and cost two backs to undo.
                  // iOS gets this free: navigationDestination(item:) is value-bound, so
                  // selecting the same recipe twice is the same value twice.
                  if (event.recipeId in loadedIds && event.recipeId != selectedId) {
                    selectedId = event.recipeId
                    navigator.goTo(RecipeDetailScreen(event.recipeId))
                  }
                CatalogScreen.Event.Deselect -> selectedId = null
              }
            },
          )
        }
    }
  }
}
