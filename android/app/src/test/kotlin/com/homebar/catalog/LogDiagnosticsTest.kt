package com.homebar.catalog

import android.util.Log
import com.homebar.drawing.DrawingsFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/** What the production channel writes to the platform log (SHL-040). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LogDiagnosticsTest {

  @Before
  fun clearLog() = ShadowLog.clear()

  @Test
  fun `a skipped recipe is logged by position and field, without its id or reason`() {
    LogDiagnostics().recipeSkipped(SkipRecord(7, ID, FIELDS, REASON))

    assertSkipLogged()
  }

  @Test
  fun `a skipped ingredient is logged by position and field, without its id or reason`() {
    LogDiagnostics().ingredientSkipped(IngredientSkipRecord(7, ID, FIELDS, REASON))

    assertSkipLogged()
  }

  @Test
  fun `a catalog failure is logged with its cause and an unknown version`() {
    LogDiagnostics().catalogFailed(CatalogFailure.UnknownVersion(99))

    assertTrue(logged(), "unknown-version 99" in logged())
  }

  @Test
  fun `a drawings failure is logged with its reason`() {
    LogDiagnostics().drawingsFailed(DrawingsFailure.NOT_JSON)

    assertTrue(logged(), "not JSON" in logged())
  }

  @Test
  fun `dropped alternatives are logged as an error by position, path and count, without the id`() {
    LogDiagnostics().alternativesDropped(DroppedAlternativesRecord(7, ID, "ingredients[1].alternatives", 3))

    assertEquals(Log.ERROR, ShadowLog.getLogs().single().type)
    val output = logged()
    assertFalse(output, ID in output)
    assertTrue(output, "index 7: ingredients[1].alternatives had 3" in output)
  }

  private fun assertSkipLogged() {
    assertEquals(1, ShadowLog.getLogs().size)
    val output = logged()
    assertFalse(output, ID in output)
    assertFalse(output, REASON in output)
    assertTrue(output, "index 7" in output)
    FIELDS.forEach { assertTrue(output, it in output) }
  }

  /** Every message and throwable logged, under any tag. */
  private fun logged() =
    ShadowLog.getLogs().joinToString("\n") { "${it.msg}\n${it.throwable?.stackTraceToString().orEmpty()}" }

  private companion object {
    const val ID = "sentinel-entry-id"
    const val REASON = "sentinel-reason"
    val FIELDS = listOf("ingredients", "name")
  }
}
