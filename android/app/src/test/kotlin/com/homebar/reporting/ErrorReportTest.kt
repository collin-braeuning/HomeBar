package com.homebar.reporting

import android.util.Log
import com.homebar.catalog.CatalogRepository
import com.homebar.catalog.CatalogSource
import com.homebar.catalog.DroppedAlternativesRecord
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.LogDiagnostics
import com.homebar.catalog.SharedCatalog
import com.homebar.catalog.SkipRecord
import com.homebar.catalog.StoreOperation
import com.homebar.drawing.DrawingsFailure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import java.io.File
import java.io.IOException

/** What each diagnostics channel reports (specs/contracts/fixtures/reports/error-report-cases.json). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ErrorReportTest {

  private class RecordingErrorReporter : ErrorReporter {
    val reports = mutableListOf<ErrorReport>()

    override fun send(report: ErrorReport) {
      reports += report
    }
  }

  @Before
  fun clearLog() = ShadowLog.clear()

  @Test
  fun `every shared case makes exactly its report`() {
    val cases = cases()
    assertEquals(25, cases.size)
    assertEquals(25, cases.map { it.text("id") }.toSet().size)

    cases.forEach { case ->
      val id = case.text("id")
      val reporter = RecordingErrorReporter()
      run(case, ReportingDiagnostics(LogDiagnostics(), reporter))

      val expected = case.getValue("report")
      if (expected == JsonNull) {
        assertEquals(id, emptyList<ErrorReport>(), reporter.reports)
      } else {
        assertEquals(id, 1, reporter.reports.size)
        assertEquals(id, expected, reporter.reports.single().asJson())
      }
    }
  }

  @Test
  fun `a report holds neither the entry's id nor the reason`() {
    val reporter = RecordingErrorReporter()
    val diagnostics = ReportingDiagnostics(LogDiagnostics(), reporter)

    diagnostics.recipeSkipped(SkipRecord(1, ID, listOf("name"), REASON))
    diagnostics.ingredientSkipped(IngredientSkipRecord(2, ID, listOf("name"), REASON))
    diagnostics.alternativesDropped(DroppedAlternativesRecord(3, ID, "ingredients[1].alternatives", 4))

    assertEquals(3, reporter.reports.size)
    val sent = reporter.reports.toString()
    assertFalse(sent, ID in sent)
    assertFalse(sent, REASON in sent)
  }

  @Test
  fun `a name is delivered once per launch, and every occurrence is still logged`() {
    val delivered = mutableListOf<ErrorReport>()
    val diagnostics = ReportingDiagnostics(LogDiagnostics(), OncePerLaunchErrorReporter { delivered += it })

    diagnostics.pantryFailed(StoreOperation.WRITE, "First")
    diagnostics.pantryFailed(StoreOperation.WRITE, "Second")
    diagnostics.pantryFailed(StoreOperation.READ, "Third")

    assertEquals(listOf("pantry-store-failed.write", "pantry-store-failed.read"), delivered.map { it.name })
    assertEquals(mapOf("error" to "First"), delivered.first().details)
    assertEquals(3, ShadowLog.getLogs().size)
  }

  @Test
  fun `the log line comes before the report`() {
    var loggedAtSend = -1
    val diagnostics =
      ReportingDiagnostics(
        LogDiagnostics(),
        object : ErrorReporter {
          override fun send(report: ErrorReport) {
            loggedAtSend = ShadowLog.getLogs().size
          }
        },
      )

    diagnostics.drawingsFailed(DrawingsFailure.NOT_JSON)

    assertEquals(1, loggedAtSend)
  }

  @Test
  fun `a report made before reporting has started is dropped after its log line`() {
    ReportingDiagnostics(LogDiagnostics(), OncePerLaunchErrorReporter())
      .pantryFailed(StoreOperation.OPEN, "IOException")

    assertEquals(Log.ERROR, ShadowLog.getLogs().single().type)
  }

  @Test
  fun `sending never throws`() {
    OncePerLaunchErrorReporter { error("delivery failed") }.send(ErrorReport("recipe-skipped"))
  }

  @Test
  fun `the error is the exception's short class name and never its message`() {
    assertEquals("IOException", IOException("/data/sentinel-path").errorType())
    assertEquals("Throwable", object : Exception("sentinel") {}.errorType())
  }

  @Test
  fun `a catalog failure carries no parser or file message`() {
    val reporter = RecordingErrorReporter()
    val diagnostics = ReportingDiagnostics(LogDiagnostics(), reporter)

    load(CatalogSource { throw IOException("sentinel-path") }, diagnostics)
    load(CatalogSource { "{\"sentinel-text\": " }, diagnostics)

    assertEquals(2, reporter.reports.size)
    val output = reporter.reports.toString() + ShadowLog.getLogs().joinToString("\n") { it.msg }
    assertFalse(output, "sentinel" in output)
    assertTrue(output, "unreadable" in output)
    assertTrue(output, "not-json" in output)
  }

  private fun cases(): List<JsonObject> =
    Json.parseToJsonElement(File(FixtureLoader.fixturesDir, "reports/error-report-cases.json").readText())
      .jsonObject.getValue("cases").jsonArray.map { it.jsonObject }

  private fun run(case: JsonObject, diagnostics: ReportingDiagnostics) {
    val input = case.getValue("input").jsonObject
    when (val channel = case.text("channel")) {
      "recipe-skipped" ->
        diagnostics.recipeSkipped(
          SkipRecord(input.number("index"), input.text("entryId"), input.list("field"), input.text("reason")),
        )

      "ingredient-skipped" ->
        diagnostics.ingredientSkipped(
          IngredientSkipRecord(input.number("index"), input.text("entryId"), input.list("field"), input.text("reason")),
        )

      "alternatives-dropped" ->
        diagnostics.alternativesDropped(
          DroppedAlternativesRecord(
            input.number("index"),
            input.text("entryId"),
            input.text("field"),
            input.number("count"),
          ),
        )

      "catalog-failed" -> {
        val catalog = input.getValue("catalog")
        val text = if (catalog == JsonNull) null else catalog.jsonPrimitive.content
        load(CatalogSource { text ?: throw IOException("no such file") }, diagnostics)
      }

      "drawings-failed" ->
        diagnostics.drawingsFailed(DrawingsFailure.entries.single { it.code == input.text("cause") })

      "pantry-store-failed" -> diagnostics.pantryFailed(input.operation(), input.text("error"))

      "preferences-store-failed" -> diagnostics.recipePreferencesFailed(input.operation(), input.text("error"))

      "orphaned-pantry" -> diagnostics.orphanedPantry(input.number("count"))

      else -> error("unknown channel $channel")
    }
  }

  private fun load(source: CatalogSource, diagnostics: ReportingDiagnostics) {
    runBlocking { SharedCatalog(CatalogRepository(source), diagnostics, Dispatchers.Unconfined).load() }
  }

  /** The report as the fixture writes one, so a number sent as text does not pass. */
  private fun ErrorReport.asJson(): JsonElement = JsonObject(
    mapOf(
      "name" to JsonPrimitive(name),
      "details" to
        JsonObject(
          details.mapValues { (_, value) ->
            if (value is Number) JsonPrimitive(value) else JsonPrimitive(value as String)
          },
        ),
    ),
  )

  private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

  private fun JsonObject.number(key: String) = getValue(key).jsonPrimitive.int

  private fun JsonObject.list(key: String) = (getValue(key) as JsonArray).map { it.jsonPrimitive.content }

  private fun JsonObject.operation() = StoreOperation.entries.single { it.wire == text("operation") }

  private companion object {
    const val ID = "sentinel-entry-id"
    const val REASON = "sentinel-reason"
  }
}
