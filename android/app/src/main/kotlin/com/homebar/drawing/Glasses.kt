package com.homebar.drawing

import androidx.compose.ui.geometry.Offset
import com.homebar.catalog.Garnish
import com.homebar.catalog.Glass

// The 11 glasses (CAT-062): each one's shape, from design/sheets/garnishes.html, and where the
// garnishes sit on it, from design/starting-values/drawings.json, both in feature 021. All on a 120
// by 150 grid.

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

internal fun Glass.shape(): List<DrawingElement> = when (this) {
  Glass.COCKTAIL ->
    listOf(
      fill("M8 22h104c0 34-22 52-52 52S8 56 8 22z", Paint.Glass),
      fill("M13 36h94c-4 23-22 34-47 34S17 59 13 36z", Paint.Liquid),
      rect(56f, 74f, 8f, 60f, Paint.Stem),
      rect(28f, 132f, 64f, 8f, Paint.Stem, corner = 4f),
    )

  Glass.MARTINI ->
    listOf(
      fill("M4 16h112L64 76h-8z", Paint.Glass),
      fill("M18 30h84L62.5 74h-5z", Paint.Liquid),
      rect(56f, 74f, 8f, 60f, Paint.Stem),
      rect(28f, 132f, 64f, 8f, Paint.Stem, corner = 4f),
    )

  Glass.ROCKS ->
    listOf(
      fill("M10 34h100l-7 100a7 7 0 0 1-7 6H24a7 7 0 0 1-7-6z", Paint.Glass),
      fill("M14 58h92l-5 70H19z", Paint.Liquid),
      rect(30f, 50f, 34f, 34f, Paint.Ice, corner = 5f, turn = -12f, about = Offset(47f, 67f)),
      rect(60f, 76f, 30f, 30f, Paint.Ice, corner = 5f, turn = 14f, about = Offset(75f, 91f)),
    )

  Glass.HIGHBALL ->
    listOf(
      fill("M26 28h68l-5 106a7 7 0 0 1-7 6H38a7 7 0 0 1-7-6z", Paint.Glass),
      fill("M29.5 48h61l-4 82H33.500z", Paint.Liquid),
      rect(38f, 43f, 26f, 26f, Paint.Ice, corner = 5f, turn = -10f, about = Offset(51f, 56f)),
      rect(56f, 73f, 24f, 24f, Paint.Ice, corner = 5f, turn = 12f, about = Offset(68f, 85f)),
      rect(40f, 99f, 22f, 22f, Paint.Ice, corner = 5f, turn = -8f, about = Offset(51f, 110f)),
    )

  Glass.FLUTE ->
    listOf(
      fill("M42 12h36c4 44-2 78-18 82-16-4-22-38-18-82z", Paint.Glass),
      fill("M43 32h34c2 33-4 55-17 58-13-3-19-25-17-58z", Paint.Liquid),
      circle(56f, 46f, 2.6f, Paint.Ice),
      circle(64f, 56f, 2.6f, Paint.Ice),
      circle(57f, 68f, 2.6f, Paint.Ice),
      rect(56f, 93f, 8f, 41f, Paint.Stem),
      rect(28f, 132f, 64f, 8f, Paint.Stem, corner = 4f),
    )

  Glass.WINE ->
    listOf(
      fill("M26 20h68c7 38-6 64-34 64S19 58 26 20z", Paint.Glass),
      fill("M23.800 44h72.400c0 23-13 36-36.200 36S23.800 67 23.800 44z", Paint.Liquid),
      rect(56f, 83f, 8f, 51f, Paint.Stem),
      rect(28f, 132f, 64f, 8f, Paint.Stem, corner = 4f),
    )

  Glass.GOBLET ->
    listOf(
      fill("M12 24h96c8 50-12 84-48 84S4 74 12 24z", Paint.Glass),
      fill("M12 48h96c1 34-16 54-48 54S11 82 12 48z", Paint.Liquid),
      fill("M52 107h16l3 27H49z", Paint.Stem),
      rect(24f, 131f, 72f, 9f, Paint.Stem, corner = 4.5f),
    )

  Glass.MUG ->
    listOf(
      stroke("M90 58c30-6 32 52-6 52", Paint.Stem, width = 9f),
      fill("M16 40h76v92a8 8 0 0 1-8 8H24a8 8 0 0 1-8-8z", Paint.Glass),
      fill("M21 58h66v72a5 5 0 0 1-5 5H26a5 5 0 0 1-5-5z", Paint.Liquid),
      rect(30f, 52f, 24f, 24f, Paint.Ice, corner = 5f, turn = -10f, about = Offset(42f, 64f)),
      rect(54f, 56f, 22f, 22f, Paint.Ice, corner = 5f, turn = 10f, about = Offset(65f, 67f)),
    )

  Glass.JULEP ->
    listOf(
      fill("M22 44c0-12 16-18 38-18s38 6 38 18z", Paint.Ice),
      fill("M20 42h80l-12 90a9 9 0 0 1-9 8H41a9 9 0 0 1-9-8z", Paint.Glass),
      fill("M20 42h80l-1.6 12H21.6z", Paint.Stem),
      fill("M29.7 114h60.600l-1.500 11H31.200z", Paint.Liquid),
    )

  Glass.HURRICANE ->
    listOf(
      fill(
        "M28 28h64c2 24-10 31-10 45s8 20 2 37c-3 10-10 14-24 14s-21-4-24-14c-6-17 2-23 2-37S26 52 28 28z",
        Paint.Glass,
      ),
      fill(
        "M31 46h58c-3 12-11 17-11 27s7 20 2 35c-2 8-8 11-20 11s-18-3-20-11c-5-15 2-25 2-35S34 58 31 46z",
        Paint.Liquid,
      ),
      rect(54f, 122f, 12f, 12f, Paint.Stem),
      rect(34f, 132f, 52f, 8f, Paint.Stem, corner = 4f),
    )

  Glass.TIKI ->
    listOf(
      fill("M24 36h72l-4 97a7 7 0 0 1-7 7H35a7 7 0 0 1-7-7z", Paint.Glass),
      fill("M24 36h72l-.500 12H24.500z", Paint.Liquid),
      fill("M32 58h20l6 8-26 2zM88 58H68l-6 8 26 2z", Paint.Stem),
      fill("M36 72h17v7a8.500 8.500 0 0 1-17 0zM84 72H67v7a8.500 8.500 0 0 0 17 0z", Paint.Liquid),
      fill("M57 70h6l6 24H51z", Paint.Stem),
      rect(35f, 101f, 50f, 20f, Paint.Stem, corner = 6f),
      fill("M40 101h8v8h-8zM56 101h8v8h-8zM72 101h8v8h-8zM48 113h8v8h-8zM64 113h8v8h-8z", Paint.Glass),
      fill("M29 128h62l-.300 6H29.300z", Paint.Liquid),
    )
}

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
