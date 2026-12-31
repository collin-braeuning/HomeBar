package com.homebar.drawing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidPath
import com.homebar.catalog.CatalogLoadResult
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

/** How many mask pixels there are to a grid unit. At fewer, thin slivers that show are rounded away. */
private const val MASK_SCALE = 4

/** Which pixels of the grid, with its room above and at the right, some elements cover. */
private class Mask(private val bits: LongArray) {
  fun copy() = Mask(bits.copyOf())

  fun remove(other: Mask) {
    for (i in bits.indices) bits[i] = bits[i] and other.bits[i].inv()
  }

  fun size() = bits.sumOf { it.countOneBits() }

  fun none(other: Mask) = bits.indices.all { bits[it] and other.bits[it] == 0L }
}

private fun mask(elements: List<DrawingElement>): Mask {
  val width = ((DRAWING_WIDTH + DRAWING_SIDE_ROOM) * MASK_SCALE).toInt()
  val height = ((DRAWING_HEIGHT + DRAWING_HEADROOM) * MASK_SCALE).toInt()
  val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)
  canvas.scale(MASK_SCALE.toFloat(), MASK_SCALE.toFloat())
  canvas.translate(0f, DRAWING_HEADROOM)
  val fill = AndroidPaint().apply { style = AndroidPaint.Style.FILL }
  elements.forEach { canvas.drawPath(it.area(), fill) }
  val pixels = IntArray(width * height)
  bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
  val bits = LongArray((pixels.size + 63) / 64)
  pixels.forEachIndexed { i, pixel -> if (pixel != 0) bits[i / 64] = bits[i / 64] or (1L shl (i % 64)) }
  return Mask(bits)
}

private fun DrawingElement.movedTo(at: Offset) =
  DrawingElement(androidx.compose.ui.graphics.Path().also { it.addPath(path, at) }, paint, strokeWidth, roundCaps)

/**
 * Every list a look can have, in every order, as shapes: a fruit moves nothing. A shape that takes a fruit
 * may come again with another one.
 */
private val lists: List<List<Garnish>> =
  run {
    val rims = setOf(GarnishShape.SALT_RIM, GarnishShape.SUGAR_RIM)
    fun longer(list: List<GarnishShape>) = GarnishShape.entries
      .filter { it.takesFruit || it !in list }
      .filterNot { it in rims && list.any(rims::contains) }
      .map { list + it }
    generateSequence(listOf(emptyList<GarnishShape>())) { all -> all.flatMap(::longer) }
      .drop(1)
      .take(3)
      .flatten()
      .map { shapes ->
        shapes.mapIndexed { index, shape -> Garnish(shape, if (shape.takesFruit) Fruit.entries[index] else null) }
      }
      .toList()
  }

