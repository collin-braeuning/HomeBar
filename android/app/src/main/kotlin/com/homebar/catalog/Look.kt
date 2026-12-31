package com.homebar.catalog

/**
 * What a recipe says about how its drink is drawn (CAT-061).
 *
 * [color] is the drink's color as `0xRRGGBB`; each app works the shades out from it.
 */
data class Look(val glass: Glass, val garnish: List<Garnish>, val color: Int, val ice: Ice = glass.ownIce) {
  companion object {
    /** What a recipe with no `look` shows (CAT-064). */
    val DEFAULT = Look(Glass.COCKTAIL, garnish = emptyList(), color = 0xABABB0)
  }
}

/** The glasses a drink can be drawn in (CAT-062). */
enum class Glass(val wire: String) {
  COCKTAIL("cocktail"),
  MARTINI("martini"),
  ROCKS("rocks"),
  HIGHBALL("highball"),
  FLUTE("flute"),
  WINE("wine"),
  GOBLET("goblet"),
  MUG("mug"),
  JULEP("julep"),
  HURRICANE("hurricane"),
  TIKI("tiki"),
}

/** The ice a drink is drawn with (CAT-069). */
enum class Ice(val wire: String) {
  NONE("none"),
  CUBES("cubes"),
  LARGE("large"),
  CRUSHED("crushed"),
}

/** What a look that doesn't say its ice shows (CAT-069). */
val Glass.ownIce: Ice
  get() =
    when (this) {
      Glass.ROCKS, Glass.HIGHBALL, Glass.MUG -> Ice.CUBES
      Glass.JULEP -> Ice.CRUSHED
      Glass.COCKTAIL, Glass.MARTINI, Glass.FLUTE, Glass.WINE, Glass.GOBLET, Glass.HURRICANE, Glass.TIKI -> Ice.NONE
    }

/** The shapes a garnish can have: the ones that show from the side of a glass (CAT-062). */
enum class GarnishShape(val wire: String, val takesFruit: Boolean = false) {
  PEEL("peel", takesFruit = true),
  SLICE("slice", takesFruit = true),
  CHERRY("cherry"),
  PINEAPPLE("pineapple"),
  BERRY("berry"),
  MINT("mint"),
  CELERY("celery"),
  SALT_RIM("salt-rim"),
  SUGAR_RIM("sugar-rim"),
  PASSION_FRUIT("passion-fruit"),
}

/** The fruits a peel or a slice can be of (CAT-062). The drawings file has each one's colors. */
enum class Fruit(val wire: String) {
  LEMON("lemon"),
  LIME("lime"),
  ORANGE("orange"),
  GRAPEFRUIT("grapefruit"),
}

/** One garnish of a look: a [shape], with a [fruit] where the shape takes one and none where it doesn't. */
data class Garnish(val shape: GarnishShape, val fruit: Fruit? = null) {
  companion object {
    /** Every garnish a look can name: each shape, once for each fruit where it takes one. */
    val entries: List<Garnish> =
      GarnishShape.entries.flatMap { shape ->
        if (shape.takesFruit) Fruit.entries.map { Garnish(shape, it) } else listOf(Garnish(shape))
      }
  }
}
