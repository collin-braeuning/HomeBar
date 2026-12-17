package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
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
  private val navigator: Navigator,
) : Presenter<RecipeDetailScreen.State> {

  /**
   * The lookup's outcome, separate from the UI state because the UI state carries an event
   * sink and this does not. Three cases, so "still reading" is never confused with "read
   * and found nothing" — the same empty-is-not-an-error distinction the catalog makes.
   */
  private sealed interface Resolution {
    data object Pending : Resolution

    data class Found(val recipe: Recipe, val ingredientNames: Map<String, String>) :
      Resolution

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
                  ?.let { Resolution.Found(it, loaded.ingredientNames) } ?: Resolution.Missing
            }
          }
      }

    return when (val r = resolution) {
      Resolution.Pending -> RecipeDetailScreen.State.Loading(eventSink)
      is Resolution.Found -> RecipeDetailScreen.State.Loaded(r.recipe, r.ingredientNames, eventSink)
      Resolution.Missing -> RecipeDetailScreen.State.Unavailable(eventSink)
    }
  }
}
