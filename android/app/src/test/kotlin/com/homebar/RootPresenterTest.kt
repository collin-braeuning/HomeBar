package com.homebar

import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RootPresenterTest {

  @Test
  fun `starts on recipes`() = runTest {
    RootPresenter().test { assertEquals(Destination.RECIPES, awaitItem().destination) }
  }

  @Test
  fun `selecting a destination changes only the destination`() = runTest {
    RootPresenter().test {
      val first = awaitItem()
      first.eventSink(RootEvent.Select(Destination.INGREDIENTS))
      assertEquals(Destination.INGREDIENTS, awaitItem().destination)
    }
  }

  @Test
  fun `switching away and back returns to the same destination`() = runTest {
    RootPresenter().test {
      awaitItem().eventSink(RootEvent.Select(Destination.INGREDIENTS))
      awaitItem().eventSink(RootEvent.Select(Destination.RECIPES))
      assertEquals(Destination.RECIPES, awaitItem().destination)
    }
  }

  @Test
  fun `a recognised launch extra selects that destination`() {
    assertEquals(Destination.INGREDIENTS, parseStartDestination("ingredients"))
    assertEquals(Destination.RECIPES, parseStartDestination("recipes"))
  }

  @Test
  fun `an absent launch extra gives the default`() {
    assertEquals(Destination.RECIPES, parseStartDestination(null))
  }

  @Test
  fun `an unrecognised launch extra gives the default`() {
    assertEquals(Destination.RECIPES, parseStartDestination("settings"))
    assertEquals(Destination.RECIPES, parseStartDestination(""))
  }
}
