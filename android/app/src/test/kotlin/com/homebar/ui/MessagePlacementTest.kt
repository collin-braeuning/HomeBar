package com.homebar.ui

import com.homebar.catalog.FixtureLoader
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** REC-067: every shared case, which iOS asserts too. */
class MessagePlacementTest {

  private val cases =
    Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "fold-cases.json").readText())
      .jsonObject.getValue("cases").jsonArray

  private fun JsonObject.number(key: String) = getValue(key).jsonPrimitive.float

  @Test
  fun `every shared case takes the wider side, the leading one when equal, or the full width`() {
    assertEquals(12, cases.size)
    for (case in cases) {
      val o = case.jsonObject
      val name = o.getValue("name").jsonPrimitive.content
      val width = o.number("contentWidth")
      val fold = o.getValue("fold").jsonObject
      val expected = o.getValue("expected")
      val wanted =
        if (expected == JsonNull) {
          MessagePlacement(0f, width)
        } else {
          val left = expected.jsonObject.number("leftWidth")
          val right = expected.jsonObject.number("rightWidth")
          if (right > left) MessagePlacement(fold.number("maxX"), right) else MessagePlacement(0f, left)
        }
      assertEquals(name, wanted, messagePlacement(width, fold.number("minX"), fold.number("maxX")))
    }
  }

  @Test
  fun `with no fold it has the full width`() {
    assertEquals(MessagePlacement(0f, 411f), messagePlacement(411f, null, null))
  }

  @Test
  fun `a fold covering the whole content never gives a negative width`() {
    val none = MessagePlacement(0f, 0f)
    assertEquals(none, messagePlacement(800f, -10f, 850f))
    assertEquals(none, messagePlacement(800f, -50f, 810f))
    assertEquals(none, messagePlacement(800f, 0f, 800f))
  }

  @Test
  fun `a fold before the content splits nothing`() {
    assertEquals(MessagePlacement(0f, 400f), messagePlacement(400f, -20f, 0f))
  }
}
