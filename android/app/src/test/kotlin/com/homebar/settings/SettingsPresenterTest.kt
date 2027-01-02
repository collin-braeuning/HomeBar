package com.homebar.settings

import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsPresenterTest {

  @Test
  fun `shows the version it was given`() = runTest {
    SettingsPresenter("1.2.3", openLink = {}).test { assertEquals("1.2.3", awaitItem().version) }
  }

  @Test
  fun `pressing the privacy policy opens its published address`() = runTest {
    val opened = mutableListOf<String>()
    SettingsPresenter("1.2.3", openLink = { opened += it }).test {
      awaitItem().eventSink(SettingsScreen.Event.PrivacyPolicyPressed)
    }
    assertEquals(listOf("https://collin-braeuning.github.io/HomeBar/privacy"), opened)
  }
}
