package com.homebar.ingredients

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.Diagnostics
import com.homebar.pantry.PantryRepository
import com.slack.circuit.retained.produceRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Derives [IngredientsScreen.State] from the catalog and the pantry. The visible list is derived
 * here on every composition from the catalog, the pantry and the criteria, never stored as a second
 * source of truth (Principle II). It reports catalog skips to nobody:
 * [com.homebar.catalog.CatalogPresenter] reads the same document and already reports them, so
 * reporting here would log each twice. It does report orphaned pantry marks (FR-018).
 */
class IngredientsPresenter(
  private val repository: CatalogRepository,
  private val pantry: PantryRepository,
  private val diagnostics: Diagnostics = object : Diagnostics {
    override fun recipeSkipped(record: com.homebar.catalog.SkipRecord) {}
    override fun ingredientSkipped(record: com.homebar.catalog.IngredientSkipRecord) {}
    override fun catalogFailed(reason: String) {}
  },
  /** Debug-only launch seed (005): the criteria the retained filter state starts from. */
  private val initialCriteria: FilterCriteria = FilterCriteria(),
) : Presenter<IngredientsScreen.State> {

  @Composable
  override fun present(): IngredientsScreen.State {
    // Retained and unkeyed for the reasons given in CatalogPresenter: the producer re-runs on
    // re-entry, so the guard stops a second read of the asset.
    val result by
      produceRetainedState<CatalogLoadResult?>(initialValue = null) {
        if (value != null) return@produceRetainedState
        value = withContext(Dispatchers.IO) { repository.load() }
      }

    val stored by
      produceRetainedState<Set<String>>(initialValue = emptySet()) {
        // A failed read keeps the last set rather than emptying the list (pantry.md, "When the
        // store fails"): the collector ends, the value stays.
        try {
          pantry.observeOwned().collect { value = it }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Throwable) {
          diagnostics.pantryFailed("observe", e.errorType())
        }
      }
    // Retained, not saveable (FR-016, FR-025). The criteria must outlive a configuration change and
    // this destination leaving composition, and must NOT outlive the process. RootUi parks a
    // departed destination in a RetainedStateHolder keyed by destination, which is what lets
    // rememberRetained survive the departure. rememberSaveable also fixed the destination switch,
    // but it writes to saved instance state, which Android restores after process death: filters
    // would come back where iOS, whose criteria live in an in-memory store, shows the whole list.
    // That diverges from iOS (Principle III) and breaches FR-016 ("a new session starts with the
    // whole list"). Do not switch this back to rememberSaveable or add a Saver.
    var criteria by rememberRetained { mutableStateOf(initialCriteria) }
    // The latest tapped state per ingredient, until its write lands: the row answers at once and
    // two taps in one frame end on the last action (pantry.md, P11/P12).
    val desired = remember { mutableStateMapOf<String, Boolean>() }
    val writes = remember { mutableMapOf<String, Job>() }
    val scope = rememberCoroutineScope()

    // An override ends when the store agrees with it, so the row never shows the old state between a
    // successful write and its emission. Only the latest tap leaves an override, so this is also only
    // the latest tap.
    LaunchedEffect(stored) {
      desired.keys.toList().forEach { id -> if (desired[id] == (id in stored)) desired.remove(id) }
    }

    val owned = stored.toMutableSet().also { set ->
      desired.forEach { (id, on) -> if (on) set += id else set -= id }
    }

    return when (val r = result) {
      null -> IngredientsScreen.State.Loading
      is CatalogLoadResult.Failed -> IngredientsScreen.State.Error
      is CatalogLoadResult.Loaded -> if (r.ingredients.isEmpty()) IngredientsScreen.State.Empty else {
        val all = remember(r) { r.ingredients.inDisplayOrder() }
        val known = remember(all) { all.mapTo(HashSet()) { it.id } }
        LaunchedEffect(stored, known) {
          val orphans = stored.count { it !in known }
          if (orphans > 0) diagnostics.orphanedPantry(orphans)
        }
        // Marks for ingredients the catalog lacks are kept in the store but are not owned things the
        // person can see, so they must not count: an owned-only filter over orphans alone is an empty
        // bar, not "no matches" (FR-018, FR-010).
        val visibleOwned = owned.filterTo(HashSet()) { it in known }
        IngredientsScreen.State.Loaded(
          ingredients = all.filtered(criteria, visibleOwned),
          owned = visibleOwned,
          criteria = criteria,
          total = all.size,
        ) { event ->
          when (event) {
            is IngredientsScreen.Event.ToggleOwned -> {
              // From the latest tap, else the store: not from the composed set, which is a frame
              // behind when two taps land in one frame.
              val target = !(desired[event.ingredientId] ?: (event.ingredientId in stored))
              desired[event.ingredientId] = target
              writes[event.ingredientId]?.cancel()
              writes[event.ingredientId] =
                scope.launch {
                  try {
                    val changed = pantry.setOwned(event.ingredientId, target)
                    // A write that landed keeps its override until the store agrees (the effect
                    // above): dropping it here would show the old state until the emission
                    // arrives. A write that changed nothing emits nothing, so it settles here.
                    if (!changed && desired[event.ingredientId] == target) desired.remove(event.ingredientId)
                  } catch (e: CancellationException) {
                    throw e
                  } catch (e: Throwable) {
                    diagnostics.pantryFailed("write", e.errorType())
                    // The ingredient returns to the store's state. Only the latest tap clears the
                    // override; a superseded one leaves it. Other marks are untouched.
                    if (desired[event.ingredientId] == target) desired.remove(event.ingredientId)
                  }
                }
            }
            is IngredientsScreen.Event.QueryChanged -> criteria = criteria.copy(query = event.query)
            is IngredientsScreen.Event.CategoryToggled ->
              criteria =
                criteria.copy(
                  categories =
                    if (event.category in criteria.categories) criteria.categories - event.category
                    else criteria.categories + event.category
                )
            is IngredientsScreen.Event.OwnedOnlyChanged ->
              criteria = criteria.copy(ownedOnly = event.on)
            IngredientsScreen.Event.ClearFilters -> criteria = FilterCriteria()
          }
        }
      }
    }
  }
}

private fun Throwable.errorType(): String = this::class.java.simpleName.ifEmpty { "Throwable" }

/**
 * `filtering.md#ordering`: by normalised name, ascending. The normalised form is what puts
 * "Crème de cassis" before "Creme fraiche". Plain string comparison on purpose — a locale-aware
 * collator would reorder under Turkish and other locales, and the two platforms must agree.
 * Normalised names are unique (the decoder rejects duplicates), so there are no ties.
 */
internal fun List<Ingredient>.inDisplayOrder(): List<Ingredient> =
  sortedBy { normalizeIngredientName(it.name) }
