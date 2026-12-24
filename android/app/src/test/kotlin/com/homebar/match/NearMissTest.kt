package com.homebar.match

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearMissTest {
  private val names = mapOf("g" to "Gin", "v" to "Dry vermouth", "c" to "Campari")

  private fun result(tier: MatchTier, vararg missing: String) =
    MatchResult("r", tier, missing.toList(), optionalMissing = emptyList(), unlockScore = 0)

  @Test fun `one missing ingredient is named`() =
    assertEquals(NearMiss.One("Gin"), result(MatchTier.MISSING_ONE, "g").nearMiss(names))

  @Test fun `two missing ingredients are named in engine order`() =
    assertEquals(
      NearMiss.Two("Dry vermouth", "Gin"),
      result(MatchTier.UNAVAILABLE, "v", "g").nearMiss(names),
    )

  @Test fun `a ready recipe names nothing`() =
    assertNull(result(MatchTier.READY).nearMiss(names))

  @Test fun `three missing ingredients name nothing`() =
    assertNull(result(MatchTier.UNAVAILABLE, "g", "v", "c").nearMiss(names))
}
