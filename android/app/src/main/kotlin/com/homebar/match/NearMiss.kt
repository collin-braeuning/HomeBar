package com.homebar.match

import android.content.res.Resources
import com.homebar.R

/**
 * What a near-miss row is missing, by display name (mirrors iOS's `NearMiss`). Only one or two
 * needs are ever named; every other row has none. A card names each by its first choice (REC-019).
 */
sealed interface NearMiss {
  data class One(val name: String) : NearMiss

  data class Two(val first: String, val second: String) : NearMiss
}

/** What this row is missing; `null` for every group but the two near-miss ones. */
fun MatchResult.nearMiss(names: Map<String, String>): NearMiss? {
  val first = missing.map { need -> checkNotNull(names[need.first()]) { "a missing ingredient has no name" } }
  return when (first.size) {
    1 -> NearMiss.One(first[0])
    2 -> NearMiss.Two(first[0], first[1])
    else -> null
  }
}

/** REC-019's words. */
fun NearMiss.text(resources: Resources): String = when (this) {
  is NearMiss.One -> resources.getString(R.string.match_needs_one, name)
  is NearMiss.Two -> resources.getString(R.string.match_needs_two, first, second)
}
