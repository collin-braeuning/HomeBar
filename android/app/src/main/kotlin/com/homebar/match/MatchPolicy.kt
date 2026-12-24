package com.homebar.match

import com.homebar.catalog.RecipeIngredientLine

/**
 * Which recipe lines can be left out (`contracts/match-engine.md`, `optional(line)`).
 *
 * The catalog's `optional` field is the only thing that makes a line optional: a line without it
 * is required, whatever its ingredient's category, amount or unit. The engine and the recipe
 * detail both ask here, so a label cannot disagree with a match.
 */
object MatchPolicy {
  fun isOptional(line: RecipeIngredientLine): Boolean = line.optional
}
