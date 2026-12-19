package com.homebar.pantry

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/**
 * A fake for presenter tests (T068): holds an owned set, nothing more. The transitions themselves
 * are asserted against the real Room-backed store in [PantryRepositoryTest]; this fake exists so
 * the state layer can be tested without Robolectric.
 *
 * [writeFailure] makes every write throw; [observeFailure] makes the observation emit the current
 * set and then throw, which is how a store that was readable and then is not looks.
 */
class FakePantryRepository(initial: Set<String> = emptySet()) : PantryRepository {
  private val state = MutableStateFlow(initial)
  val writes = mutableListOf<Pair<String, Boolean>>()
  var writeFailure: Throwable? = null
  var observeFailure: Throwable? = null

  override fun observeOwned(): Flow<Set<String>> {
    val failure = observeFailure ?: return state
    return flow {
      emit(state.value)
      throw failure
    }
  }

  override suspend fun owned(): Set<String> = state.value

  override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean {
    writes += ingredientId to owned
    writeFailure?.let { throw it }
    val changed = (ingredientId in state.value) != owned
    state.value = if (owned) state.value + ingredientId else state.value - ingredientId
    return changed
  }
}
