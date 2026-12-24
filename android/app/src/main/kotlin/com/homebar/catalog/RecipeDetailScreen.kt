package com.homebar.catalog

import com.homebar.match.MatchGroup
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** One recipe in full (User Story 2). Carries only the id; the recipe is looked up on arrival. */
@Parcelize
data class RecipeDetailScreen(val recipeId: String) : ParcelableScreen {

  /** Only one thing can happen here: the reader goes back. */
  sealed interface Event : CircuitUiEvent {
    data object Back : Event
  }

  /**
   * Every state carries the sink, so the back control is reachable even while loading or
   * when the recipe turned out to be unavailable — the two screens a reader is most likely
   * to want to leave.
   */
  sealed interface State : CircuitUiState {
    val eventSink: (Event) -> Unit

    data class Loading(override val eventSink: (Event) -> Unit) : State

    data class Loaded(
      val recipe: Recipe,
      val ingredientNames: Map<String, String>,
      /** `null` while the pantry is unread: the detail then shows no ownership at all (004). */
      val owned: Set<String>?,
      /** Ids of this recipe's own lines that are optional under the shipped policy (FR-006). */
      val optionalIngredientIds: Set<String>,
      /** This recipe's match group, for the status line (FR-017); `null` while [owned] is null. */
      val group: MatchGroup?,
      override val eventSink: (Event) -> Unit,
    ) : State

    /** The id names no loaded recipe, or the catalog could not be read. */
    data class Unavailable(override val eventSink: (Event) -> Unit) : State
  }
}
