package com.homebar.theme

/** The colors of the drawings above the messages, as design/states/ in feature 021 draws them. */
internal object MessageDrawingColors {
  val emptyRecipes = DrawingColor(0xDCEB9E, 0x3F4A12)
  val emptyRecipesGlass = DrawingColor(0xFFFFFF, 0x979D7F)
  val emptyRecipesStem = DrawingColor(0x93AC45)

  val error = DrawingColor(0xFFD0C0, 0x6A2614)
  val errorGlass = DrawingColor(0xFFFFFF, 0xAF8A80)
  val crack = DrawingColor(0xE8412C)

  val bottleShape = DrawingColor(0xFBE48F, 0x5A4A08)
  val bottleCap = DrawingColor(0xD69A1E)
  val bottle = DrawingColor(0xFFFFFF, 0xA69D7A)
  val bottleLabel = DrawingColor(0xF2CC72)

  val search = DrawingColor(0xDFD0DE, 0x47334A)
  val lens = DrawingColor(0xFFFFFF, 0x9C919D)
  val lensRim = DrawingColor(0x5B3F58, 0xDDB0E2)

  val emptyBar = DrawingColor(0xFFE0A0, 0x614208)
  val emptyBarGlass = DrawingColor(0xFFFFFF, 0xAA997A)
  val lastDrop = DrawingColor(0xF3B466)

  val favorites = DrawingColor(0xFFD3DC, 0x5E1B31)
  val heart = DrawingColor(0xA32A50, 0xFF8FAB)

  /** The liquids of the three drinks beside the list. Their other shades follow from them. */
  const val PINK_DRINK = 0xD2304A
  const val PALE_DRINK = 0xEEF3C4
  const val AMBER_DRINK = 0xD9780F
}
