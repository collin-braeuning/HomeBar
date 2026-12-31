package com.homebar.catalog

/**
 * What a recipe says about how its drink is drawn (CAT-061).
 *
 * [color] is the drink's color as `0xRRGGBB`; each app works the shades out from it.
 */
data class Look(val glass: Glass, val garnish: Garnish?, val color: Int, val ice: Ice = glass.ownIce) {
  companion object {
    /** What a recipe with no `look` shows (CAT-064). */
    val DEFAULT = Look(Glass.COCKTAIL, garnish = null, color = 0xABABB0)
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

/** The garnishes that show from the side of a glass (CAT-062). */
enum class Garnish(val wire: String) {
  LEMON_PEEL("lemon-peel"),
  ORANGE_PEEL("orange-peel"),
  LEMON("lemon"),
  LIME("lime"),
  ORANGE("orange"),
  CHERRY("cherry"),
  ORANGE_CHERRY("orange-cherry"),
  PINEAPPLE("pineapple"),
  BERRY("berry"),
  MINT("mint"),
  CELERY("celery"),
  SALT_RIM("salt-rim"),
  SUGAR_RIM("sugar-rim"),
}
