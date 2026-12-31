package com.homebar.drawing

import androidx.compose.ui.geometry.Offset
import com.homebar.catalog.Garnish
import com.homebar.catalog.Glass

// Where the garnishes sit on each of the 11 glasses (CAT-062), on the 120 by 150 grid. The glasses'
// own shapes are in drawings.json (DRW-005).

/** Where each kind of garnish sits on one glass. */
internal data class GlassPlacement(
  /** The glass's top edge, which a salt or sugar rim covers. */
  val rimLeft: Float,
  val rimRight: Float,
  val rimTop: Float,
  /** The center of a lemon, lime or orange slice. */
  val slice: Offset,
  val sliceRadius: Float,
  val peel: Offset,
  val peelScale: Float,
  val cherry: Offset,
  val pineapple: Offset,
  val berry: Offset,
  val mint: Offset,
  val cherryBesideSlice: Offset,
  val celery: Offset,
  val celeryDegrees: Float,
  /**
   * Garnishes drawn before the glass, so their lower part is hidden. A peel or slice of either
   * other fruit follows its lemon.
   */
  val behindGlass: Set<Garnish>,
)

internal val Glass.placement: GlassPlacement
  get() = placements.getValue(this)

private val placements: Map<Glass, GlassPlacement> =
  mapOf(
    Glass.COCKTAIL to
      GlassPlacement(
        rimLeft = 8f,
        rimRight = 112f,
        rimTop = 22f,
        slice = Offset(94f, 23f),
        sliceRadius = 22f,
        peel = Offset(86f, 28f),
        peelScale = 1f,
        cherry = Offset(72.48f, 29f),
        pineapple = Offset(92f, 25f),
        berry = Offset(38.24f, 35f),
        mint = Offset(76.64f, 38f),
        cherryBesideSlice = Offset(36.08f, 28f),
        celery = Offset(51.68f, 56f),
        celeryDegrees = 36.9f,
        behindGlass = emptySet(),
      ),
    Glass.MARTINI to
      GlassPlacement(
        rimLeft = 4f,
        rimRight = 116f,
        rimTop = 16f,
        slice = Offset(98f, 21f),
        sliceRadius = 20f,
        peel = Offset(92f, 22f),
        peelScale = 1f,
        cherry = Offset(73.44f, 29f),
        pineapple = Offset(92f, 25f),
        berry = Offset(38.72f, 30f),
        mint = Offset(77.92f, 38f),
        cherryBesideSlice = Offset(34.24f, 28f),
        celery = Offset(51.04f, 50f),
        celeryDegrees = 41.4f,
        behindGlass = emptySet(),
      ),
    Glass.ROCKS to
      GlassPlacement(
        rimLeft = 10f,
        rimRight = 110f,
        rimTop = 34f,
        slice = Offset(92f, 34f),
        sliceRadius = 26f,
        peel = Offset(84f, 28f),
        peelScale = 1f,
        cherry = Offset(72f, 34f),
        pineapple = Offset(90f, 28f),
        berry = Offset(38f, 47f),
        mint = Offset(76f, 38f),
        cherryBesideSlice = Offset(37f, 34f),
        celery = Offset(52f, 90f),
        celeryDegrees = 22.1f,
        behindGlass =
        setOf(Garnish.LEMON, Garnish.LEMON_PEEL, Garnish.CHERRY, Garnish.MINT, Garnish.ORANGE_CHERRY),
      ),
    Glass.HIGHBALL to
      GlassPlacement(
        rimLeft = 26f,
        rimRight = 94f,
        rimTop = 28f,
        slice = Offset(88f, 28f),
        sliceRadius = 20f,
        peel = Offset(86f, 34f),
        peelScale = 0.82f,
        cherry = Offset(68.16f, 29f),
        pineapple = Offset(84f, 25f),
        berry = Offset(36.08f, 41f),
        mint = Offset(70.88f, 38f),
        cherryBesideSlice = Offset(44.36f, 28f),
        celery = Offset(54.56f, 84f),
        celeryDegrees = 23.8f,
        behindGlass = setOf(Garnish.LEMON, Garnish.ORANGE_CHERRY),
      ),
    Glass.FLUTE to
      GlassPlacement(
        rimLeft = 42f,
        rimRight = 78f,
        rimTop = 12f,
        slice = Offset(84f, 20f),
        sliceRadius = 15f,
        peel = Offset(70f, 20.4f),
        peelScale = 0.82f,
        cherry = Offset(60f, 29f),
        pineapple = Offset(68f, 25f),
        berry = Offset(34.16f, 30f),
        mint = Offset(65.76f, 38f),
        cherryBesideSlice = Offset(51.72f, 28f),
        celery = Offset(57.12f, 68f),
        celeryDegrees = 30f,
        behindGlass = emptySet(),
      ),
    Glass.WINE to
      GlassPlacement(
        rimLeft = 26f,
        rimRight = 94f,
        rimTop = 20f,
        slice = Offset(88f, 20f),
        sliceRadius = 18f,
        peel = Offset(86f, 26f),
        peelScale = 0.82f,
        cherry = Offset(68.16f, 29f),
        pineapple = Offset(84f, 25f),
        berry = Offset(36.08f, 33f),
        mint = Offset(70.88f, 38f),
        cherryBesideSlice = Offset(44.36f, 28f),
        celery = Offset(54.56f, 76f),
        celeryDegrees = 26.6f,
        behindGlass = emptySet(),
      ),
    Glass.GOBLET to
      GlassPlacement(
        rimLeft = 12f,
        rimRight = 108f,
        rimTop = 24f,
        slice = Offset(90f, 24f),
        sliceRadius = 22f,
        peel = Offset(82f, 30f),
        peelScale = 1f,
        cherry = Offset(71.52f, 29f),
        pineapple = Offset(88f, 25f),
        berry = Offset(37.76f, 37f),
        mint = Offset(75.36f, 38f),
        cherryBesideSlice = Offset(37.92f, 28f),
        celery = Offset(52.32f, 80f),
        celeryDegrees = 25.1f,
        behindGlass = emptySet(),
      ),
    Glass.MUG to
      GlassPlacement(
        rimLeft = 16f,
        rimRight = 92f,
        rimTop = 40f,
        slice = Offset(86f, 40f),
        sliceRadius = 22f,
        peel = Offset(84f, 34f),
        peelScale = 0.82f,
        cherry = Offset(63.12f, 40f),
        pineapple = Offset(82f, 34f),
        berry = Offset(30.56f, 53f),
        mint = Offset(66.16f, 44f),
        cherryBesideSlice = Offset(36.52f, 40f),
        celery = Offset(47.92f, 96f),
        celeryDegrees = 22.1f,
        behindGlass =
        setOf(Garnish.LEMON, Garnish.LEMON_PEEL, Garnish.CHERRY, Garnish.MINT, Garnish.ORANGE_CHERRY),
      ),
    Glass.JULEP to
      GlassPlacement(
        rimLeft = 20f,
        rimRight = 100f,
        rimTop = 42f,
        slice = Offset(94f, 42f),
        sliceRadius = 22f,
        peel = Offset(92f, 36f),
        peelScale = 0.82f,
        cherry = Offset(69.6f, 27f),
        pineapple = Offset(90f, 36f),
        berry = Offset(36.8f, 55f),
        mint = Offset(72.8f, 34f),
        cherryBesideSlice = Offset(41.6f, 27f),
        celery = Offset(53.6f, 98f),
        celeryDegrees = 22.1f,
        behindGlass = setOf(Garnish.LEMON, Garnish.LEMON_PEEL, Garnish.ORANGE_CHERRY, Garnish.CELERY),
      ),
    Glass.HURRICANE to
      GlassPlacement(
        rimLeft = 28f,
        rimRight = 92f,
        rimTop = 28f,
        slice = Offset(86f, 28f),
        sliceRadius = 20f,
        peel = Offset(84f, 34f),
        peelScale = 0.82f,
        cherry = Offset(67.68f, 29f),
        pineapple = Offset(82f, 25f),
        berry = Offset(35.84f, 41f),
        mint = Offset(70.24f, 38f),
        cherryBesideSlice = Offset(45.28f, 28f),
        celery = Offset(54.88f, 84f),
        celeryDegrees = 23.8f,
        behindGlass = setOf(Garnish.LEMON, Garnish.ORANGE_CHERRY),
      ),
    Glass.TIKI to
      GlassPlacement(
        rimLeft = 24f,
        rimRight = 96f,
        rimTop = 36f,
        slice = Offset(90f, 36f),
        sliceRadius = 22f,
        peel = Offset(88f, 30f),
        peelScale = 0.82f,
        cherry = Offset(68.64f, 36f),
        pineapple = Offset(86f, 30f),
        berry = Offset(36.32f, 49f),
        mint = Offset(71.52f, 40f),
        cherryBesideSlice = Offset(43.44f, 36f),
        celery = Offset(54.24f, 92f),
        celeryDegrees = 22.1f,
        behindGlass =
        setOf(
          Garnish.LEMON,
          Garnish.LEMON_PEEL,
          Garnish.CHERRY,
          Garnish.MINT,
          Garnish.ORANGE_CHERRY,
          Garnish.CELERY,
        ),
      ),
  )
