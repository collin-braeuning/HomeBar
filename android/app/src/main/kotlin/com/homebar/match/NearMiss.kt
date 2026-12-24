package com.homebar.match

/**
 * What a near-miss row is missing, by display name (mirrors iOS's `NearMiss`). Only one or two
 * missing ingredients are ever named; every other row has none. The UI turns it into words.
 */
sealed interface NearMiss {
  data class One(val name: String) : NearMiss

  data class Two(val first: String, val second: String) : NearMiss
}

/** What this row is missing; `null` for every group but the two near-miss ones. */
fun MatchResult.nearMiss(names: Map<String, String>): NearMiss? =
  when (missing.size) {
    1 -> NearMiss.One(names.getValue(missing[0]))
    2 -> NearMiss.Two(names.getValue(missing[0]), names.getValue(missing[1]))
    else -> null
  }
