package com.homebar.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.slack.circuit.runtime.presenter.Presenter

class WelcomePresenter(private val greetings: GreetingProvider) : Presenter<WelcomeScreen.State> {

  @Composable
  override fun present(): WelcomeScreen.State {
    val greeting = remember(greetings) { greetings.welcome() }
    return WelcomeScreen.State(greeting = greeting)
  }
}
