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
}
