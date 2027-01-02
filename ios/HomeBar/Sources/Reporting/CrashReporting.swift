import ComposableArchitecture
import Dependencies

/// Crash reporting, started once at launch, before a store or the catalog is opened (SHL-063).
struct CrashReporting: Sendable {
  var start: @Sendable () -> Void
  /// Records a report of something that was not a crash. Dropped unless `start` succeeded.
  var record: @Sendable (ErrorReport) -> Void
}

extension CrashReporting {
  static func gated(
    isReleaseBuild: Bool,
    startFirebase: @escaping @Sendable () -> Bool,
    send: @escaping @Sendable (ErrorReport) -> Void
  ) -> CrashReporting {
    let tried = LockIsolated(false)
    let started = LockIsolated(false)
    return CrashReporting(
      start: {
        let isFirst = tried.withValue { tried in
          defer { tried = true }
          return !tried
        }
        guard isReleaseBuild, isFirst else { return }
        // A clone without a config file goes on without reports.
        let isStarted = startFirebase()
        started.setValue(isStarted)
      },
      // Calling Crashlytics before Firebase has started ends the app.
      record: { report in if started.value { send(report) } }
    )
  }

  static var isReleaseBuild: Bool {
    #if DEBUG
      false
    #else
      true
    #endif
  }
}

extension CrashReporting: DependencyKey {
  static let liveValue = CrashReporting.gated(
    isReleaseBuild: isReleaseBuild,
    startFirebase: { FirebaseStart.start() },
    send: { CrashlyticsReporting.record($0) }
  )

  /// Unimplemented, so a test that reaches crash reporting without overriding it fails.
  static let testValue = CrashReporting(
    start: unimplemented("CrashReporting.start"), record: unimplemented("CrashReporting.record")
  )
}

extension DependencyValues {
  var crashReporting: CrashReporting {
    get { self[CrashReporting.self] }
    set { self[CrashReporting.self] = newValue }
  }
}
