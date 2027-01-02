package com.homebar.reporting

/** Crash reporting, started once at launch, before a store or the catalog is opened (SHL-063). */
interface CrashReporting {
  fun start()

  /** Records a report of something that was not a crash. Dropped unless [start] succeeded. */
  fun record(report: ErrorReport)
}

/**
 * Only a release build starts Firebase, and Crashlytics starts with it (SHL-063). Nothing reaches
 * [send] unless the start succeeded, because calling Crashlytics before that ends the app.
 */
class GatedCrashReporting(
  private val isReleaseBuild: Boolean,
  private val startFirebase: () -> Boolean,
  private val send: (ErrorReport) -> Unit,
) : CrashReporting {
  private var tried = false

  @Volatile private var started = false

  override fun start() {
    if (!isReleaseBuild || tried) return
    tried = true
    // A clone without a config file, or a Firebase that can't start, goes on without reports.
    started = runCatching(startFirebase).getOrDefault(false)
  }

  override fun record(report: ErrorReport) {
    if (started) send(report)
  }
}
