package com.homebar.settings

import androidx.compose.runtime.Composable
import com.slack.circuit.runtime.presenter.Presenter

/** The published policy (SHL-060). */
private const val PRIVACY_POLICY_URL = "https://collin-braeuning.github.io/HomeBar/privacy"

/** [openLink] hands the address to the device's browser; with none, nothing happens (REC-058). */
class SettingsPresenter(
  private val version: String,
  private val openLink: (String) -> Unit,
  private val reportingTest: ReportingTest? = null,
) : Presenter<SettingsScreen.State> {

  @Composable
  override fun present(): SettingsScreen.State =
    SettingsScreen.State(version, reportingTest = reportingTest != null) { event ->
      when (event) {
        SettingsScreen.Event.PrivacyPolicyPressed -> openLink(PRIVACY_POLICY_URL)
        SettingsScreen.Event.TestCrashPressed -> reportingTest?.crash()
        SettingsScreen.Event.TestErrorPressed -> reportingTest?.sendError()
      }
    }
}
