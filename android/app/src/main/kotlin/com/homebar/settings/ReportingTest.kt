package com.homebar.settings

import com.homebar.BuildConfig
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.StoreOperation

/**
 * What "Test crash" and "Test error" do in the reporting test build, a release build made with
 * `-PreportingTest` to check that crashes and reports arrive. No committed file turns the flag on (SCI-064).
 */
class ReportingTest(private val diagnostics: Diagnostics) {
  private var pantryNext = true

  fun crash(): Nothing = error(NAME)

  /** The two store failures in turn, each a report of its own name. */
  fun sendError() {
    if (pantryNext) {
      diagnostics.pantryFailed(StoreOperation.WRITE, NAME)
    } else {
      diagnostics.recipePreferencesFailed(StoreOperation.WRITE, NAME)
    }
    pantryNext = !pantryNext
  }

  private companion object {
    const val NAME = "ReportingTest"
  }
}

/** Null, and so no rows, in every other build. */
fun reportingTestFor(diagnostics: Diagnostics): ReportingTest? =
  if (BuildConfig.REPORTING_TEST) ReportingTest(diagnostics) else null
