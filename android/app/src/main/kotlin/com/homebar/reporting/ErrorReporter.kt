package com.homebar.reporting

import java.util.concurrent.ConcurrentHashMap

/** Where a report goes. Sending never throws, never waits and may be called from any thread. */
interface ErrorReporter {
  fun send(report: ErrorReport)
}

/**
 * Hands each report name to [deliver] once per launch; the names are kept in memory only. Without a
 * [deliver] the report is dropped, which is every build until crash reporting has started.
 */
class OncePerLaunchErrorReporter(private val deliver: (ErrorReport) -> Unit = {}) : ErrorReporter {
  private val sent = ConcurrentHashMap.newKeySet<String>()

  override fun send(report: ErrorReport) {
    if (sent.add(report.name)) runCatching { deliver(report) }
  }
}
