package com.homebar.catalog

import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.Liquor

/** The open filter sheet's own values, which the list doesn't see until "Show" (REC-092). */
internal data class SheetChoices(val choices: RecipeFilter, val query: String = "")

/** The open filter sheet as it is shown (REC-090 to REC-092). */
data class FilterSheet(
  val choices: RecipeFilter,
  /** The sheet's search of the ingredients, apart from the list's (REC-091). */
  val query: String,
  val liquors: List<Liquor>,
  /** The ingredients offered that the search leaves. */
  val ingredients: List<Ingredient>,
  /** How many drinks the list will hold with [choices]. */
  val shownCount: Int,
)
