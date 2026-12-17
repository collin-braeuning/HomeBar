package com.homebar.ingredients

import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/**
 * The ingredient list (User Story 1 of 002). There are no events: FR-030 makes a row a
 * non-navigation target, and marking owned arrives with the pantry store, not here.
 */
@Parcelize
data object IngredientsScreen : ParcelableScreen {

  /**
   * Exactly one of four situations, mirroring [com.homebar.catalog.CatalogScreen.State].
   * [Empty] and [Error] are separate types because FR-010 forbids presenting one as the other.
   */
  sealed interface State : CircuitUiState {
    data object Loading : State

    /** [ingredients] is non-empty and already ordered by normalised name, ascending. */
    data class Loaded(val ingredients: List<Ingredient>) : State

    /** A readable catalog that lists no ingredients. */
    data object Empty : State

    /** The catalog as a whole could not be read. The reason goes to diagnostics, not the UI. */
    data object Error : State
  }
}
