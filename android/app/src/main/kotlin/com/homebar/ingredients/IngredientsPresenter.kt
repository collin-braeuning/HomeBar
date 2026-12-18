package com.homebar.ingredients

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogRepository
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Derives [IngredientsScreen.State] from the catalog. It reports nothing to diagnostics:
 * [com.homebar.catalog.CatalogPresenter] reads the same document and already reports every
 * skip and failure, so reporting here too would log each one twice.
 */
class IngredientsPresenter(private val repository: CatalogRepository) :
  Presenter<IngredientsScreen.State> {

  @Composable
  override fun present(): IngredientsScreen.State {
    // Retained and unkeyed for the reasons given in CatalogPresenter: the producer re-runs on
    // re-entry, so the guard stops a second read of the asset.
    val result by
      produceRetainedState<CatalogLoadResult?>(initialValue = null) {
        if (value != null) return@produceRetainedState
        value = withContext(Dispatchers.IO) { repository.load() }
      }

    return when (val r = result) {
      null -> IngredientsScreen.State.Loading
      is CatalogLoadResult.Failed -> IngredientsScreen.State.Error
      is CatalogLoadResult.Loaded ->
        if (r.ingredients.isEmpty()) IngredientsScreen.State.Empty
        else IngredientsScreen.State.Loaded(r.ingredients.inDisplayOrder())
    }
  }
}

/**
 * `filtering.md#ordering`: by normalised name, ascending. The normalised form is what puts
 * "Crème de cassis" before "Creme fraiche". Plain string comparison on purpose — a locale-aware
 * collator would reorder under Turkish and other locales, and the two platforms must agree.
 * Normalised names are unique (the decoder rejects duplicates), so there are no ties.
 */
internal fun List<Ingredient>.inDisplayOrder(): List<Ingredient> =
  sortedBy { normalizeIngredientName(it.name) }
