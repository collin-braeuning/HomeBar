package com.homebar.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException

/**
 * The saved preferences as a presenter reads them, starting from what [preferences] already has.
 * Not retained on purpose: a screen returned to starts from the current value, not an old copy. A
 * failed observation keeps what was last had, and the repository reports it.
 */
@Composable
internal fun observedPreferences(preferences: RecipePreferencesRepository): RecipePreferences {
  val saved by
    produceState(initialValue = preferences.current() ?: RecipePreferences(), preferences) {
      try {
        preferences.observe().collect { value = it }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Throwable) {
        // Nothing to do: value stays.
      }
    }
  return saved
}
