package com.homebar.welcome

import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class WelcomePresenterTest {

  @Test
  fun `presenter emits the greeting from the injected provider`() = runTest {
    val presenter = WelcomePresenter(GreetingProvider { "Welcome to Home Bar" })

    presenter.test {
      assertEquals("Welcome to Home Bar", awaitItem().greeting)
    }
  }
}
