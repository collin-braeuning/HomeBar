package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
) : Presenter<CatalogScreen.State> {

  @Composable
  override fun present(): CatalogScreen.State {
    // `load()` is blocking I/O, so it runs off the composition thread. Skips and failure are
    // reported here, not in the repository, which returns them as data. Reporting happens
    // before the result is published so state never precedes its diagnostics.
    val result by
      produceState<CatalogLoadResult?>(initialValue = null, repository, diagnostics) {
        value =
          withContext(Dispatchers.IO) {
            repository.load().also { loaded ->
              when (loaded) {
                is CatalogLoadResult.Loaded -> loaded.skips.forEach(diagnostics::recipeSkipped)
                is CatalogLoadResult.Failed -> diagnostics.catalogFailed(loaded.reason)
              }
            }
          }
      }

    return when (val r = result) {
      null -> CatalogScreen.State.Loading
      is CatalogLoadResult.Failed -> CatalogScreen.State.Error
      is CatalogLoadResult.Loaded ->
        if (r.isEmpty) CatalogScreen.State.Empty else CatalogScreen.State.Loaded(r.recipes)
    }
  }
}
