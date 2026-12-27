package com.homebar.catalog

import com.homebar.match.MatchOutcome
import com.homebar.units.DisplayUnit
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** The catalog list (REC-001 to REC-026) and its selection (REC-027 to REC-030). */
@Parcelize
data object CatalogScreen : ParcelableScreen {

  /**
   * Exactly one of four situations. A sealed hierarchy rather than parallel flags, so
   * "loading and failed at once" cannot be represented. [Empty] and [Error] are separate
   * types because REC-002 and REC-003 forbid presenting one as the other.
   */
  sealed interface State : CircuitUiState {
    data object Loading : State

    /**
     * [selectedRecipeId] is null, or the id of a loaded recipe (REC-028). The favorites filter may
     * leave that recipe out of [recipes] (REC-026).
     * The presenter is the only writer and refuses ids outside the loaded set, so a recipe that
     * was skipped during decoding can never appear here.
     */
    data class Loaded(
      val recipes: List<Recipe>,
      /** Canonical names by ingredient id, for rendering each recipe line. */
      val ingredientNames: Map<String, String>,
      val selectedRecipeId: String?,
      /**
       * What the person can make (MAT-024, MAT-025, REC-007). `null` until the owned set has been read once;
       * the list then renders ungrouped, in catalog order. Derived, never stored.
       */
      val match: MatchOutcome?,
      /** True while the last read of the owned set failed and nothing has arrived since (REC-013, REC-014). */
      val pantryNotice: Boolean,
      /** True when the owned set has been read and is the empty set (REC-012). */
      val emptyPantry: Boolean,
      /** The unit every card's volumes are shown in. */
      val unit: DisplayUnit = DisplayUnit.DEFAULT,
      /** Ids of favorite recipes. May name recipes the catalog lacks, which are never shown. */
      val favorites: Set<String> = emptySet(),
      /** True while the list is narrowed to favorites; [recipes] and [match] are then narrowed. */
      val favoritesOnly: Boolean = false,
      /** What the view last reported: the list and a recipe show side by side. */
      val showsTwoPanes: Boolean = false,
      /** The selected recipe whose name the view should give focus to, or null. */
      val focusRequest: String? = null,
      val eventSink: (Event) -> Unit,
    ) : State {
      /** The filter leaves nothing to list. */
      val showsEmptyFavorites: Boolean get() = favoritesOnly && recipes.isEmpty()
    }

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

    /** Make [recipeId] a favorite, or stop it being one. */
    data class FavoriteTapped(val recipeId: String) : Event

    /** Narrow the list to favorites, or show every recipe again. */
    data object FavoritesFilterToggled : Event

    /** The view now shows one pane or two. */
    data class PaneCountChanged(val showsTwoPanes: Boolean) : Event

    /** The view gave focus to [State.Loaded.focusRequest]'s name. */
    data object FocusTaken : Event
  }
}
