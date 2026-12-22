package com.homebar.scenario

import com.homebar.pantry.PantryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A pantry that lives only for one scenario render or debug launch (data-model.md, "Scenario
 * inputs"): seeded with exactly the scenario's owned ids and never touching the device's stored
 * pantry (spec FR-015).
 */
class InMemoryPantryRepository(owned: Set<String>) : PantryRepository {
  private val state = MutableStateFlow(owned)

  override fun observeOwned(): Flow<Set<String>> = state.asStateFlow()

  override suspend fun owned(): Set<String> = state.value

  override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean {
    val changed = (ingredientId in state.value) != owned
    if (changed) state.value = if (owned) state.value + ingredientId else state.value - ingredientId
    return changed
  }
}
