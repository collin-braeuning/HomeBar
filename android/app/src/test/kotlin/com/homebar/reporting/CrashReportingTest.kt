package com.homebar.reporting

import androidx.test.core.app.ApplicationProvider
import com.homebar.HomeBarApplication
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Records the calls made to crash reporting, and whether the app's graph existed at [start]. */
class RecordingCrashReporting(private val graphBuilt: () -> Boolean) : CrashReporting {
  val calls = mutableListOf<String>()

  override fun start() {
    calls += if (graphBuilt()) "start after the graph" else "start"
  }

  override fun record(report: ErrorReport) {
    calls += report.name
  }
}

class RecordingApplication : HomeBarApplication() {
  val reporting = RecordingCrashReporting { runCatching { graph }.isSuccess }

  override fun createCrashReporting(): CrashReporting = reporting
}

class CrashReportingTest {

  private var starts = 0
  private val sent = mutableListOf<ErrorReport>()
  private val report = ErrorReport("drawings-failed.not-json")

  private fun reporting(isReleaseBuild: Boolean = true, startFirebase: () -> Boolean = { true }) = GatedCrashReporting(
    isReleaseBuild,
    startFirebase = {
      starts++
      startFirebase()
    },
    send = { sent += it },
  )

  @Test
  fun `a release build starts Firebase once and then records`() {
    val reporting = reporting()

    reporting.start()
    reporting.start()
    reporting.record(report)

    assertEquals(1, starts)
    assertEquals(listOf(report), sent)
  }

  @Test
  fun `a debug build never starts Firebase, and its reports are dropped`() {
    val reporting = reporting(isReleaseBuild = false)

    reporting.start()
    reporting.record(report)

    assertEquals(0, starts)
    assertEquals(emptyList<ErrorReport>(), sent)
  }

  @Test
  fun `without options nothing starts and a report is dropped`() {
    val reporting = reporting(startFirebase = { false })

    reporting.start()
    reporting.record(report)

    assertEquals(emptyList<ErrorReport>(), sent)
  }

  @Test
  fun `a start that throws leaves the app running without reports`() {
    val reporting = reporting(startFirebase = { error("no Firebase") })

    reporting.start()
    reporting.record(report)

    assertEquals(emptyList<ErrorReport>(), sent)
  }

  @Test
  fun `a report made before the start is dropped`() {
    reporting().record(report)

    assertEquals(emptyList<ErrorReport>(), sent)
  }

  @Test
  fun `a reported error is grouped by its name alone`() {
    val error = ReportedError("pantry-store-failed.write")

    assertEquals("pantry-store-failed.write", error.message)
    assertNull(error.cause)
    assertArrayEquals(
      arrayOf(StackTraceElement("pantry-store-failed.write", "report", null, -1)),
      error.stackTrace,
    )
    assertFalse(ReportedError("another").stackTrace.contentEquals(error.stackTrace))
  }
}

/** FR-012: the application starts reporting before it opens a store or reads the catalog. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = RecordingApplication::class)
class CrashReportingStartTest {

  @Test
  fun `the application starts reporting first, once`() {
    val app = ApplicationProvider.getApplicationContext<HomeBarApplication>() as RecordingApplication

    assertEquals(listOf("start"), app.reporting.calls)
  }
}
