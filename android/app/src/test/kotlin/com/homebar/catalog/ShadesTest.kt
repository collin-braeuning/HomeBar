package com.homebar.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/** `shade-cases.json`: the shades both apps work out from a color (CAT-066 to CAT-068). */
object ShadeFixture {
  private val file =
    Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "shade-cases.json").readText()).jsonObject

  val cases: List<JsonObject> = file.getValue("cases").jsonArray.map { it.jsonObject }

  val defaultColor: Int = rgb(file.string("defaultColor"))

  fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content

  fun rgb(hex: String): Int = hex.removePrefix("#").toInt(16)
}

class ShadesTest {

  @Test
  fun `every fixture color gives its shades, each channel to within 1`() {
    assertTrue(ShadeFixture.cases.isNotEmpty())
    val failures =
      with(ShadeFixture) {
        cases.flatMap { expected ->
          val made = Shades.of(rgb(expected.string("color")))
          val checked =
            mutableListOf(
              Triple("ice", made.ice, expected.string("ice")),
              Triple("stem", made.stem, expected.string("stem")),
            )
          for ((mode, shades) in listOf("light" to made.light, "dark" to made.dark)) {
            val wanted = expected.getValue(mode).jsonObject
            mapOf(
              "card" to shades.card,
              "header" to shades.header,
              "text" to shades.text,
              "quietText" to shades.quietText,
              "strong" to shades.strong,
              "ownedRow" to shades.ownedRow,
            ).forEach { (shade, got) -> checked += Triple("$mode $shade", got, wanted.string(shade)) }
          }
          checked.mapNotNull { (shade, got, hex) ->
            val want = rgb(hex)
            val apart = listOf(16, 8, 0).maxOf { abs(((got shr it) and 0xFF) - ((want shr it) and 0xFF)) }
            "${expected.string("name")} $shade: ${"#%06X".format(got)} for $hex".takeIf { apart > 1 }
          }
        }
      }

    assertTrue(failures.joinToString("\n"), failures.isEmpty())
  }

  @Test
  fun `the fixture's default color is the default look's (CAT-064)`() {
    assertEquals(ShadeFixture.defaultColor, Look.DEFAULT.color)
  }

  @Test
  fun `a look's shades are its color's`() {
    assertEquals(Shades.of(Look.DEFAULT.color), Look.DEFAULT.shades)
  }
}
