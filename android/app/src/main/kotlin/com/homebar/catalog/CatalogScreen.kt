package com.homebar.catalog

import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.normalizeIngredientName
import com.homebar.match.MatchGroup
import com.homebar.match.MatchOutcome
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** The catalog list (REC-001 to REC-026), its selection (REC-027 to REC-030) and the open recipe (REC-031). */
@Parcelize
data object CatalogScreen : ParcelableScreen {

  /**
   * Exactly one of four situations. A sealed hierarchy rather than parallel flags, so
   * "loading and failed at once" cannot be represented. [Empty] and [Error] are separate
   * types because REC-002 and REC-003 forbid presenting one as the other.
   */
  sealed interface State : CircuitUiState {
    data class Loading(
      /** Takes only [Event.PaneCountChanged], so the pane count is known before the catalog is. */
      val eventSink: (Event) -> Unit = {},
    ) : State

    /**
     * [selectedRecipeId] is null, or the id of a loaded recipe (REC-028), and [openRecipe] is that
     * recipe. A filter may leave it out of [recipes] (REC-026).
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
      /** The filters that are on; [recipes] and [match] are narrowed by them. */
      val filter: RecipeFilter = RecipeFilter(),
      /** The list's search as typed, apart from the sheet's. Never saved. */
      val search: String = "",
      /** How many recipes there are, of which [recipes] are listed. */
      val total: Int = recipes.size,
      /** Set when [recipes] is empty (REC-025). */
      val nothingListed: NothingListed? = null,
      /** The open filter sheet, or null. */
      val sheet: FilterSheet? = null,
      /** Goes up each time the list should start at its top again (REC-095). */
      val listRestarts: Int = 0,
      /** What the view last reported: the list and a recipe show side by side. */
      val showsTwoPanes: Boolean = false,
      /** The selected recipe whose name the view should give focus to, or null. */
      val focusRequest: String? = null,
      /** The selected recipe as it is shown, or null when nothing is selected. */
      val openRecipe: OpenRecipe? = null,
      val eventSink: (Event) -> Unit,
      /** Categories by ingredient id, for the picture of a buy suggestion (REC-076). */
      val ingredientCategories: Map<String, IngredientCategory> = emptyMap(),
      /** Colors by ingredient id, for the fill of a buy suggestion (REC-076). */
      val ingredientColors: Map<String, Int> = emptyMap(),
      /** Ids of the ingredients everybody has, whose lines are marked owned (MAT-032). */
      val alwaysOwnedIds: Set<String> = emptySet(),
    ) : State {
      /** True while a filter or the search narrows the list, whose count is then announced (REC-094). */
      val isNarrowed: Boolean get() = filter.isOn || normalizeIngredientName(search).isNotEmpty()
    }

    /** A valid catalog with no recipes. */
    data object Empty : State

    /** The catalog as a whole could not be read. The reason goes to diagnostics, not the UI. */
    data object Error : State
  }

  sealed interface Event : CircuitUiEvent {
    /** Choose a recipe. Ignored unless [recipeId] belongs to a recipe that loaded. */
    data class Select(val recipeId: String) : Event

    /** Show volumes in [unit], on every recipe and card. */
    data class UnitChosen(val unit: DisplayUnit) : Event

    /** Open the open recipe's source address. Only a source with one offers this. */
    data object SourceTapped : Event

    /** Show the open recipe's amounts for one drink fewer; nothing below 1. */
    data object QuantityDecreased : Event

    /** Show the open recipe's amounts for one drink more; nothing above 4. */
    data object QuantityIncreased : Event

    /** Clear the selection. */
    data object Deselect : Event

    /** Make [recipeId] a favorite, or stop it being one. */
    data class FavoriteTapped(val recipeId: String) : Event

    /** Open the filter sheet with the filters that are on. */
    data object FiltersOpened : Event

    // The sheet's events, each ignored while it is closed. Only [ShowTapped] reaches the list.

    data object FavoritesChoiceToggled : Event

    data class LiquorChoiceToggled(val name: String) : Event

    data class IngredientChoiceToggled(val ingredientId: String) : Event

    data class IngredientQueryChanged(val query: String) : Event

    /** "Clear all": nothing chosen, the sheet still open (REC-092). */
    data object ChoicesCleared : Event

    /** Apply the sheet's choices and close it (REC-092). */
    data object ShowTapped : Event

    /** "Cancel", or the platform's own way of dismissing a sheet: close and drop (REC-092). */
    data object SheetDismissed : Event

    data class SearchChanged(val query: String) : Event

    /** "Clear filters" on the list (REC-094): every filter off and the search empty. */
    data object FiltersCleared : Event

    /** The view now shows one pane or two. */
    data class PaneCountChanged(val showsTwoPanes: Boolean) : Event

    /** The view gave focus to [State.Loaded.focusRequest]'s name. */
    data object FocusTaken : Event
  }
}

/** The selected recipe, with what only it shows (REC-031 to REC-058). */
data class OpenRecipe(
  val recipe: Recipe,
  /** `null` while the pantry is unread: the recipe then shows no ownership at all (REC-034). */
  val owned: Set<String>?,
  /** This recipe's match group, for the status line (REC-033); `null` while [owned] is null. */
  val group: MatchGroup?,
  /** How many drinks the lines are shown for, one of [QUANTITIES]. Never saved (REC-045). */
  val quantity: Int = 1,
) {
  /** With no volume lines every unit reads the same, so there is nothing to choose. */
  val showsUnitControl: Boolean get() = MeasureFormatter.hasVolume(recipe.ingredients)

  /** With no amounts there is nothing for a quantity to multiply. */
  val showsQuantityControl: Boolean get() = MeasureFormatter.hasAmount(recipe.ingredients)

  val canDecrease: Boolean get() = quantity > QUANTITIES.first

  val canIncrease: Boolean get() = quantity < QUANTITIES.last

  companion object {
    /** The quantities a recipe offers (REC-044). */
    val QUANTITIES = 1..4
  }
}
