package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.homebar.ingredients.IngredientCategory
import com.homebar.match.MatchEngine
import com.homebar.match.MatchPolicy
import com.homebar.pantry.PantryRepository
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Derives [RecipeDetailScreen.State] for one recipe id. Skips and failures were already
 * reported by [CatalogPresenter] when the list loaded, so this does not report them again.
 *
 * TODO(ANDROID_DI_MECHANISM): constructor injection only until research R1 is settled.
 */
class RecipeDetailPresenter(
  private val recipeId: String,
  private val repository: CatalogRepository,
  private val pantry: PantryRepository,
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
    val eventSink: (RecipeDetailScreen.Event) -> Unit = { event ->
      when (event) {
        RecipeDetailScreen.Event.Back -> navigator.pop()
      }
    }

    // Retained so returning here from a deeper screen, or re-entering after the list is
    // recomposed, does not re-read the asset. The guard is needed because
    // produceRetainedState retains the value but not its LaunchedEffect, so the producer
    // still re-runs on re-entry.
    val resolution by
      // Keyed on recipeId alone: a different recipe genuinely is a different resolution.
      // `repository` is deliberately not a key — MainActivity rebuilds it in onCreate, so
      // keying on it would discard this resolution on any Activity recreation.
      produceRetainedState<Resolution>(initialValue = Resolution.Pending, recipeId) {
        if (value != Resolution.Pending) return@produceRetainedState
        value =
          withContext(Dispatchers.IO) {
            when (val loaded = repository.load()) {
              is CatalogLoadResult.Failed -> Resolution.Missing
              is CatalogLoadResult.Loaded ->
                loaded.recipes
                  .firstOrNull { it.id == recipeId }
                  ?.let { Resolution.Found(it, loaded) } ?: Resolution.Missing
            }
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
        val optionalIds =
          remember(r.recipe) {
            r.recipe.ingredients
              .filter { line ->
                MatchPolicy.DEFAULT.garnishesOptional &&
                  r.loaded.ingredients.find { it.id == line.ingredientId }?.category ==
                    IngredientCategory.GARNISH &&
                  line.measure == null
              }
              .mapTo(HashSet()) { it.ingredientId }
          }
        val group =
          remember(r.loaded, owned) {
            owned?.let { MatchEngine.match(r.loaded.ingredients, r.loaded.recipes, it).resultFor(r.recipe.id)?.first }
          }
        RecipeDetailScreen.State.Loaded(r.recipe, r.loaded.ingredientNames, owned, optionalIds, group, eventSink)
      }
      Resolution.Missing -> RecipeDetailScreen.State.Unavailable(eventSink)
    }
  }
}
