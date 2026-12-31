package com.homebar.match

import android.content.res.Resources
import com.homebar.R
import com.homebar.units.MeasureFormatter

/**
 * What a near-miss row is missing, by display name (mirrors iOS's `NearMiss`). Only one or two
 * needs are ever named; every other row has none. Each is the names that would settle it.
 */
sealed interface NearMiss {
  data class One(val names: List<String>) : NearMiss

  data class Two(val first: List<String>, val second: List<String>) : NearMiss
}

/** What this row is missing; `null` for every group but the two near-miss ones. */
fun MatchResult.nearMiss(names: Map<String, String>): NearMiss? {
  val needs = missing.map { need -> need.map(names::getValue) }
  return when (needs.size) {
    1 -> NearMiss.One(needs[0])
    2 -> NearMiss.Two(needs[0], needs[1])
    else -> null
  }
}

/** REC-019's words. With a choice in either of two needs, a comma keeps the "or" clear. */
fun NearMiss.text(resources: Resources): String = when (this) {
  is NearMiss.One -> resources.getString(R.string.match_needs_one, MeasureFormatter.choiceText(names))

  is NearMiss.Two -> resources.getString(
    if (first.size > 1 || second.size > 1) R.string.match_needs_two_with_choice else R.string.match_needs_two,
    MeasureFormatter.choiceText(first),
    MeasureFormatter.choiceText(second),
  )
}
