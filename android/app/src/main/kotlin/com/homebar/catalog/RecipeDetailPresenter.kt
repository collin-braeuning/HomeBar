package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter

/**
 * Derives [RecipeDetailScreen.State] for one recipe id from the shared catalog, which reports its own
 * problems (specs/002-ingredient-pantry/contracts/catalog-loading.md).
 *
 * TODO(ANDROID_DI_MECHANISM): constructor injection only until research R1 is settled.
 */
class RecipeDetailPresenter(
  private val recipeId: String,
  private val catalog: SharedCatalog,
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

    val result by produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }
    val resolution =
      remember(result, recipeId) {
        when (val loaded = result) {
          null -> Resolution.Pending
          is CatalogLoadResult.Failed -> Resolution.Missing
          is CatalogLoadResult.Loaded ->
            loaded.recipes
              .firstOrNull { it.id == recipeId }
              ?.let { Resolution.Found(it, loaded.ingredientNames) } ?: Resolution.Missing
        }
      }

    return when (val r = resolution) {
      Resolution.Pending -> RecipeDetailScreen.State.Loading(eventSink)
      is Resolution.Found -> RecipeDetailScreen.State.Loaded(r.recipe, r.ingredientNames, eventSink)
      Resolution.Missing -> RecipeDetailScreen.State.Unavailable(eventSink)
    }
  }
}
