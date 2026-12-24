package com.homebar.pantry

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

  /** When false a write is recorded and reported as done, but the observed set never changes. */
  var applyWrites = true

  /** When set, a write waits on it after being recorded: a write still in flight. */
  var writeGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

  /** Sets the observed set without a write, as another writer or a late emission would. */
  fun emit(owned: Set<String>) {
    state.value = owned
  }

  private val observed = MutableStateFlow<Set<String>?>(null)

  /**
   * Waits until an observer has handled [owned]. A StateFlow drops a value replaced before it is
   * collected, so a test that needs two changes seen must wait between them.
   */
  suspend fun awaitObserved(owned: Set<String>) {
    observed.first { it == owned }
  }

  override fun observeOwned(): Flow<Set<String>> {
    val failure =
      observeFailure
        ?: return flow {
          state.collect {
            emit(it)
            observed.value = it
          }
        }
    return flow {
      emit(state.value)
      throw failure
    }
  }

  override suspend fun owned(): Set<String> = state.value

  override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean {
    writes += ingredientId to owned
    writeGate?.await()
    writeFailure?.let { throw it }
    if (!applyWrites) return true
    val changed = (ingredientId in state.value) != owned
    state.value = if (owned) state.value + ingredientId else state.value - ingredientId
    return changed
  }
}
