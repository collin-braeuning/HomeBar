package com.homebar.settings

import androidx.compose.runtime.Composable
import com.slack.circuit.runtime.presenter.Presenter

/** The published policy (FR-019, FR-020). */
private const val PRIVACY_POLICY_URL = "https://collin-braeuning.github.io/HomeBar/privacy"

/** [openLink] hands the address to the device's browser; with none, nothing happens (REC-058). */
class SettingsPresenter(private val version: String, private val openLink: (String) -> Unit) :
  Presenter<SettingsScreen.State> {

  @Composable
  override fun present(): SettingsScreen.State = SettingsScreen.State(version) { event ->
    when (event) {
      SettingsScreen.Event.PrivacyPolicyPressed -> openLink(PRIVACY_POLICY_URL)
    }
  }
}
