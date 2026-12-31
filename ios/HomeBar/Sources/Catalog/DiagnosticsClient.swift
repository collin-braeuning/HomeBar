import Dependencies
import OSLog

/// Reports catalog and pantry problems. Called by the state layer, never by the decoder, so the
/// decoder stays pure and every skip is assertable from a returned value (SHL-039; why: 001
/// research R2). Catalog problems are reported by the one shared load, not by a screen (SHL-016).
struct DiagnosticsClient: Sendable {
  var recordSkip: @Sendable (SkipRecord) -> Void
  /// A skipped ingredient. Distinct from `recordSkip` (CAT-011): a dropped recipe leaves a
  /// usable app, a dropped ingredient changes what the app contains and cascades to every
  /// recipe that references it.
  var recordIngredientSkip: @Sendable (IngredientSkipRecord) -> Void
  /// A line of a recipe that loads had alternatives ignored (CAT-075). Nothing was skipped.
  var recordDroppedAlternatives: @Sendable (DroppedAlternatives) -> Void = { _ in }
  /// A catalog that could not be read at all. Separate from `recordSkip`: one entry being
  /// dropped and the whole file being unusable are different events and are logged at
  /// different levels. Mirrors Android's `Diagnostics.catalogFailed`.
  var recordFailure: @Sendable (String) -> Void
  /// The drawings file could not be read, so no drink is drawn (DRW-009). Apart from
  /// `recordFailure`, because every recipe still shows.
  var recordDrawingsFailure: @Sendable (_ reason: String) -> Void = { _ in }
  /// Pantry records naming an ingredient the catalog no longer has (PAN-049). The first channel
  /// that reports on user data rather than bundled content, so everything it carries is private
  /// from the first line (PAN-059).
  var recordOrphanedPantry: @Sendable (_ count: Int) -> Void = { _ in }
  /// The pantry store failed (PAN-059 to PAN-064). `operation` is one
  /// of `open`, `write`; `errorType` is the failing error's type name. Nothing else travels: no
  /// ingredient ids, no counts.
  var recordPantryFailure: @Sendable (_ operation: String, _ errorType: String) -> Void = { _, _ in }
  /// The recipe preferences store failed (specs/contracts/diagnostics.md, "Stores that hold the
  /// person's data"). `operation` is one of `open`, `read`, `observe`, `write`; `errorType` is the
  /// failing error's type name. Nothing else travels: no ids, names, unit or counts.
  var recordPreferencesFailure: PreferencesFailureRecorder = { _, _ in }
  typealias PreferencesFailureRecorder = @Sendable (_ operation: String, _ errorType: String) -> Void
}

extension DiagnosticsClient: DependencyKey {
  static let liveValue = DiagnosticsClient(
    recordSkip: { skip in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      // Annotated by what each value *is*, not by what is convenient to read.
      //
      // `index` and `field` stay public: a position and a key path from a closed
      // vocabulary, derived from the schema rather than from any content. Together with the
      // log level they carry the whole triage signal.
      //
      // `recipeId` and `reason` are private. Both are harmless today — the catalog is
      // bundled, so the id is ours, and every `reason` is a static literal. Neither stays
      // harmless at v2, which adds recipe authoring: the id then names a record belonging to
      // the person, and `reason` is free text by contract, so one future interpolation of a
      // failing value puts their recipe in the log. Redaction costs almost nothing, because
      // `.private` values are still shown when reading the log from a connected device — it
      // withholds them only from collected logs, which are exactly the ones that travel.
      logger.error(
        """
        Skipped catalog entry \(skip.index, privacy: .public) \
        field=\(skip.field.joined(separator: ","), privacy: .public) \
        id=\(skip.recipeId?.uuidString ?? "unknown", privacy: .private) \
        reason=\(skip.reason, privacy: .private)
        """
      )
    },
    recordIngredientSkip: { skip in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      // Bundled-catalog content, not user data. Same annotation as the recipe channel.
      logger.error(
        """
        Skipped catalog ingredient \(skip.index, privacy: .public) \
        field=\(skip.field.joined(separator: ","), privacy: .public) \
        id=\(skip.ingredientId?.uuidString ?? "unknown", privacy: .private) \
        reason=\(skip.reason, privacy: .private)
        """
      )
    },
    recordDroppedAlternatives: { dropped in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      // Annotated as a skip is: a position, a key path and a number are public, the id is not.
      logger.error(
        """
        Dropped alternatives of catalog entry \(dropped.index, privacy: .public) \
        field=\(dropped.field, privacy: .public) count=\(dropped.count, privacy: .public) \
        id=\(dropped.recipeId.uuidString, privacy: .private)
        """
      )
    },
    recordFailure: { reason in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      // Public: this channel only ever describes the bundled catalog, and every reason is
      // one of `CatalogError`'s own strings. If a user-owned store ever reports through
      // here, this annotation has to be revisited with it.
      logger.fault("Catalog failed to load: \(reason, privacy: .public)")
    },
    recordDrawingsFailure: { reason in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "catalog")
      // Public: the file is the app's own, and every reason is one of `Drawings.Failure`'s.
      logger.fault("Drawings failed to load: \(reason, privacy: .public)")
    },
    recordOrphanedPantry: { count in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "pantry")
      // That a person owns something the catalog lacks is their data. Redacted, count included,
      // so a collected log reveals only that the event happened.
      logger.error("Pantry holds \(count, privacy: .private) record(s) for unknown ingredients")
    },
    recordPantryFailure: { operation, errorType in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "pantry")
      // Both values come from closed sets we own (an operation name, a Swift type name), so
      // neither can carry the person's data.
      logger.error(
        "Pantry store failed op=\(operation, privacy: .public) error=\(errorType, privacy: .public)"
      )
    },
    recordPreferencesFailure: { operation, errorType in
      let logger = Logger(subsystem: "com.homebar.HomeBar", category: "preferences")
      // Both values come from closed sets we own, so neither can carry the person's data.
      logger.error(
        """
        Recipe preferences store failed op=\(operation, privacy: .public) \
        error=\(errorType, privacy: .public)
        """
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
