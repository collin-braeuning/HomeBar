package com.homebar.testing

import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.test.CircuitReceiveTurbine

/**
 * Waits for a state of type [S] that satisfies [expected], skipping any before it. A state that never
 * comes fails with Turbine's timeout.
 *
 * Use this rather than `expectMostRecentItem()`, which does not wait. A presenter that loads on
 * Dispatchers.IO can emit after the event that caused the state has returned, and
 * `expectMostRecentItem()` then fails with "No item was found".
 */
suspend inline fun <reified S : CircuitUiState> CircuitReceiveTurbine<in S>.awaitState(
  expected: (S) -> Boolean = { true },
): S {
  while (true) {
    val state: Any? = awaitItem()
    if (state is S && expected(state)) return state
  }
}

/**
 * Sends [event] to [eventSink], then waits for the state it should lead to:
 * ```
 * state = send(state.eventSink, Event.QueryChanged("lime")) { it.criteria.query == "lime" }
 * ```
 * [expected] must be false of the state before the event, or an earlier emission can satisfy it. An
 * event that changes nothing emits nothing, so there is no state to wait for.
 */
suspend inline fun <E : CircuitUiEvent, reified S : CircuitUiState> CircuitReceiveTurbine<in S>.send(
  noinline eventSink: (E) -> Unit,
  event: E,
  expected: (S) -> Boolean,
): S {
  eventSink(event)
  return awaitState(expected)
}
