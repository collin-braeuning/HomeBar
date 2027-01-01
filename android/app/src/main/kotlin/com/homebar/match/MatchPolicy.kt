package com.homebar.match

import com.homebar.catalog.RecipeIngredientLine

/**
 * Which recipe lines can be left out (MAT-007, MAT-008), and which are settled (MAT-005).
 *
 * The catalog's `optional` field is the only thing that makes a line optional: a line without it
 * is required, whatever its ingredient's category, amount or unit. The engine and the recipe
 * detail both ask here, so a label cannot disagree with a match.
 */
object MatchPolicy {
  fun isOptional(line: RecipeIngredientLine): Boolean = line.optional

  /**
   * Whether any of the line's choices is owned or always owned (MAT-032). The engine and the recipe
   * detail's owned mark both ask here. [owned] holds ids in their canonical lower case (MAT-002);
   * [alwaysOwned] is the catalog's, and is never added to it.
   */
  fun isSettled(line: RecipeIngredientLine, owned: Set<String>, alwaysOwned: Set<String>): Boolean =
    line.choices.any { it.ingredientId in owned || it.ingredientId in alwaysOwned }
}
