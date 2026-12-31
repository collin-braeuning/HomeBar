package com.homebar.drawing

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.graphics.asAndroidPath
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.Fruit
import com.homebar.catalog.Garnish
import com.homebar.catalog.GarnishShape
import com.homebar.catalog.Glass
import com.homebar.catalog.Ice
import com.homebar.catalog.ownIce
import com.homebar.theme.DrawingColors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.graphics.Paint as AndroidPaint

/** What an element covers, the width of its stroke included. */
private fun DrawingElement.area(): Path {
  val width = strokeWidth ?: return path.asAndroidPath()
  val stroke =
    AndroidPaint().apply {
      style = AndroidPaint.Style.STROKE
      strokeWidth = width
      strokeCap = if (roundCaps) AndroidPaint.Cap.ROUND else AndroidPaint.Cap.BUTT
    }
  return Path().also { stroke.getFillPath(path.asAndroidPath(), it) }
}

/** The box of the curve itself. `computeBounds` would take in a curve's control points too. */
private fun List<DrawingElement>.bounds(): RectF {
  val box = RectF(Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
  forEach { element ->
    // Triples of the fraction along the path, x and y.
    val points = element.area().approximate(0.05f)
    for (i in points.indices step 3) {
      box.left = minOf(box.left, points[i + 1])
      box.top = minOf(box.top, points[i + 2])
      box.right = maxOf(box.right, points[i + 1])
      box.bottom = maxOf(box.bottom, points[i + 2])
    }
  }
  return box
}

private fun overlap(first: Path, second: Path): Boolean {
  val common = Path()
  assertTrue(common.op(first, second, Path.Op.INTERSECT))
  return !common.isEmpty
}

/** How far a float may stray from the edge it sits on. */
private const val SLACK = 0.01f

private fun garnish(element: JsonElement): Garnish {
  val item = element.jsonObject
  fun text(key: String) = item[key]?.jsonPrimitive?.content
  return Garnish(
    GarnishShape.entries.single { it.wire == text("shape") },
    text("fruit")?.let { wire -> Fruit.entries.single { it.wire == wire } },
  )
}

/** Every garnish on every glass (FR-007), on the 120 by 150 grid. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class DrinkDrawingTest {

  private val drawings = Drawings.read(FixtureLoader.shipped())

  private val pairs = Glass.entries.flatMap { glass -> Garnish.entries.map { glass to it } }

  private fun RectF.isWithin(top: Float) = left >= -SLACK &&
    this.top >= top - SLACK &&
    right <= DRAWING_WIDTH + SLACK &&
    bottom <= DRAWING_HEIGHT + SLACK

  @Test
  fun `the garnish touches the glass, reaches its rim and stays by the grid`() {
    assertEquals(176, pairs.size)
    val failures =
      pairs.flatMap { (glass, garnish) ->
        val drawn = checkNotNull(drawings.glass(glass))
        val placed = drawn.placed(listOf(garnish))
        val elements = placed.behind + placed.front
        // With the glass's own ice: the julep cup's cherry and mint sit on its mound.
        val shape = drinkElements(drawings, glass, glass.ownIce, emptyList()).map { it.area() }
        val bounds = elements.bounds()
        listOfNotNull(
          "has no garnish".takeIf { elements.isEmpty() },
          "doesn't touch the glass".takeIf {
            elements.none { element -> shape.any { overlap(element.area(), it) } }
          },
          "stops below the rim: $bounds".takeIf { bounds.top > drawn.rim.top + SLACK },
          // Only the top gives way, by the headroom the drawing keeps for a leaf tip.
          "leaves the grid: $bounds".takeIf { !bounds.isWithin(top = -DRAWING_HEADROOM) },
        ).map { "${glass.wire} with $garnish $it" }
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  @Test
  fun `a glass alone is its own shape inside the grid, and each garnish adds to it`() {
    val cherry = Garnish(GarnishShape.CHERRY)
    val orange = Garnish(GarnishShape.SLICE, Fruit.ORANGE)
    Glass.entries.forEach { glass ->
      val shape = drawings.shape(glass)
      fun size(vararg garnish: Garnish) = drinkElements(drawings, glass, Ice.NONE, garnish.toList()).size
      assertEquals(shape.size, size())
      assertEquals(size(cherry) + size(orange) - shape.size, size(orange, cherry))
      assertTrue("${glass.wire}: ${shape.bounds()}", shape.bounds().isWithin(top = 0f))
    }
  }

  private fun ice(glass: Glass, ice: Ice) =
    drinkElements(drawings, glass, ice, emptyList()).filter { it.paint == Paint.Ice }

  @Test
  fun `every glass draws every kind of ice inside the grid, and none draws none`() {
    val pairs = Glass.entries.flatMap { glass -> Ice.entries.map { glass to it } }
    assertEquals(44, pairs.size)
    val failures =
      pairs.mapNotNull { (glass, kind) ->
        val drawn = drinkElements(drawings, glass, kind, emptyList())
        val added = drawn.size - drawings.shape(glass).size
        val problem =
          when {
            kind == Ice.NONE && added != 0 -> "draws ice"
            kind != Ice.NONE && added <= 0 -> "draws none"
            !drawn.bounds().isWithin(top = 0f) -> "leaves the grid: ${drawn.bounds()}"
            else -> null
          }
        problem?.let { "${glass.wire} with ${kind.wire} $it" }
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  @Test
  fun `the flute has its three bubbles whatever the ice`() {
    assertEquals(3, ice(Glass.FLUTE, Ice.NONE).size)
    Ice.entries.forEach { kind ->
      val drawn = ice(Glass.FLUTE, kind).map { it.area().let { area -> RectF().also { area.computeBounds(it, true) } } }
      ice(Glass.FLUTE, Ice.NONE).forEach { bubble ->
        val box = RectF().also { bubble.area().computeBounds(it, true) }
        assertTrue("${kind.wire} has no bubble at $box", box in drawn)
      }
    }
  }

  @Test
  fun `a glass's own ice is what it drew before ice was a choice`() {
    fun own(glass: Glass) = ice(glass, glass.ownIce)
    val counts = mapOf(Glass.ROCKS to 2, Glass.HIGHBALL to 3, Glass.MUG to 2, Glass.JULEP to 1, Glass.FLUTE to 3)
    Glass.entries.forEach { glass -> assertEquals(glass.wire, counts[glass] ?: 0, own(glass).size) }
    // The julep cup's mound is behind the cup, and the cubes are on top of the drink.
    assertEquals(Paint.Ice, drinkElements(drawings, Glass.JULEP, Ice.CRUSHED, emptyList()).first().paint)
    assertEquals(Paint.Ice, drinkElements(drawings, Glass.ROCKS, Ice.CUBES, emptyList()).last().paint)
    val mound = own(Glass.JULEP).bounds()
    assertEquals(22f, mound.left, SLACK)
    assertEquals(98f, mound.right, SLACK)
    assertEquals(26f, mound.top, SLACK)
    assertEquals(44f, mound.bottom, SLACK)
  }

  @Test
  fun `each case of garnish-cases has its places, and its pieces drawn at them`() {
    val file = Json.parseToJsonElement(FixtureLoader.fixtures().read("garnish-cases.json")).jsonObject
    val cases = file.getValue("cases").jsonArray.map { it.jsonObject }
    assertEquals(59, cases.size)
    cases.forEach { case ->
      val wire = case.getValue("glass").jsonPrimitive.content
      val glass = Glass.entries.single { it.wire == wire }
      val list = case.getValue("garnish").jsonArray.map(::garnish)
      val expected =
        case.getValue("pieces").jsonArray.map { piece ->
          garnish(piece.jsonObject.getValue("garnish")) to piece.jsonObject.getValue("place").jsonPrimitive.content
        }
      val drawn = checkNotNull(drawings.glass(glass))
      val placed = places(list, drawn.rules)
      assertEquals(case.toString(), expected, placed.map { (garnish, place) -> garnish to place.wire })
      // Each piece is its shapes moved to the glass's point for its place, on its shape's side.
      val (behind, front) = placed.partition { (garnish, _) -> garnish.shape in drawn.behind }
      fun corners(pieces: List<Pair<Garnish, Place>>) = pieces.flatMap { (garnish, place) ->
        val at = drawn.point(garnish.shape, place)
        drawn.elements.getValue(garnish).map { it.path.getBounds().translate(at).topLeft }
      }
      val elements = drawn.placed(list)
      fun assertAt(pieces: List<Pair<Garnish, Place>>, got: List<DrawingElement>) {
        assertEquals(case.toString(), corners(pieces).size, got.size)
        corners(pieces).zip(got).forEach { (corner, element) ->
          assertEquals(case.toString(), corner.x, element.path.getBounds().left, SLACK)
          assertEquals(case.toString(), corner.y, element.path.getBounds().top, SLACK)
        }
      }
      assertAt(behind, elements.behind)
      assertAt(front, elements.front)
    }
  }

  @Test
  fun `every fruit of a shape goes where its lemon does, in colors of its own`() {
    Glass.entries.forEach { glass ->
      val drawn = checkNotNull(drawings.glass(glass))
      GarnishShape.entries.filter { it.takesFruit }.forEach { shape ->
        val all = Fruit.entries.map { drawn.placed(listOf(Garnish(shape, it))) }
        assertEquals(1, all.map { it.behind.size to it.front.size }.distinct().size)
        assertEquals(
          "${glass.wire} $shape",
          4,
          all.map { it.behind.map { e -> e.paint } + it.front.map { e -> e.paint } }.distinct().size,
        )
      }
    }
  }

  @Test
  fun `the glass is opaque - white in light, and in dark white at 46 percent over the header (021 O27)`() {
    assertEquals(0x757575, DrawingColors.darkGlass(0x000000))
    assertEquals(0x98877E, DrawingColors.darkGlass(0x402010))
    assertEquals(0xFFFFFF, DrawingColors.darkGlass(0xFFFFFF))
    val glass = DrawingColors.glass(0x402010)
    assertEquals(0xFFFFFF, glass.light)
    assertEquals(0x98877E, glass.dark)
  }
}
