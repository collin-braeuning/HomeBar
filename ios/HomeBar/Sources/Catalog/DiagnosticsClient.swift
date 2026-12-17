import Dependencies
import OSLog

/// Reports catalog decode skips. Called by the reducer, never by the decoder, so the
/// decoder stays pure and FR-020 is assertable from a returned value (research R2).
struct DiagnosticsClient: Sendable {
  var recordSkip: @Sendable (SkipRecord) -> Void
  /// A catalog that could not be read at all. Separate from `recordSkip`: one entry being
  /// dropped and the whole file being unusable are different events and are logged at
  /// different levels. Mirrors Android's `Diagnostics.catalogFailed`.
  var recordFailure: @Sendable (String) -> Void
}

extension DiagnosticsClient: DependencyKey {
  static let liveValue = DiagnosticsClient(
    recordSkip: { skip in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      logger.error(
        "Skipped catalog entry \(skip.index, privacy: .public) field=\(skip.field, privacy: .public) id=\(skip.recipeId?.uuidString ?? "unknown", privacy: .public): \(skip.reason, privacy: .public)"
      )
    },
    recordFailure: { reason in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      logger.fault("Catalog failed to load: \(reason, privacy: .public)")
    }
  )
}

extension DependencyValues {
  var diagnostics: DiagnosticsClient {
    get { self[DiagnosticsClient.self] }
    set { self[DiagnosticsClient.self] = newValue }
  }
}
