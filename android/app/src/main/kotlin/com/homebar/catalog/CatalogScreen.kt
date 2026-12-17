package com.homebar.catalog

import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** The catalog list (User Story 1). Selection and detail arrive with later stories. */
@Parcelize
data object CatalogScreen : ParcelableScreen {

  /**
   * Exactly one of four situations. A sealed hierarchy rather than parallel flags, so
   * "loading and failed at once" cannot be represented. [Empty] and [Error] are separate
   * types because FR-006 and FR-007 forbid presenting one as the other.
   */
  sealed interface State : CircuitUiState {
    data object Loading : State

    data class Loaded(val recipes: List<Recipe>) : State

    /** A valid catalog with no recipes. */
    data object Empty : State

    /** The catalog as a whole could not be read. The reason goes to diagnostics, not the UI. */
    data object Error : State
  }
}
