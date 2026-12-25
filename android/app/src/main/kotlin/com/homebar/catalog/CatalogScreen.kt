package com.homebar.catalog

import com.homebar.match.MatchOutcome
import com.homebar.units.DisplayUnit
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** The catalog list (User Story 1) and its selection (User Story 2). */
@Parcelize
data object CatalogScreen : ParcelableScreen {

  /**
   * Exactly one of four situations. A sealed hierarchy rather than parallel flags, so
   * "loading and failed at once" cannot be represented. [Empty] and [Error] are separate
   * types because FR-006 and FR-007 forbid presenting one as the other.
   */
  sealed interface State : CircuitUiState {
    data object Loading : State

    /**
     * [selectedRecipeId] is null, or the id of a recipe in [recipes] (data-model.md, Selection).
     * The presenter is the only writer and refuses ids outside the loaded set, so a recipe that
     * was skipped during decoding can never appear here.
     */
    data class Loaded(
      val recipes: List<Recipe>,
      /** Canonical names by ingredient id, for rendering each recipe line. */
      val ingredientNames: Map<String, String>,
      val selectedRecipeId: String?,
      /**
       * What the person can make (004 FR-014). `null` until the owned set has been read once;
       * the list then renders ungrouped, in catalog order. Derived, never stored.
       */
      val match: MatchOutcome?,
      /** True while the last read of the owned set failed and nothing has arrived since (FR-015). */
      val pantryNotice: Boolean,
      /** True when the owned set has been read and is the empty set (spec Edge Cases). */
      val emptyPantry: Boolean,
      /** The unit every card's volumes are shown in. */
      val unit: DisplayUnit = DisplayUnit.DEFAULT,
      val eventSink: (Event) -> Unit,
    ) : State

    /** A valid catalog with no recipes. */
    data object Empty : State

    /** The catalog as a whole could not be read. The reason goes to diagnostics, not the UI. */
    data object Error : State
  }

  sealed interface Event : CircuitUiEvent {
    /** Choose a recipe. Ignored unless [recipeId] belongs to a recipe that loaded. */
    data class Select(val recipeId: String) : Event

    /** Clear the selection. */
    data object Deselect : Event
  }
}
