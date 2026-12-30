package com.homebar.drawing

import com.homebar.catalog.CatalogSource
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.Garnish
import com.homebar.catalog.Glass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.IOException

/** Reading `drawings.json` (DRW-002 to DRW-005, DRW-009). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class DrawingsTest {

  private fun read(text: String) = Drawings.read { text }

  /** A file whose every glass is one circle, but for the rocks glass, which has [shapes]. */
  private fun file(
    shapes: String,
    version: String = "1",
    glasses: List<String> = Glass.entries.map { it.wire },
  ): String {
    val drawn =
      glasses.joinToString { name ->
        """"$name": {"shapes": [${if (name == "rocks") shapes else CIRCLE}]}"""
      }
    return """{"drawingsVersion": $version, "glasses": {$drawn}}"""
  }

  private fun assertFails(expected: DrawingsFailure, text: String) {
    val drawings = read(text)
    assertEquals(text, expected, drawings.failure)
    Glass.entries.forEach { assertTrue(drawings.shape(it).isEmpty()) }
  }

  @Test
  fun `the shipped file reads and has all 11 glasses`() {
    val drawings = Drawings.read(FixtureLoader.shipped())
    assertNull(drawings.failure)
    assertEquals(11, Glass.entries.size)
    Glass.entries.forEach { glass ->
      val paints = drawings.shape(glass).map { it.paint }
      assertTrue(glass.wire, Paint.Glass in paints && Paint.Liquid in paints)
    }
  }

  @Test
  fun `a shape has what the file gives it`() {
    val drawings =
      read(
        file(
          """{"path": "M0 0h10v20z", "paint": "glass", "stroke": 9, "round": true},
          {"rect": [10, 20, 30, 10], "corner": 0, "turn": 90, "paint": "ice"},
          {"rect": [10, 20, 30, 10], "turn": 90, "about": [10, 20], "paint": "stem"},
          {"circle": [50, 60, 5], "paint": "liquid"}""",
        ),
      )
    assertNull(drawings.failure)
    val (outline, turned, about, circle) = drawings.shape(Glass.ROCKS)
    assertEquals(listOf(Paint.Glass, 9f, true), listOf(outline.paint, outline.strokeWidth, outline.roundCaps))
    assertNull(circle.strokeWidth)
    assertFalse(circle.roundCaps)
    fun DrawingElement.box() = path.getBounds().let { listOf(it.left, it.top, it.right, it.bottom) }
    fun assertBox(expected: List<Float>, element: DrawingElement) =
      expected.zip(element.box()).forEach { (want, got) -> assertEquals(want, got, 0.01f) }
    assertBox(listOf(0f, 0f, 10f, 20f), outline)
    // A quarter turn about its own center, then about its corner.
    assertBox(listOf(20f, 10f, 30f, 40f), turned)
    assertBox(listOf(0f, 20f, 10f, 50f), about)
    assertBox(listOf(45f, 55f, 55f, 65f), circle)
  }

  @Test
  fun `a file that is not there, not JSON or of another version says so`() {
    val missing = Drawings.read(CatalogSource { throw IOException("no such file") })
    assertEquals(DrawingsFailure.NOT_FOUND, missing.failure)
    assertFails(DrawingsFailure.NOT_JSON, "{ not json")
    assertFails(DrawingsFailure.UNKNOWN_VERSION, file(CIRCLE, version = "2"))
    assertFails(DrawingsFailure.UNKNOWN_VERSION, file(CIRCLE, version = "\"1\""))
    assertFails(DrawingsFailure.UNKNOWN_VERSION, "{}")
  }

  @Test
  fun `any fault in the contents makes the whole file unreadable`() {
    assertNull(read(file(CIRCLE)).failure)
    val names = Glass.entries.map { it.wire }
    assertFails(DrawingsFailure.BAD_CONTENTS, "[]")
    assertFails(DrawingsFailure.BAD_CONTENTS, """{"drawingsVersion": 1}""")
    assertFails(DrawingsFailure.BAD_CONTENTS, file(CIRCLE, glasses = names - "tiki"))
    assertFails(DrawingsFailure.BAD_CONTENTS, file(CIRCLE, glasses = names + "teacup"))
    listOf(
      "",
      "7",
      """{"paint": "glass"}""",
      """{"circle": [1, 2, 3], "rect": [1, 2, 3, 4], "paint": "glass"}""",
      """{"circle": [1, 2], "paint": "glass"}""",
      """{"circle": [1, 2, "3"], "paint": "glass"}""",
      """{"rect": [1, 2, 3], "paint": "glass"}""",
      """{"rect": [1, 2, 3, 4], "turn": 5, "about": [1], "paint": "glass"}""",
      """{"rect": [1, 2, 3, 4], "corner": "5", "paint": "glass"}""",
      """{"circle": [1, 2, 3]}""",
      """{"circle": [1, 2, 3], "paint": "gold"}""",
      """{"circle": [1, 2, 3], "paint": "glass", "round": 1}""",
      """{"path": "", "paint": "glass"}""",
      """{"path": "L1 2", "paint": "glass"}""",
      """{"path": "M1 2L3", "paint": "glass"}""",
      """{"path": "M1 2Q3 4 5 6", "paint": "glass"}""",
      """{"path": "M1 2A3 4 0 0 1 5 6", "paint": "glass"}""",
      """{"path": "M1 2z3", "paint": "glass"}""",
      """{"path": "M1 2#", "paint": "glass"}""",
    ).forEach { assertFails(DrawingsFailure.BAD_CONTENTS, file(it)) }
  }

  @Test
  fun `with no drawings a drink has nothing to draw, its garnish included`() {
    val drawings = read("")
    assertNotNull(drawings.failure)
    Glass.entries.forEach { assertTrue(drinkElements(drawings, it, Garnish.CHERRY).isEmpty()) }
  }

  private companion object {
    const val CIRCLE = """{"circle": [60, 75, 20], "paint": "glass"}"""
  }
}
