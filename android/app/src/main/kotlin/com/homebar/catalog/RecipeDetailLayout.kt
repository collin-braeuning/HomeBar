package com.homebar.catalog

import androidx.window.core.layout.WindowSizeClass

/** Whether recipe detail is one column or two, and where the two end (REC-051 to REC-055). */
internal sealed interface RecipeDetailLayout {
  data object Single : RecipeDetailLayout

  /**
   * Widths in dp, adding up to the content width exactly. [atHinge] is true when the fold, not the
   * width, made the split: then nothing outside the columns may be wider than [leading].
   */
  data class Split(val leading: Float, val gutter: Float, val trailing: Float, val atHinge: Boolean) :
    RecipeDetailLayout
}

/** Between the columns when no hinge separates them. */
private const val GAP_DP = 24f

/** The narrowest column a hinge may leave: the shared minimum width (SHL-027, REC-054). */
private const val MIN_SIDE_DP = 280f

/**
 * The decision, from reported geometry only. [areaWidthDp] is the width the detail is given,
 * including the padding on each side. The fold is in content space, where 0 is the leading edge
 * after padding; both edges are `null` when there is no fold that splits columns. Shared cases:
 * `specs/contracts/fixtures/detail-layout-cases.json`.
 */
internal fun recipeDetailLayout(
  areaWidthDp: Float,
  foldMinXDp: Float?,
  foldMaxXDp: Float?,
  // Never changes the widths: a recipe with no steps keeps the leading column (REC-053). Taken
  // so both platforms decide from the same inputs; the view leaves the trailing column empty.
  @Suppress("UNUSED_PARAMETER") hasSteps: Boolean,
  paddingDp: Float = 16f,
): RecipeDetailLayout {
  val content = areaWidthDp - 2 * paddingDp
  if (foldMinXDp != null && foldMaxXDp != null) {
    val crosses = foldMaxXDp > 0 && foldMinXDp < content
    val trailing = content - foldMaxXDp
    if (crosses && foldMinXDp >= MIN_SIDE_DP && trailing >= MIN_SIDE_DP) {
      return RecipeDetailLayout.Split(foldMinXDp, foldMaxXDp - foldMinXDp, trailing, atHinge = true)
    }
  }
  if (areaWidthDp < WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) return RecipeDetailLayout.Single
  val side = (content - GAP_DP) / 2
  return RecipeDetailLayout.Split(side, GAP_DP, side, atHinge = false)
}
