import ComposableArchitecture
import Dependencies

/// Where a report goes after its log line. Sending never throws, never waits and may be called from
/// any thread.
struct ErrorReportingClient: Sendable {
  var send: @Sendable (ErrorReport) -> Void
}

extension ErrorReportingClient {
  /// Hands on the first report of each name and drops the rest (SHL-038). The names are kept in
  /// memory only, so each launch starts again.
  static func oncePerName(
    _ handOff: @escaping @Sendable (ErrorReport) -> Void
  ) -> ErrorReportingClient {
    let sent = LockIsolated<Set<String>>([])
    return ErrorReportingClient(send: { report in
      let isFirst = sent.withValue { $0.insert(report.name).inserted }
      if isFirst { handOff(report) }
    })
  }
}

extension ErrorReportingClient: DependencyKey {
  /// Crash reporting drops a report unless it has started (SHL-063).
  static let liveValue = ErrorReportingClient.oncePerName { report in
    @Dependency(\.crashReporting) var crashReporting
    crashReporting.record(report)
  }

  /// Unimplemented, so a test that sends a report without overriding this fails.
  static let testValue = ErrorReportingClient(send: unimplemented("ErrorReportingClient.send"))
}

extension DependencyValues {
  var errorReporting: ErrorReportingClient {
    get { self[ErrorReportingClient.self] }
    set { self[ErrorReportingClient.self] = newValue }
  }
}
