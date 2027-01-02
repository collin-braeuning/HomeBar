package com.homebar.settings

import com.homebar.catalog.RecordingDiagnostics
import com.homebar.catalog.StoreOperation
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the reporting test build adds to Settings. No build of the unit tests is one. */
class ReportingTestTest {

  private class StoreFailures : com.homebar.catalog.Diagnostics by RecordingDiagnostics() {
    val failures = mutableListOf<String>()

    override fun pantryFailed(operation: StoreOperation, errorType: String) {
      failures += "pantry ${operation.wire} $errorType"
    }

    override fun recipePreferencesFailed(operation: StoreOperation, errorType: String) {
      failures += "preferences ${operation.wire} $errorType"
    }
  }

  private val diagnostics = StoreFailures()

  @Test
  fun `a build without the flag has no test rows`() = runTest {
    SettingsPresenter("1.2.3", openLink = {}).test { assertFalse(awaitItem().reportingTest) }
  }

  @Test
  fun `test error sends the two store failures in turn`() = runTest {
    SettingsPresenter("1.2.3", openLink = {}, ReportingTest(diagnostics)).test {
      val state = awaitItem()
      assertTrue(state.reportingTest)
      repeat(3) { state.eventSink(SettingsScreen.Event.TestErrorPressed) }
    }
    assertEquals(
      listOf("pantry write ReportingTest", "preferences write ReportingTest", "pantry write ReportingTest"),
      diagnostics.failures,
    )
  }

  @Test
  fun `test crash ends the app`() = runTest {
    SettingsPresenter("1.2.3", openLink = {}, ReportingTest(diagnostics)).test {
      val state = awaitItem()
      assertThrows(IllegalStateException::class.java) { state.eventSink(SettingsScreen.Event.TestCrashPressed) }
    }
  }
}
