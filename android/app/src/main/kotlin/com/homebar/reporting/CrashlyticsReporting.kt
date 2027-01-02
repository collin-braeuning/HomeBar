package com.homebar.reporting

import com.google.firebase.crashlytics.CustomKeysAndValues
import com.google.firebase.crashlytics.FirebaseCrashlytics

/** Every Crashlytics call is here. Only to be called once Firebase has started (SHL-064). */
fun recordInCrashlytics(report: ErrorReport) {
  val keys = CustomKeysAndValues.Builder()
  report.details.forEach { (key, value) ->
    when (value) {
      is Int -> keys.putInt(key, value)
      is Long -> keys.putLong(key, value)
      else -> keys.putString(key, value.toString())
    }
  }
  FirebaseCrashlytics.getInstance().recordException(ReportedError(report.name), keys.build())
}
