package com.homebar.ingredients

import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/**
 * The ingredient list (002). A row is not a navigation target (PAN-007): its one event is marking
 * it owned or not. The same events carry search and filtering (PAN-020 to PAN-034).
 */
@Parcelize
data object IngredientsScreen : ParcelableScreen {

  /**
   * Exactly one of four situations, mirroring [com.homebar.catalog.CatalogScreen.State].
   * [Empty] and [Error] are separate types because PAN-012 forbids presenting one as the other.
   */
  sealed interface State : CircuitUiState {
    data object Loading : State

    /**
     * [ingredients] is the catalog narrowed by [criteria], in name order; it can be empty, and
     * [emptiness] then says which message applies. [total] is the unfiltered count.
     */
    data class Loaded(
      val ingredients: List<Ingredient>,
      val owned: Set<String> = emptySet(),
      val criteria: FilterCriteria = FilterCriteria(),
      val total: Int = ingredients.size,
      val eventSink: (Event) -> Unit = {},
    ) : State {
      /** PAN-016, PAN-017: which message a filter that hides everything gets. Distinct states. */
      val emptiness: Emptiness?
        get() =
          when {
            ingredients.isNotEmpty() -> null
            criteria.ownedOnly && owned.isEmpty() -> Emptiness.BAR_IS_EMPTY
            else -> Emptiness.NO_MATCHES
          }
    }

    /** A readable catalog that lists no ingredients. */
    data object Empty : State

    /** The catalog as a whole could not be read. The reason goes to diagnostics, not the UI. */
    data object Error : State
  }

  enum class Emptiness { BAR_IS_EMPTY, NO_MATCHES }

  sealed interface Event : CircuitUiEvent {
    /** The row's one interaction (PAN-007): flips ownership. */
    data class ToggleOwned(val ingredientId: String) : Event

    data class QueryChanged(val query: String) : Event

    data class CategoryToggled(val category: IngredientCategory) : Event

    data class OwnedOnlyChanged(val on: Boolean) : Event

    data object ClearFilters : Event
  }
}
