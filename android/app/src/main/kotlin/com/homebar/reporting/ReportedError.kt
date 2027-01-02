package com.homebar.reporting

/**
 * What a report is handed to Crashlytics as. Crashlytics groups mostly by stack frames, so the one
 * frame here is named for the report, which gives one group per report name.
 */
class ReportedError(name: String) : Exception(name) {
  init {
    stackTrace = arrayOf(StackTraceElement(name, "report", null, -1))
  }
}
