package com.homebar

import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
  fun `settings is the third destination, after recipes and ingredients`() = runTest {
    assertEquals(
      listOf(Destination.RECIPES, Destination.INGREDIENTS, Destination.SETTINGS),
      Destination.entries.toList(),
    )
    RootPresenter().test {
      awaitItem().eventSink(RootEvent.Select(Destination.SETTINGS))
      assertEquals(Destination.SETTINGS, awaitItem().destination)
    }
  }

  @Test
  fun `a recognised launch extra selects that destination`() {
    assertEquals(Destination.SETTINGS, parseStartDestination("settings"))
    assertEquals(Destination.INGREDIENTS, parseStartDestination("ingredients"))
    assertEquals(Destination.RECIPES, parseStartDestination("recipes"))
  }

  @Test
  fun `an absent launch extra gives the default`() {
    assertEquals(Destination.RECIPES, parseStartDestination(null))
  }

  @Test
  fun `an unrecognised launch extra gives the default`() {
    assertEquals(Destination.RECIPES, parseStartDestination("account"))
    assertEquals(Destination.RECIPES, parseStartDestination(""))
  }

  private val oldFashioned = "6aa052e5-d35d-5d5e-8e77-8abaa15963e9"

  @Test
  fun `a well formed recipe extra is parsed`() {
    assertEquals(oldFashioned, parseStartRecipe(oldFashioned))
  }

  @Test
  fun `an absent or malformed recipe extra gives none`() {
    assertNull(parseStartRecipe(null))
    assertNull(parseStartRecipe(""))
    assertNull(parseStartRecipe("old-fashioned"))
  }

  @Test
  fun `a recipe extra wins over a disagreeing destination`() {
    assertEquals(Destination.RECIPES, resolveStartDestination("ingredients", oldFashioned))
  }

  @Test
  fun `without a usable recipe extra the destination extra applies`() {
    assertEquals(Destination.INGREDIENTS, resolveStartDestination("ingredients", null))
    assertEquals(Destination.INGREDIENTS, resolveStartDestination("ingredients", "nope"))
    assertEquals(Destination.RECIPES, resolveStartDestination(null, null))
  }
}
