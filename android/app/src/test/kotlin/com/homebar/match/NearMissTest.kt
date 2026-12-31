package com.homebar.match

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NearMissTest {
  private val names = mapOf("g" to "Gin", "v" to "Dry vermouth", "c" to "Campari", "b" to "Bourbon")

  private fun result(tier: MatchTier, vararg missing: String) =
    MatchResult("r", tier, missing.map { it.split("|") }, optionalMissing = emptyList(), unlockScore = 0)

  @Test fun `one missing ingredient is named`() =
    assertEquals(NearMiss.One(listOf("Gin")), result(MatchTier.MISSING_ONE, "g").nearMiss(names))

  @Test fun `two missing needs are named in engine order, with every choice`() = assertEquals(
    NearMiss.Two(listOf("Dry vermouth"), listOf("Gin", "Bourbon")),
    result(MatchTier.UNAVAILABLE, "v", "g|b").nearMiss(names),
  )

  @Test fun `a ready recipe names nothing`() = assertNull(result(MatchTier.READY).nearMiss(names))

  @Test fun `three missing ingredients name nothing`() =
    assertNull(result(MatchTier.UNAVAILABLE, "g", "v", "c").nearMiss(names))

  @Test
  fun `the near-miss text matches the shared cases (REC-019)`() {
    val moduleDir = File(System.getProperty("user.dir") ?: error("user.dir is unset"))
    val file = File(moduleDir, "../../specs/contracts/fixtures/units/choice-names.json").canonicalFile
    val cases = Json.parseToJsonElement(file.readText()).jsonObject.getValue("nearMisses").jsonArray
    val resources = ApplicationProvider.getApplicationContext<Context>().resources
    for (case in cases.map { it.jsonObject }) {
      val needs = case.getValue("missing").jsonArray.map { need -> need.jsonArray.map { it.jsonPrimitive.content } }
      // Each name is its own id here.
      val result = MatchResult("r", MatchTier.UNAVAILABLE, needs, emptyList(), unlockScore = 0)
      val nearMiss = requireNotNull(result.nearMiss(needs.flatten().associateWith { it }))
      val id = case.getValue("id").jsonPrimitive.content
      assertEquals(id, case.getValue("text").jsonPrimitive.content, nearMiss.text(resources))
    }
  }
}
