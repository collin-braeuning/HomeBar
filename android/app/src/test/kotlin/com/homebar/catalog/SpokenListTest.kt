package com.homebar.catalog

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** REC-020: a card's spoken lines, joined by the system's "and" list format. */
// Robolectric for `android.icu`, which is a stub on the plain JVM. API 35 as in AccessibilityGateTest.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SpokenListTest {

  private val lines = listOf("A", "B", "C")

  @Test
  fun `US English joins one, two and three lines`() {
    assertEquals("A", spokenList(lines.take(1), Locale.US))
    assertEquals("A and B", spokenList(lines.take(2), Locale.US))
    assertEquals("A, B, and C", spokenList(lines, Locale.US))
  }

  @Test
  fun `UK English has no comma before the and`() {
    assertEquals("A, B and C", spokenList(lines, Locale.UK))
  }

  @Test
  fun `another language still joins in English`() {
    assertEquals("A and B", spokenList(lines.take(2), Locale.GERMANY))
  }

  @Test
  fun `a locale with no region works`() {
    assertEquals("A, B, and C", spokenList(lines, Locale.FRENCH))
  }

  @Test
  fun `no lines give no text`() {
    assertEquals("", spokenList(emptyList(), Locale.US))
  }
}
