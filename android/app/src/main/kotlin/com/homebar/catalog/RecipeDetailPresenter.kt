package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.homebar.match.MatchEngine
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.RecipePreferences
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.units.DisplayUnit
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * Derives [RecipeDetailScreen.State] for one recipe id from the shared catalog, which reports its own
 * problems (specs/002-ingredient-pantry/contracts/catalog-loading.md).
 *
 * TODO(ANDROID_DI_MECHANISM): constructor injection only until research R1 is settled.
 */
class RecipeDetailPresenter(
  private val recipeId: String,
  private val catalog: SharedCatalog,
  private val pantry: PantryRepository,
  private val preferences: RecipePreferencesRepository,
  private val navigator: Navigator,
) : Presenter<RecipeDetailScreen.State> {

  /**
   * The lookup's outcome, separate from the UI state because the UI state carries an event
   * sink and this does not. Three cases, so "still reading" is never confused with "read
   * and found nothing" — the same empty-is-not-an-error distinction the catalog makes.
   */
  private sealed interface Resolution {
    data object Pending : Resolution

    /** [loaded] is kept whole, not just this recipe, so a match (004) can see the full catalog. */
    data class Found(val recipe: Recipe, val loaded: CatalogLoadResult.Loaded) : Resolution

    data object Missing : Resolution
  }

  @Composable
  override fun present(): RecipeDetailScreen.State {
    // The unit is one setting for every recipe. A failed read keeps what was last had, so ml if
    // nothing was; the repository reports it.
    val saved by
      produceRetainedState(initialValue = RecipePreferences()) {
        try {
          preferences.observe().collect { value = it }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Throwable) {
          // Nothing to do: value stays.
        }
      }

    val scope = rememberCoroutineScope()
    val eventSink: (RecipeDetailScreen.Event) -> Unit = { event ->
      when (event) {
        RecipeDetailScreen.Event.Back -> navigator.pop()

        // Always passed on, even when it looks like the current unit: what is shown can be a
        // frame behind, and the repository writes nothing for a unit already saved. Started
        // undispatched so the choice is registered before this returns, and leaving the screen
        // can't drop it.
        is RecipeDetailScreen.Event.UnitChosen ->
          scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
              preferences.setUnit(event.unit)
            } catch (e: CancellationException) {
              throw e
            } catch (e: Throwable) {
              // The repository reports it and puts the previous unit back.
            }
          }
      }
    }

    val result by produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }
    val resolution =
      remember(result, recipeId) {
        when (val loaded = result) {
          null -> Resolution.Pending

          is CatalogLoadResult.Failed -> Resolution.Missing

          is CatalogLoadResult.Loaded ->
            loaded.recipes
              .firstOrNull { it.id == recipeId }
              ?.let { Resolution.Found(it, loaded) } ?: Resolution.Missing
        }
      }

    // 004: independent of CatalogPresenter's own observation — this screen can be reached with
    // a restored nav stack and no list presenter alive. `null` until the first emission, as
    // there; unlike the list, a failure here shows no ownership rather than a separate notice
    // (spec Acceptance Scenario 5 names no detail-screen notice).
    val owned by
      produceRetainedState<Set<String>?>(initialValue = null) {
        try {
          pantry.observeOwned().collect { value = it }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Throwable) {
          // Stays null: the detail falls back to showing no ownership, same as unread.
        }
      }

    return when (val r = resolution) {
      Resolution.Pending -> RecipeDetailScreen.State.Loading(eventSink)

      is Resolution.Found -> {
        val group =
          remember(r.loaded, owned) {
            owned?.let { MatchEngine.match(r.loaded.ingredients, r.loaded.recipes, it).resultFor(r.recipe.id)?.first }
          }
        RecipeDetailScreen.State.Loaded(
          recipe = r.recipe,
          ingredientNames = r.loaded.ingredientNames,
          owned = owned,
          group = group,
          unit = saved.unit ?: DisplayUnit.ML,
          eventSink = eventSink,
        )
      }

      Resolution.Missing -> RecipeDetailScreen.State.Unavailable(eventSink)
    }
  }
}
