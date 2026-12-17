package com.homebar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter

/** The two top-level destinations (FR-025, research R10). */
enum class Destination {
  RECIPES,
  INGREDIENTS,
}

/** Intent extra read in debug builds only, so screenshot capture can be scripted. */
const val START_DESTINATION_EXTRA = "startDestination"

/**
 * Parses the launch extra: `recipes` or `ingredients`, case-insensitive. Absent or
 * unrecognised values give [Destination.RECIPES], the default start.
 */
fun parseStartDestination(extra: String?): Destination =
  Destination.entries.firstOrNull { it.name.equals(extra, ignoreCase = true) }
    ?: Destination.RECIPES

data class RootState(val destination: Destination, val eventSink: (RootEvent) -> Unit) :
  CircuitUiState

sealed interface RootEvent : CircuitUiEvent {
  data class Select(val destination: Destination) : RootEvent
}

/**
 * Which top-level destination is showing. Saved, so rotation or process death returns the
 * reader to the destination they were on. It deliberately knows nothing else: each destination
 * owns its own navigation stack and scroll state (see [HomeBarRoot]), so switching changes
 * this value and nothing else.
 */
class RootPresenter : Presenter<RootState> {
  @Composable override fun present(): RootState = rememberRootState()
}

/**
 * The root's state as a plain composable. [RootPresenter] delegates here so the logic is tested
 * as a presenter, while the Activity and tests call this directly: Circuit's lint forbids
 * calling `present()` from a UI composable, and the root is the one place that has to.
 */
@Composable
fun rememberRootState(start: Destination = Destination.RECIPES): RootState {
  var destination by rememberSaveable { mutableStateOf(start) }
  return RootState(destination) { event ->
    when (event) {
      is RootEvent.Select -> destination = event.destination
    }
  }
}
