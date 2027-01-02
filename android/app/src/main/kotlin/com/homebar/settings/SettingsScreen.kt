package com.homebar.settings

import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/**
 * The third destination (FR-017, FR-018): what is sent, the privacy policy and the app's version. It
 * shows nothing from the catalog, so it has one state.
 */
@Parcelize
data object SettingsScreen : ParcelableScreen {

  data class State(val version: String, val eventSink: (Event) -> Unit = {}) : CircuitUiState

  sealed interface Event : CircuitUiEvent {
    data object PrivacyPolicyPressed : Event
  }
}
