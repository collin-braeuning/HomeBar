package com.homebar.drawing

import com.homebar.catalog.CatalogSource
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.Fruit
import com.homebar.catalog.Garnish
import com.homebar.catalog.GarnishShape
import com.homebar.catalog.Glass
import com.homebar.catalog.Ice
import com.homebar.theme.DrawingColor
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

/** Reading `drawings.json` (DRW-002 to DRW-009). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class DrawingsTest {

  private fun read(text: String) = Drawings.read { text }

  /**
   * A file whose every glass is one circle, but for the rocks glass, which has [shapes]. Every garnish
   * is a gold dot, but for the slice, a band worked out for the glass, drawn behind it in its fruit's
   * rind.
   */
  private fun file(
    shapes: String,
    version: String = "3",
    glasses: List<String> = Glass.entries.map { it.wire },
  ): String {
    val drawn =
      glasses.joinToString { name ->
        """"$name": {"shapes": [${if (name == "rocks") shapes else CIRCLE}], $ON_A_GLASS}"""
      }
    val fruits = Fruit.entries.joinToString { """"${it.wire}": ${if (it == Fruit.LEMON) LEMON else LIME}""" }
    val dotted = GarnishShape.entries.filter { it != GarnishShape.SLICE }
    val each = dotted.joinToString { """"${it.wire}": [{"circle": [1, 2, 3], "paint": "gold"}]""" }
    val rules = GarnishShape.entries.joinToString { """"${it.wire}": ${rule(it)}""" }
    return """{"drawingsVersion": $version, "colors": {"gold": "#FFD700"}, "fruits": {$fruits},
      "glasses": {$drawn}, "shapes": {$each}, "garnishes": {$rules}}"""
  }

  private fun rule(shape: GarnishShape) = when (shape) {
    GarnishShape.SLICE, GarnishShape.PINEAPPLE, GarnishShape.PASSION_FRUIT -> """{"at": "edge"}"""
    GarnishShape.SALT_RIM, GarnishShape.SUGAR_RIM -> """{"at": "rim"}"""
    GarnishShape.CELERY -> """{"tries": ["middle"]}"""
    else -> """{"tries": ["right", "left", "middle"]}"""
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
  fun `every garnish of the shipped file has its shapes and a place on every glass`() {
    val drawings = Drawings.read(FixtureLoader.shipped())
    assertEquals(16, Garnish.entries.size)
    Glass.entries.forEach { glass ->
      val drawn = checkNotNull(drawings.glass(glass))
      assertEquals(Garnish.entries.toSet(), drawn.elements.keys)
      assertEquals(GarnishShape.entries.toSet(), drawn.rules.keys)
      drawn.elements.forEach { (garnish, elements) ->
        // Every garnish has colors of its own, whatever the drink.
        val paints = elements.map { it.paint }
        assertTrue("${glass.wire} with $garnish", paints.isNotEmpty() && paints.all { it is Paint.Fixed })
        val place = places(listOf(garnish), drawn.rules).single().second
        drawn.point(garnish.shape, place)
      }
    }
  }

  @Test
  fun `a garnish has its colors, moves to its place and goes on its side of the glass`() {
    val rocks = checkNotNull(read(file(CIRCLE)).glass(Glass.ROCKS))
    assertEquals(Rim(10f, 110f, 34f), rocks.rim)
    val slice = rocks.placed(listOf(Garnish(GarnishShape.SLICE, Fruit.LEMON)))
    assertTrue(slice.front.isEmpty())
    val band = slice.behind.single()
    assertEquals(Paint.Fixed(DrawingColor(light = 0x99CCFF, dark = 0x003366)), band.paint)
    assertEquals(listOf(4f, true), listOf(band.strokeWidth, band.roundCaps))
    val box = band.path.getBounds()
    assertEquals(listOf(50f, 30f, 70f, 35f), listOf(box.left, box.top, box.right, box.bottom))
    val cherry = rocks.placed(listOf(Garnish(GarnishShape.CHERRY)))
    assertTrue(cherry.behind.isEmpty())
    assertEquals(Paint.Fixed(DrawingColor(0xFFD700)), cherry.front.single().paint)
  }

  @Test
  fun `any fault in a garnish, a fruit or a color makes the whole file unreadable`() {
    val good = file(CIRCLE)
    fun assertFault(from: String, to: String) {
      assertTrue(from, from in good)
      assertFails(DrawingsFailure.BAD_CONTENTS, good.replaceFirst(from, to))
    }
    assertNull(read(good).failure)
    listOf(
      // A garnish that is missing, that CAT-062 doesn't have, or that doesn't say where it goes.
      """"mint": {"tries"""" to """"thyme": {"tries"""",
      """"garnishes": {""" to """"garnishes": {"thyme": {"at": "edge"}, """,
      """{"at": "edge"}""" to """{}""",
      """{"at": "edge"}""" to """{"at": "stem"}""",
      """{"tries": ["middle"]}""" to """{"tries": []}""",
      """{"tries": ["middle"]}""" to """{"tries": ["top"]}""",
      """{"tries": ["middle"]}""" to """{"tries": ["middle", "middle"]}""",
      // A shape or a place that a glass doesn't have, or a shape that is in both lists.
      """"mint": [{"circle"""" to """"star": [{"circle"""",
      """"sized": {"slice"""" to """"sized": {"ribbon"""",
      """"sized": {""" to """"sized": {"mint": [$CIRCLE], """,
      """"pineapple": $EDGE""" to """"apple": $EDGE""",
      """"pineapple": $EDGE""" to """"pineapple": [[60, 30]]""",
      """"left": [30, 30], """ to "",
      """"left": [30, 30]""" to """"left": [30]""",
      """"rim": [60, 34]""" to """"rim": [60]""",
      """, "rim": [60, 34]""" to "",
      // A fruit that is missing or isn't three colors.
      """"grapefruit": {""" to """"plum": {""",
      """"flesh": "#111111"""" to """"pith": "#111111"""",
      """"flesh": "#111111"""" to """"flesh": "green"""",
      // A color or a paint that doesn't exist, or isn't a color.
      """"paint": "rind"""" to """"paint": "sea"""",
      """"paint": "gold"""" to """"paint": "silver"""",
      """"gold": "#FFD700"""" to """"gold": "FFD700"""",
      """"gold": "#FFD700"""" to """"gold": "#FFD70"""",
      """"gold": "#FFD700"""" to """"gold": "#+FD700"""",
      """"gold": "#FFD700"""" to """"gold": 7""",
      """, "dark": "#003366"""" to "",
      // A glass without one of its other parts.
      """"top": 34""" to """"top": "34"""",
      """"rim": {""" to """"brim": {""",
      """"behind": ["slice"]""" to """"behind": ["thyme"]""",
      """"behind": ["slice"]""" to """"beyond": ["slice"]""",
    ).forEach { (from, to) -> assertFault(from, to) }
  }

  @Test
  fun `each kind of ice has its colors and goes behind the glass or on its drink`() {
    val rocks = checkNotNull(read(file(CIRCLE)).glass(Glass.ROCKS))
    assertEquals(Ice.entries - Ice.NONE, rocks.ice.keys.toList())
    val cubes = rocks.ice.getValue(Ice.CUBES)
    assertTrue(cubes.above.isEmpty())
    assertEquals(Paint.Ice, cubes.inside.single().paint)
    val crushed = rocks.ice.getValue(Ice.CRUSHED)
    assertEquals(Paint.Ice, crushed.above.single().paint)
    assertTrue(crushed.inside.isEmpty())
  }

  @Test
  fun `a glass without every kind of ice makes the whole file unreadable`() {
    val good = file(CIRCLE)
    listOf(
      """"ice": {"cubes"""" to """"snow": {"cubes"""",
      """"large": {""" to """"shaved": {""",
      """"large": {""" to """"none": {"above": [], "inside": [$CUBE]}, "large": {""",
      """"above": [], "inside": [$CUBE]""" to """"above": [], "inside": []""",
      """"above": [], "inside": [$CUBE]""" to """"inside": [$CUBE]""",
    ).forEach { (from, to) ->
      assertTrue(from, from in good)
      assertFails(DrawingsFailure.BAD_CONTENTS, good.replaceFirst(from, to))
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
    assertFails(DrawingsFailure.UNKNOWN_VERSION, file(CIRCLE, version = "\"3\""))
    assertFails(DrawingsFailure.UNKNOWN_VERSION, "{}")
  }

  @Test
  fun `any fault in the contents makes the whole file unreadable`() {
    assertNull(read(file(CIRCLE)).failure)
    val names = Glass.entries.map { it.wire }
    assertFails(DrawingsFailure.BAD_CONTENTS, "[]")
    assertFails(DrawingsFailure.BAD_CONTENTS, """{"drawingsVersion": 3}""")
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
      """{"circle": [1, 2, 3], "paint": "silver"}""",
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
    Glass.entries.forEach {
      assertTrue(drinkElements(drawings, it, Ice.CUBES, listOf(Garnish(GarnishShape.CHERRY))).isEmpty())
    }
  }

  private companion object {
    const val CIRCLE = """{"circle": [60, 75, 20], "paint": "glass"}"""
    const val SKY = """{"light": "#99CCFF", "dark": "#003366"}"""
    const val LEMON = """{"peel": "#FFD700", "rind": $SKY, "flesh": "#222222"}"""
    const val LIME = """{"peel": "#00FF00", "rind": "#00FF00", "flesh": "#111111"}"""
    const val EDGE = """[[60, 30], [40, 30], [20, 30]]"""
    const val SPOTS = """{"right": [70, 30], "left": [30, 30], "middle": [50, 30]}"""
    const val CUBE = """{"rect": [30, 50, 20, 20], "paint": "ice"}"""

    const val ICE =
      """{"cubes": {"above": [], "inside": [$CUBE]}, "large": {"above": [], "inside": [$CUBE]},
      "crushed": {"above": [$CUBE], "inside": []}}"""

    /** What each glass has besides its shapes. */
    const val ON_A_GLASS =
      """"rim": {"left": 10, "right": 110, "top": 34},
      "places": {"slice": $EDGE, "pineapple": $EDGE, "passion-fruit": $EDGE, "peel": $SPOTS, "cherry": $SPOTS,
        "mint": $SPOTS, "berry": $SPOTS, "celery": {"middle": [50, 30]}, "rim": [60, 34]},
      "sized": {"slice": [{"rect": [-10, 0, 20, 5], "paint": "rind", "stroke": 4, "round": true}]},
      "behind": ["slice"], "ice": $ICE"""
  }
}
