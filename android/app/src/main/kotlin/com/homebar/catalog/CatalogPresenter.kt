package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.homebar.match.MatchEngine
import com.homebar.match.MatchOutcome
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.preferences.observedPreferences
import com.homebar.preferences.save
import com.homebar.units.DisplayUnit
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CancellationException

/**
 * Derives [CatalogScreen.State] from its dependencies. There is no load event: state is a
 * function of the shared catalog and the owned set, computed here, and the UI only renders it (Principle III). It
 * reads and reports nothing itself (SHL-016, SHL-020 in specs/areas/app-shell.md).
 *
 * TODO(ANDROID_DI_MECHANISM): constructor injection only until research R1 is settled.
 */
class CatalogPresenter(
  private val catalog: SharedCatalog,
  private val pantry: PantryRepository,
  private val preferences: RecipePreferencesRepository,
  private val navigator: Navigator,
  /**
   * Debug-only launch seed: a recipe to open as soon as the catalog has loaded. It goes through
   * the same select-and-`goTo` path as a tap, so detail sits on the ordinary nav stack. An id
   * that is not in the loaded set is ignored and the list simply shows.
   */
  private val startRecipeId: String? = null,
  /** A scenario's starting filter. A person's launch always starts with the whole list. */
  private val startFavoritesOnly: Boolean = false,
  /** A scenario's quantity for [startRecipeId]'s detail. A recipe a person opens starts at 1. */
  private val startQuantity: Int = 1,
) : Presenter<CatalogScreen.State> {

  /** The owned set, and whether the last read of it failed (MAT-025, REC-013, REC-014). */
  private data class PantryObservation(val owned: Set<String>? = null, val notice: Boolean = false)

  @Composable
  override fun present(): CatalogScreen.State {
    // Starts in the final state if the shared read has already finished.
    val result by produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }

    // Selection lives only in this state layer: it is not saved, retained or persisted
    // (REC-028, REC-030). Leaving the list composition, as navigating to detail does, drops it,
    // which is the "back deselects" transition.
    var selectedId by remember { mutableStateOf<String?>(null) }
    // One until the view says otherwise.
    var showsTwoPanes by remember { mutableStateOf(false) }
    // Whatever changes the selection sets or clears this, and it is only shown for the selected recipe.
    var focusRequest by remember { mutableStateOf<String?>(null) }

    // REC-013 (why: 004 U1): observeOwned() is collected directly; a throw ends the collection (nothing more
    // can arrive from it), caught here so it surfaces as the notice rather than a crash. `owned`
    // stays whatever it last was — null if nothing had arrived yet — so a failure never erases
    // groups that were already showing.
    val pantryObservation by
      produceRetainedState(initialValue = PantryObservation()) {
        try {
          pantry.observeOwned().collect { value = PantryObservation(owned = it, notice = false) }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Throwable) {
          value = value.copy(notice = true)
        }
      }

    val saved = observedPreferences(preferences)
    val scope = rememberCoroutineScope()

    // Retained, not saveable: it outlives opening a recipe and switching destination, and a new
    // session starts with the whole list (REC-023).
    var favoritesOnly by rememberRetained { mutableStateOf(startFavoritesOnly) }

    return when (val r = result) {
      null -> CatalogScreen.State.Loading

      is CatalogLoadResult.Failed -> CatalogScreen.State.Error

      is CatalogLoadResult.Loaded ->
        if (r.isEmpty) {
          CatalogScreen.State.Empty
        } else {
          val loadedIds = remember(r) { r.recipes.mapTo(HashSet()) { it.id } }
          // Saved, so a rotation (or coming back from detail) does not apply the seed again.
          // The flag is spent whether or not the id matched: one attempt per launch.
          var startSpent by rememberSaveable { mutableStateOf(false) }
          LaunchedEffect(r) {
            if (!startSpent) {
              startSpent = true
              if (startRecipeId != null && startRecipeId in loadedIds) {
                focusRequest = null
                selectedId = startRecipeId
                navigator.goTo(RecipeDetailScreen(startRecipeId, startQuantity))
              }
            }
          }
          // MAT-024: derived from the catalog and the owned set, never stored; `null` while
          // the owned set has not been read, so the list renders ungrouped (REC-007).
          val match =
            remember(r, pantryObservation.owned) {
              pantryObservation.owned?.let { owned -> MatchEngine.match(r.ingredients, r.recipes, owned) }
            }
          // REC-024, MAT-004: the filter only narrows what is listed. Matching and the next bottles
          // are still computed over the whole catalog.
          val favorites = saved.favorites
          val listed = if (favoritesOnly) r.recipes.filter { it.id in favorites } else r.recipes
          val listedMatch = if (favoritesOnly) match?.only(favorites) else match
          // The request first, so no state in between has one without its selection.
          val clearSelection = {
            focusRequest = null
            selectedId = null
          }
          CatalogScreen.State.Loaded(
            recipes = listed,
            ingredientNames = r.ingredientNames,
            // Re-checked on the way out as well as on the way in: the invariant holds even
            // if `selectedId` were ever written by some future path that skipped the guard.
            selectedRecipeId = selectedId?.takeIf { it in loadedIds },
            match = listedMatch,
            pantryNotice = pantryObservation.notice,
            emptyPantry = pantryObservation.owned?.isEmpty() == true,
            unit = saved.unit ?: DisplayUnit.DEFAULT,
            favorites = favorites,
            favoritesOnly = favoritesOnly,
            showsTwoPanes = showsTwoPanes,
            focusRequest = focusRequest?.takeIf { it == selectedId && it in loadedIds },
            eventSink = { event ->
              when (event) {
                is CatalogScreen.Event.Select ->
                  // The invariant: only a recipe in the loaded set can be selected. A skipped
                  // recipe is not in that set, so it is refused here and never navigated to.
                  // The `selectedId` half also makes a repeat select idempotent. Circuit's
                  // goTo does not dedupe, so a double-tap landing before the transition
                  // completes would push two detail records and cost two backs to undo.
                  // iOS gets this free: navigationDestination(item:) is value-bound, so
                  // selecting the same recipe twice is the same value twice.
                  if (event.recipeId in loadedIds && event.recipeId != selectedId) {
                    // Only with two panes is there a focus to move within this screen.
                    focusRequest = event.recipeId.takeIf { showsTwoPanes }
                    selectedId = event.recipeId
                    navigator.goTo(RecipeDetailScreen(event.recipeId))
                  }

                CatalogScreen.Event.Deselect -> clearSelection()

                is CatalogScreen.Event.FavoriteTapped ->
                  if (event.recipeId in loadedIds) {
                    // From what the repository has now, not the last frame.
                    val favorite = event.recipeId !in (preferences.current() ?: saved).favorites
                    // Decided on the action, not from state: a recipe the filter already hid stays (REC-026).
                    if (!favorite && favoritesOnly && showsTwoPanes && event.recipeId == selectedId) {
                      clearSelection()
                    }
                    scope.save { preferences.setFavorite(event.recipeId, favorite) }
                  }

                // With one pane the recipe is a screen of its own and stays open (REC-026; why: 008 research
                // R7). Beside the list, turning the filter on closes a recipe it leaves out.
                CatalogScreen.Event.FavoritesFilterToggled -> {
                  val turningOn = !favoritesOnly
                  val selected = selectedId
                  val nowFavorites = (preferences.current() ?: saved).favorites
                  if (turningOn && showsTwoPanes && selected != null && selected !in nowFavorites) {
                    clearSelection()
                  }
                  favoritesOnly = turningOn
                }

                // Never changes the selection or asks for focus. Folding drops an untaken request, so a change
                // of layout cannot move focus later.
                is CatalogScreen.Event.PaneCountChanged -> {
                  if (!event.showsTwoPanes) focusRequest = null
                  showsTwoPanes = event.showsTwoPanes
                }

                CatalogScreen.Event.FocusTaken -> focusRequest = null
              }
            },
          )
        }
    }
  }
}

/** Each group narrowed to [favorites], in the engine's order. Next bottles are unchanged. */
private fun MatchOutcome.only(favorites: Set<String>): MatchOutcome = copy(
  ready = ready.filter { it.recipeId in favorites },
  oneAway = oneAway.filter { it.recipeId in favorites },
  twoAway = twoAway.filter { it.recipeId in favorites },
  notYet = notYet.filter { it.recipeId in favorites },
)
