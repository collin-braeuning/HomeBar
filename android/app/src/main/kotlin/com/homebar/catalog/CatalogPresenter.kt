package com.homebar.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.homebar.match.MatchEngine
import com.homebar.match.MatchOutcome
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.preferences.observedPreferences
import com.homebar.preferences.save
import com.homebar.units.DisplayUnit
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.retained.rememberRetained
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
  /** Opens a recipe's source address in the device's browser (REC-058). */
  private val openLink: (String) -> Unit,
  /**
   * Debug-only launch seed: a recipe to select as soon as the catalog has loaded, as a tap would,
   * but with no focus request. An id that is not in the loaded set is ignored.
   */
  private val startRecipeId: String? = null,
  /** A scenario's starting filters. A person's launch always starts with the whole list. */
  private val startFilter: RecipeFilter = RecipeFilter(),
  /** A scenario's quantity for [startRecipeId]. A recipe a person opens starts at 1 (REC-045). */
  private val startQuantity: Int = 1,
  /** A scenario's open filter sheet, with this search; null for a closed one. */
  private val startSheetQuery: String? = null,
  /** A scenario's list search. */
  private val startSearch: String = "",
) : Presenter<CatalogScreen.State> {

  /** The owned set, and whether the last read of it failed (MAT-025, REC-013, REC-014). */
  private data class PantryObservation(val owned: Set<String>? = null, val notice: Boolean = false)

  @Composable
  override fun present(): CatalogScreen.State {
    // Starts in the final state if the shared read has already finished.
    val result by produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }

    // Selection lives only in this state layer. It is saved with the Activity, so it outlives a visit
    // to Ingredients and the system ending the process, and a new launch has none (REC-028). A saved
    // id that did not load reads as none.
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    // Retained, not saved: it outlives a fold and a visit to Ingredients, and a restored process
    // starts again at one drink (REC-045).
    var quantity by rememberRetained { mutableIntStateOf(1) }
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

    // Retained, not saveable: they outlive opening a recipe, switching destination and a recreated
    // activity, and a new session starts with the whole list and no sheet (REC-023).
    var filter by rememberRetained { mutableStateOf(startFilter) }
    var sheet by rememberRetained { mutableStateOf(startSheetQuery?.let { SheetChoices(startFilter, it) }) }
    var listRestarts by rememberRetained { mutableIntStateOf(0) }
    var search by rememberRetained { mutableStateOf(startSearch) }

    // Remembered, so the loading state stays equal to itself.
    val loadingSink =
      remember<(CatalogScreen.Event) -> Unit> {
        { event -> if (event is CatalogScreen.Event.PaneCountChanged) showsTwoPanes = event.showsTwoPanes }
      }

    return when (val r = result) {
      null -> CatalogScreen.State.Loading(loadingSink)

      is CatalogLoadResult.Failed -> CatalogScreen.State.Error

      is CatalogLoadResult.Loaded ->
        if (r.isEmpty) {
          CatalogScreen.State.Empty
        } else {
          val loadedIds = remember(r) { r.recipes.mapTo(HashSet()) { it.id } }
          // Saved, so a rotation (or a visit to Ingredients) does not apply the seed again.
          // The flag is spent whether or not the id matched: one attempt per launch.
          var startSpent by rememberSaveable { mutableStateOf(false) }
          LaunchedEffect(r) {
            if (!startSpent) {
              startSpent = true
              if (startRecipeId != null && startRecipeId in loadedIds) {
                focusRequest = null
                quantity = startQuantity.coerceIn(OpenRecipe.QUANTITIES)
                selectedId = startRecipeId
              }
            }
          }
          // MAT-024: derived from the catalog and the owned set, never stored; `null` while
          // the owned set has not been read, so the list renders ungrouped (REC-007).
          val match =
            remember(r, pantryObservation.owned) {
              pantryObservation.owned?.let { owned -> MatchEngine.match(r.ingredients, r.recipes, owned) }
            }
          // REC-024, MAT-004: filters only narrow what is listed. Matching and the next bottles are still
          // computed over the whole catalog.
          val favorites = saved.favorites

          // The one rule: the list, the "Show" number and closing the open recipe all ask it.
          fun Recipe.passes(chosen: RecipeFilter, among: Set<String>, query: String = search) =
            isListed(chosen, query, among, r.liquorOf)
          val listed = r.recipes.filter { it.passes(filter, favorites) }
          val listedIds = listed.mapTo(HashSet()) { it.id }
          val offeredLiquors = remember(r) { offeredLiquors(r.recipes, r.ingredients, r.liquors) }
          val offeredIngredients = remember(r) { offeredIngredients(r.recipes, r.ingredients) }
          val shownSheet =
            sheet?.let { open ->
              FilterSheet(
                choices = open.choices,
                query = open.query,
                liquors = offeredLiquors,
                ingredients = offeredIngredients.named(open.query),
                shownCount = r.recipes.count { it.passes(open.choices, favorites) },
              )
            }
          // The request first, so no state in between has one without its selection.
          val clearSelection = {
            focusRequest = null
            selectedId = null
            quantity = 1
          }
          // Re-checked on the way out as well as on the way in: a restored id may name no loaded recipe.
          // From the whole catalog, not the filtered list, and likewise its group (REC-024, REC-033).
          val open = r.recipes.firstOrNull { it.id == selectedId }
          val openRecipe =
            open?.let {
              OpenRecipe(it, pantryObservation.owned, match?.resultFor(it.id)?.first, quantity)
            }
          CatalogScreen.State.Loaded(
            recipes = listed,
            total = r.recipes.size,
            nothingListed = if (listed.isEmpty()) nothingListed(filter, r.recipes, favorites) else null,
            sheet = shownSheet,
            listRestarts = listRestarts,
            ingredientNames = r.ingredientNames,
            ingredientCategories = r.ingredientCategories,
            ingredientColors = r.ingredientColors,
            alwaysOwnedIds = r.alwaysOwnedIds,
            selectedRecipeId = open?.id,
            openRecipe = openRecipe,
            match = if (listedIds.size < r.recipes.size) match?.only(listedIds) else match,
            pantryNotice = pantryObservation.notice,
            emptyPantry = pantryObservation.owned?.isEmpty() == true,
            unit = saved.unit ?: DisplayUnit.DEFAULT,
            favorites = favorites,
            filter = filter,
            search = search,
            showsTwoPanes = showsTwoPanes,
            focusRequest = focusRequest?.takeIf { it == selectedId && it in loadedIds },
            eventSink = { event ->
              when (event) {
                is CatalogScreen.Event.Select ->
                  // The invariant: only a recipe in the loaded set can be selected, so a skipped or
                  // unknown id is refused. Selecting the selected recipe changes nothing (REC-029).
                  if (event.recipeId in loadedIds && event.recipeId != selectedId) {
                    // Only with two panes is there a focus to move within this screen.
                    focusRequest = event.recipeId.takeIf { showsTwoPanes }
                    quantity = 1
                    selectedId = event.recipeId
                  }

                // Always passed on, even when it looks like the current unit: what is shown can be a
                // frame behind, and the repository writes nothing for a unit already saved.
                is CatalogScreen.Event.UnitChosen -> scope.save { preferences.setUnit(event.unit) }

                CatalogScreen.Event.SourceTapped -> open?.source?.url?.let(openLink)

                // Each from the quantity now, not the last frame.
                CatalogScreen.Event.QuantityDecreased ->
                  quantity = (quantity - 1).coerceIn(OpenRecipe.QUANTITIES)

                CatalogScreen.Event.QuantityIncreased ->
                  quantity = (quantity + 1).coerceIn(OpenRecipe.QUANTITIES)

                CatalogScreen.Event.Deselect -> clearSelection()

                is CatalogScreen.Event.FavoriteTapped ->
                  if (event.recipeId in loadedIds) {
                    // From what the repository has now, not the last frame.
                    val before = (preferences.current() ?: saved).favorites
                    val favorite = event.recipeId !in before
                    // Decided on the action, not from state: a recipe a filter already hid stays (REC-026).
                    if (!favorite && filter.favoritesOnly && showsTwoPanes && event.recipeId == selectedId &&
                      open?.passes(filter, before) == true
                    ) {
                      clearSelection()
                    }
                    scope.save { preferences.setFavorite(event.recipeId, favorite) }
                  }

                CatalogScreen.Event.FiltersOpened -> if (sheet == null) sheet = SheetChoices(filter)

                // Each from the choices now, not the last frame.
                CatalogScreen.Event.FavoritesChoiceToggled ->
                  sheet = sheet?.let { it.copy(choices = it.choices.copy(favoritesOnly = !it.choices.favoritesOnly)) }

                is CatalogScreen.Event.LiquorChoiceToggled ->
                  sheet =
                    sheet?.let { it.copy(choices = it.choices.copy(liquors = it.choices.liquors.toggled(event.name))) }

                is CatalogScreen.Event.IngredientChoiceToggled ->
                  sheet =
                    sheet?.let {
                      it.copy(
                        choices = it.choices.copy(ingredients = it.choices.ingredients.toggled(event.ingredientId)),
                      )
                    }

                is CatalogScreen.Event.IngredientQueryChanged -> sheet = sheet?.copy(query = event.query)

                CatalogScreen.Event.ChoicesCleared -> sheet = sheet?.copy(choices = RecipeFilter())

                CatalogScreen.Event.SheetDismissed -> sheet = null

                CatalogScreen.Event.ShowTapped ->
                  sheet?.let { shown ->
                    if (shown.choices != filter) {
                      // With one pane the recipe fills the window and stays open (REC-026; why: 008
                      // why: 015 research R7). Beside the list, a recipe the change takes off the list closes.
                      val now = (preferences.current() ?: saved).favorites
                      if (showsTwoPanes && open != null && open.passes(filter, now) &&
                        !open.passes(shown.choices, now)
                      ) {
                        clearSelection()
                      }
                    }
                    // Together, so no state has the new list without its restart.
                    Snapshot.withMutableSnapshot {
                      if (shown.choices != filter) {
                        filter = shown.choices
                        listRestarts++
                      }
                      sheet = null
                    }
                  }

                is CatalogScreen.Event.SearchChanged ->
                  if (event.query != search) {
                    // As "Show" does: beside the list, a recipe the text takes off it closes (REC-026).
                    val now = (preferences.current() ?: saved).favorites
                    if (showsTwoPanes && open != null && open.passes(filter, now) &&
                      !open.passes(filter, now, event.query)
                    ) {
                      clearSelection()
                    }
                    Snapshot.withMutableSnapshot {
                      search = event.query
                      listRestarts++
                    }
                  }

                // Takes nothing off the list, so the open recipe stays.
                CatalogScreen.Event.FiltersCleared ->
                  if (filter.isOn || search.isNotEmpty()) {
                    Snapshot.withMutableSnapshot {
                      filter = RecipeFilter()
                      search = ""
                      listRestarts++
                    }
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

private fun Set<String>.toggled(value: String): Set<String> = if (value in this) this - value else this + value

/** Each group narrowed to [listed], in the engine's order. Next bottles are unchanged. */
private fun MatchOutcome.only(listed: Set<String>): MatchOutcome = copy(
  ready = ready.filter { it.recipeId in listed },
  oneAway = oneAway.filter { it.recipeId in listed },
  twoAway = twoAway.filter { it.recipeId in listed },
  notYet = notYet.filter { it.recipeId in listed },
)