/** Every garnish on every glass (FR-007), on the 120 by 150 grid. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class DrinkDrawingTest {

  private val drawings = Drawings.read(FixtureLoader.shipped())

  private fun RectF.isWithin(top: Float, right: Float = DRAWING_WIDTH) = left >= -SLACK &&
    this.top >= top - SLACK &&
    this.right <= right + SLACK &&
    bottom <= DRAWING_HEIGHT + SLACK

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
  fun `each case of garnish-cases has its places and sides, in drawing order`() {
    val file = Json.parseToJsonElement(FixtureLoader.fixtures().read("garnish-cases.json")).jsonObject
    val cases = file.getValue("cases").jsonArray.map { it.jsonObject }
    assertEquals(109, cases.size)
    cases.forEach { case ->
      val wire = case.getValue("glass").jsonPrimitive.content
      val glass = Glass.entries.single { it.wire == wire }
      val list = case.getValue("garnish").jsonArray.map(::garnish)
      val expected =
        case.getValue("pieces").jsonArray.map { element ->
          val piece = element.jsonObject
          fun text(key: String) = piece.getValue(key).jsonPrimitive.content
          Triple(garnish(piece.getValue("garnish")), text("place"), text("layer"))
        }
      val drawn = checkNotNull(drawings.glass(glass))
      val pieces = drawn.pieces(list)
      assertEquals(
        case.toString(),
        expected,
        pieces.map { Triple(it.garnish, it.place.wire, if (it.behind) "behind" else "front") },
      )
      // Each piece is its shapes moved to the glass's point for its place, on its side.
      val elements = drawn.placed(list)
      fun assertAt(side: List<Piece>, got: List<DrawingElement>) {
        val corners =
          side.flatMap { piece ->
            val at = drawn.point(piece.garnish.shape, piece.place)
            drawn.elements.getValue(piece.garnish).map { it.path.getBounds().translate(at).topLeft }
          }
        assertEquals(case.toString(), corners.size, got.size)
        corners.zip(got).forEach { (corner, element) ->
          assertEquals(case.toString(), corner.x, element.path.getBounds().left, SLACK)
          assertEquals(case.toString(), corner.y, element.path.getBounds().top, SLACK)
        }
      }
      assertAt(pieces.filter { it.behind }, elements.behind)
      assertAt(pieces.filterNot { it.behind }, elements.front)
    }
  }

  @Test
  fun `every garnish in every accepted list touches its glass, reaches the rim and stays by the grid`() {
    val failures = mutableSetOf<String>()
    Glass.entries.forEach { glass ->
      val drawn = checkNotNull(drawings.glass(glass))
      val body = mask(drawings.shape(glass))
      val checked = HashMap<Pair<Garnish, Place>, List<String>>()
      lists.forEach { list ->
        drawn.pieces(list).forEach { piece ->
          val problems =
            checked.getOrPut(piece.garnish to piece.place) {
              val at = drawn.point(piece.garnish.shape, piece.place)
              val elements = drawn.elements.getValue(piece.garnish).map { it.movedTo(at) }
              val bounds = elements.bounds()
              listOfNotNull(
                "doesn't touch the glass".takeIf { mask(elements).none(body) },
                "stops below the rim: $bounds".takeIf { bounds.top > drawn.rim.top + SLACK },
                "leaves the grid: $bounds".takeIf {
                  !bounds.isWithin(top = -DRAWING_HEADROOM, right = DRAWING_WIDTH + DRAWING_SIDE_ROOM)
                },
              )
            }
          problems.forEach { failures += "${glass.wire} with ${piece.garnish.shape.wire} at ${piece.place.wire} $it" }
        }
      }
    }
    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  /** FR-011: of what the glass leaves visible of a garnish, how much the other garnishes and the ice leave. */
  @Test
  fun `an eighth of every garnish shows in every accepted list, on every glass with every kind of ice`() {
    assertEquals(828, lists.size)
    val failures = Glass.entries.flatMap { glass -> hidden(glass, lists, Ice.entries, least = 0.125f) }
    assertTrue(failures.take(40).joinToString("\n"), failures.isEmpty())
  }

  @Test
  fun `two fifths of every garnish of every shipped drink shows`() {
    val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    val failures =
      shipped.recipes.flatMap { recipe ->
        val look = recipe.look
        hidden(look.glass, listOf(look.garnish), listOf(look.ice), least = 0.4f).map { "${recipe.name}: $it" }
      }
    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  @Test
  fun `celery stands on the bottom of the inside of every glass and reaches above its rim`() {
    Glass.entries.forEach { glass ->
      val drawn = checkNotNull(drawings.glass(glass))
      val celery = Garnish(GarnishShape.CELERY)
      val foot = drawn.point(GarnishShape.CELERY, Spot.MIDDLE)
      val stalk = drawn.elements.getValue(celery).first().movedTo(foot)
      assertTrue(glass.wire, listOf(stalk).bounds().top < drawn.rim.top)
      assertEquals(glass.wire, foot.y, listOf(stalk).bounds().bottom, SLACK)
      // The drink, or on a glass that can't be seen through the glass itself, goes on a little below the foot.
      val paint = if (drawn.seeThrough) Paint.Liquid else Paint.Glass
      val inside = drawn.shapes.filter { it.paint == paint }.bounds()
      assertTrue("${glass.wire}: foot ${foot.y}, inside $inside", inside.bottom - foot.y in 0f..12f)
    }
  }

  @Test
  fun `a cherry and mint in front of a see-through glass sit in its drink, where shipped drinks put them (DRW-011)`() {
    val cherry = Garnish(GarnishShape.CHERRY)
    val mint = Garnish(GarnishShape.MINT)
    val shipped = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    fun used(garnish: Garnish) = shipped.recipes.flatMap { recipe ->
      checkNotNull(drawings.glass(recipe.look.glass))
        .pieces(recipe.look.garnish)
        .filter { it.garnish == garnish && !it.behind }
        .map { it.place.wire }
    }.toSet()
    fun dry(garnish: Garnish): List<String> {
      val places = used(garnish)
      assertTrue("${garnish.shape.wire} $places", places.containsAll(listOf("right", "left")))
      return Glass.entries.flatMap { glass ->
        val drawn = checkNotNull(drawings.glass(glass))
        if (!drawn.seeThrough) return@flatMap emptyList()
        val drink = mask(drawn.shapes.filter { it.paint == Paint.Liquid })
        Spot.entries.filter { it.wire in places }.mapNotNull { spot ->
          val at = drawn.point(garnish.shape, spot)
          // The cherry's fruit without its stem, and all of the mint.
          val body = drawn.elements.getValue(garnish).filter { garnish == mint || it.strokeWidth == null }
          "${glass.wire} ${spot.wire}".takeIf { mask(body.map { it.movedTo(at) }).none(drink) }
        }
      }
    }
    // The flute is too narrow for its left place to reach the drink. No shipped drink puts a cherry there.
    assertEquals(listOf("flute left"), dry(cherry))
    assertEquals(listOf<String>(), dry(mint))
  }

  /** The garnishes of [lists] on [glass] with less than [least] of what the glass leaves of them showing. */
  private fun hidden(glass: Glass, lists: List<List<Garnish>>, kinds: List<Ice>, least: Float): List<String> {
    val drawn = checkNotNull(drawings.glass(glass))
    val body = mask(drawings.shape(glass))
    val pieceMasks = HashMap<Pair<Garnish, Place>, Mask>()
    fun maskOf(piece: Piece) = pieceMasks.getOrPut(piece.garnish to piece.place) {
      val at = drawn.point(piece.garnish.shape, piece.place)
      mask(drawn.elements.getValue(piece.garnish).map { it.movedTo(at) })
    }
    return kinds.flatMap { kind ->
      val above = mask(drawn.ice[kind]?.above.orEmpty())
      lists.flatMap { list ->
        val pieces = drawn.pieces(list)
        pieces.mapIndexedNotNull { index, piece ->
          val own = maskOf(piece).copy()
          if (piece.behind) own.remove(body)
          val total = own.size()
          pieces.drop(index + 1).forEach { own.remove(maskOf(it)) }
          if (piece.behind) own.remove(above)
          val share = own.size() / total.toFloat()
          "${glass.wire}, ${kind.wire} ice, ${list.map { it.shape.wire }}: ${piece.garnish.shape.wire} $share"
            .takeIf { total == 0 || share < least }
        }
      }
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
