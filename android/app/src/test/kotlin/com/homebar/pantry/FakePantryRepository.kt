package com.homebar.pantry

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow

/**
 * A fake for presenter tests (T068): holds an owned set, nothing more. The transitions themselves
 * are asserted against the real Room-backed store in [PantryRepositoryTest]; this fake exists so
 * the state layer can be tested without Robolectric.
 */
class FakePantryRepository(initial: Set<String> = emptySet()) : PantryRepository {
  private val state = MutableStateFlow(initial)
  val writes = mutableListOf<Pair<String, Boolean>>()

  override fun observeOwned(): Flow<Set<String>> = state

  override suspend fun owned(): Set<String> = state.value

  override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean {
    writes += ingredientId to owned
    val changed = (ingredientId in state.value) != owned
    state.value = if (owned) state.value + ingredientId else state.value - ingredientId
    return changed
  }
}
