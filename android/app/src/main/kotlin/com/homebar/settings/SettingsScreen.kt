package com.homebar.settings

import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/**
 * The third destination (SHL-059): what is sent, the privacy policy and the app's version. It
 * shows nothing from the catalog, so it has one state.
 */
@Parcelize
data object SettingsScreen : ParcelableScreen {

  data class State(
    val version: String,
    /** True only in the reporting test build, which has two more rows. */
    val reportingTest: Boolean = false,
    val eventSink: (Event) -> Unit = {},
  ) : CircuitUiState

  sealed interface Event : CircuitUiEvent {
    data object PrivacyPolicyPressed : Event

    data object TestCrashPressed : Event

    data object TestErrorPressed : Event
  }
}
