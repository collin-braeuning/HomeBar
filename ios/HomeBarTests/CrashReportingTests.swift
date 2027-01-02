import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// SHL-063: reporting starts once, only in a release build, and nothing is handed over unless it
/// did. The tests are a debug build, so Firebase is never started here.
@MainActor
@Suite("Crash reporting")
struct CrashReportingTests {
  private let report = ErrorReport(name: "catalog-failed.not-json")

  /// A gated reporting whose calls to Firebase are written to `calls`.
  private func reporting(
    isReleaseBuild: Bool, starts: Bool = true, calls: LockIsolated<[String]>
  ) -> CrashReporting {
    .gated(
      isReleaseBuild: isReleaseBuild,
      startFirebase: {
        calls.withValue { $0.append("start") }
        return starts
      },
      send: { report in calls.withValue { $0.append(report.name) } }
    )
  }

  @Test("a release build starts Firebase once, and then hands reports on")
  func releaseStartsOnce() {
    let calls = LockIsolated<[String]>([])
    let crashReporting = reporting(isReleaseBuild: true, calls: calls)
    crashReporting.record(report)
    crashReporting.start()
    crashReporting.start()
    crashReporting.record(report)
    #expect(calls.value == ["start", report.name])
  }

  @Test("a debug build never starts it, and drops every report")
  func debugNeverStarts() {
    let calls = LockIsolated<[String]>([])
    let crashReporting = reporting(isReleaseBuild: false, calls: calls)
    crashReporting.start()
    crashReporting.record(report)
    #expect(calls.value == [])
  }

  @Test("when Firebase can't start, every report is dropped")
  func failedStartDrops() {
    let calls = LockIsolated<[String]>([])
    let crashReporting = reporting(isReleaseBuild: true, starts: false, calls: calls)
    crashReporting.start()
    crashReporting.record(report)
    #expect(calls.value == ["start"])
  }

  @Test("without options Firebase does not start")
  func noOptions() {
    // Only a release build is given the config file.
    #expect(!FirebaseStart.start())
  }

  @Test("the app starts reporting as it is made, before anything reads the store")
  func appStarts() {
    let calls = LockIsolated<[String]>([])
    _ = HomeBarApp(
      crashReporting: CrashReporting(
        start: { calls.withValue { $0.append("start") } }, record: { _ in }
      )
    )
    #expect(calls.value == ["start"])
  }

  @Test("the reporter sends through crash reporting, once per name (SHL-038)")
  func reporterSendsThrough() {
    let sent = LockIsolated<[ErrorReport]>([])
    let report = ErrorReport(name: "drawings-failed.not-json")
    withDependencies {
      $0.crashReporting = CrashReporting(
        start: {}, record: { report in sent.withValue { $0.append(report) } }
      )
    } operation: {
      ErrorReportingClient.liveValue.send(report)
      ErrorReportingClient.liveValue.send(report)
    }
    #expect(sent.value == [report])
  }

  @Test("a report is handed to Crashlytics as an error named for it")
  func errorShape() {
    let error = CrashlyticsReporting.error(
      for: ErrorReport(
        name: "alternatives-dropped", details: ["index": .number(3), "field": .text("a.b")]
      )
    )
    #expect(error.domain == "alternatives-dropped")
    #expect(error.code == 0)
    #expect(error.userInfo["index"] as? Int == 3)
    #expect(error.userInfo["field"] as? String == "a.b")
    #expect(error.userInfo.count == 2)
  }
}
