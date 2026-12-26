package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.homebar.match.MatchEngine
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.preferences.observedPreferences
import com.homebar.preferences.save
import com.homebar.units.DisplayUnit
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CancellationException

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
  private val openLink: (String) -> Unit,
  private val initialQuantity: Int = 1,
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
    val saved = observedPreferences(preferences)

    val scope = rememberCoroutineScope()
    // Retained, not saved: each recipe opened starts at one drink (014 FR-001).
    var quantity by rememberRetained {
      mutableIntStateOf(initialQuantity.coerceIn(RecipeDetailScreen.QUANTITIES))
    }
    val result by produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }
    val eventSink: (RecipeDetailScreen.Event) -> Unit = { event ->
      when (event) {
        RecipeDetailScreen.Event.Back -> navigator.pop()

        // Always passed on, even when it looks like the current unit: what is shown can be a
        // frame behind, and the repository writes nothing for a unit already saved.
        is RecipeDetailScreen.Event.UnitChosen -> scope.save { preferences.setUnit(event.unit) }

        RecipeDetailScreen.Event.FavoriteTapped -> {
          // From what the repository has now, not the last frame, so two quick taps end where
          // they started.
          val favorite = recipeId !in (preferences.current() ?: saved).favorites
          scope.save { preferences.setFavorite(recipeId, favorite) }
        }

        RecipeDetailScreen.Event.SourceTapped -> {
          val loaded = result as? CatalogLoadResult.Loaded
          loaded?.recipes?.firstOrNull { it.id == recipeId }?.source?.url?.let(openLink)
        }

        RecipeDetailScreen.Event.QuantityDecreased ->
          quantity = (quantity - 1).coerceIn(RecipeDetailScreen.QUANTITIES)

        RecipeDetailScreen.Event.QuantityIncreased ->
          quantity = (quantity + 1).coerceIn(RecipeDetailScreen.QUANTITIES)
      }
    }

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
          unit = saved.unit ?: DisplayUnit.DEFAULT,
          isFavorite = r.recipe.id in saved.favorites,
          quantity = quantity,
          eventSink = eventSink,
        )
      }

      Resolution.Missing -> RecipeDetailScreen.State.Unavailable(eventSink)
    }
  }
}
