import Dependencies
import OSLog

/// Reports catalog decode skips. Called by the reducer, never by the decoder, so the
/// decoder stays pure and FR-020 is assertable from a returned value (research R2).
struct DiagnosticsClient: Sendable {
  var recordSkip: @Sendable (SkipRecord) -> Void
}

extension DiagnosticsClient: DependencyKey {
  static let liveValue = DiagnosticsClient(
    recordSkip: { skip in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      logger.error(
        "Skipped catalog entry \(skip.index, privacy: .public) field=\(skip.field, privacy: .public) id=\(skip.recipeId?.uuidString ?? "unknown", privacy: .public): \(skip.reason, privacy: .public)"
      )
    }
  )
}

extension DependencyValues {
  var diagnostics: DiagnosticsClient {
    get { self[DiagnosticsClient.self] }
    set { self[DiagnosticsClient.self] = newValue }
  }
}
