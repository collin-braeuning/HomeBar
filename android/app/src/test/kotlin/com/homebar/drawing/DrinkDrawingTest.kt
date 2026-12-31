package com.homebar.drawing

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.graphics.asAndroidPath
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.Garnish
import com.homebar.catalog.Glass
import com.homebar.theme.DrawingColors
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

/** Every garnish on every glass (FR-006), on the 120 by 150 grid. */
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
    assertEquals(143, pairs.size)
    val failures =
      pairs.flatMap { (glass, garnish) ->
        val drawn = checkNotNull(drawings.glass(glass))
        val placed = drawn.placed(garnish)
        val elements = placed.behind + placed.front
        val shape = drawn.shapes.map { it.area() }
        val bounds = elements.bounds()
        listOfNotNull(
          "has no garnish".takeIf { elements.isEmpty() },
          "doesn't touch the glass".takeIf {
            elements.none { element -> shape.any { overlap(element.area(), it) } }
          },
          "stops below the rim: $bounds".takeIf { bounds.top > drawn.rim.top + SLACK },
          // Only the top gives way, by the headroom the drawing keeps for a leaf tip.
          "leaves the grid: $bounds".takeIf { !bounds.isWithin(top = -DRAWING_HEADROOM) },
        ).map { "${glass.wire} with ${garnish.wire} $it" }
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  @Test
  fun `a glass alone is its own shape inside the grid, and a pair adds the garnish to it`() {
    Glass.entries.forEach { glass ->
      val shape = drawings.shape(glass)
      assertEquals(shape.size, drinkElements(drawings, glass, null).size)
      val cherry = checkNotNull(drawings.glass(glass)).placed(Garnish.CHERRY)
      assertEquals(
        shape.size + cherry.behind.size + cherry.front.size,
        drinkElements(drawings, glass, Garnish.CHERRY).size,
      )
      assertTrue("${glass.wire}: ${shape.bounds()}", shape.bounds().isWithin(top = 0f))
    }
  }

  @Test
  fun `a lime, an orange and an orange peel go where their lemon goes`() {
    Glass.entries.forEach { glass ->
      val drawn = checkNotNull(drawings.glass(glass))
      fun behind(garnish: Garnish) = drawn.placed(garnish).behind.isNotEmpty()
      val behindGlass = drawn.behind
      assertEquals(Garnish.LEMON in behindGlass, behind(Garnish.LIME))
      assertEquals(Garnish.LEMON in behindGlass, behind(Garnish.ORANGE))
      assertEquals(Garnish.LEMON_PEEL in behindGlass, behind(Garnish.ORANGE_PEEL))
      // Both parts of `orange-cherry` follow its own entry.
      assertEquals(Garnish.ORANGE_CHERRY in behindGlass, behind(Garnish.ORANGE_CHERRY))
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
