package com.homebar.welcome

import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.ParcelableScreen
import kotlinx.parcelize.Parcelize

/**
 * `ParcelableScreen` rather than `Screen`: Circuit's `Screen` is multiplatform and cannot
 * reference `android.os.Parcelable`, so Android screens that should survive process death
 * opt in explicitly.
 */
@Parcelize
data object WelcomeScreen : ParcelableScreen {
  data class State(val greeting: String) : CircuitUiState
}
