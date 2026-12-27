package com.homebar.catalog

import com.homebar.match.MatchGroup
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/** One recipe in full (REC-031 to REC-059). Carries only the id; the recipe is looked up on arrival. */
@Parcelize
data class RecipeDetailScreen(
  val recipeId: String,
  /** How many drinks the detail opens at (REC-045). Only a scripted launch passes anything but 1. */
  val initialQuantity: Int = 1,
) : ParcelableScreen {

  sealed interface Event : CircuitUiEvent {
    data object Back : Event

    /** Show volumes in [unit], here and on every other recipe. */
    data class UnitChosen(val unit: DisplayUnit) : Event

    /** Make this recipe a favorite, or stop it being one. */
    data object FavoriteTapped : Event

    /** Open the recipe's source address. Only a source with one offers this. */
    data object SourceTapped : Event

    /** Show the amounts for one drink fewer; nothing below 1. */
    data object QuantityDecreased : Event

    /** Show the amounts for one drink more; nothing above 4. */
    data object QuantityIncreased : Event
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
      /** `null` while the pantry is unread: the detail then shows no ownership at all (REC-034). */
      val owned: Set<String>?,
      /** This recipe's match group, for the status line (REC-033); `null` while [owned] is null. */
      val group: MatchGroup?,
      /** The saved display unit, [DisplayUnit.DEFAULT] until one is chosen. */
      val unit: DisplayUnit = DisplayUnit.DEFAULT,
      val isFavorite: Boolean = false,
      /** How many drinks the lines are shown for, one of [QUANTITIES]. Never saved. */
      val quantity: Int = 1,
      override val eventSink: (Event) -> Unit,
    ) : State {
      /** With no volume lines every unit reads the same, so there is nothing to choose. */
      val showsUnitControl: Boolean get() = MeasureFormatter.hasVolume(recipe.ingredients)

      /** With no amounts there is nothing for a quantity to multiply. */
      val showsQuantityControl: Boolean get() = MeasureFormatter.hasAmount(recipe.ingredients)

      val canDecrease: Boolean get() = quantity > QUANTITIES.first

      val canIncrease: Boolean get() = quantity < QUANTITIES.last
    }

    /** The id names no loaded recipe, or the catalog could not be read. */
    data class Unavailable(override val eventSink: (Event) -> Unit) : State
  }

  companion object {
    /** The quantities the detail offers (REC-044). */
    val QUANTITIES = 1..4
  }
}
