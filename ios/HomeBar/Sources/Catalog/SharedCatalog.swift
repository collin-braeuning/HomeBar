import Dependencies
import Foundation

/// A successful read, or the catalog-level failure.
typealias CatalogOutcome = Result<CatalogLoadResult, CatalogError>

/// The process's one catalog read (SHL-012 to SHL-020 in specs/areas/app-shell.md).
/// Every reader takes this; none calls `CatalogClient` or reports catalog problems itself.
struct SharedCatalog: Sendable {
  /// The kept outcome if the read has finished; `nil` otherwise. Never starts a read.
  var current: @Sendable () -> CatalogOutcome?
  /// The outcome. The first call reads and reports; every call returns the same value.
  var outcome: @Sendable () async -> CatalogOutcome
}

extension SharedCatalog {
  /// Memoising implementation over a pure client. Reports through `diagnostics` once (SHL-016).
  /// `drawingsFailure` reads the drawings if nothing has yet, and says why if that failed (DRW-009).
  static func loadingOnce(
    client: CatalogClient,
    diagnostics: DiagnosticsClient,
    drawingsFailure: @escaping @Sendable () -> String? = { nil }
  ) -> SharedCatalog {
    let kept = LockIsolated<CatalogOutcome?>(nil)
    let once = OnceTask()
    return SharedCatalog(
      current: { kept.value },
      outcome: {
        await once.value {
          if let reason = drawingsFailure() { diagnostics.recordDrawingsFailure(reason) }
          let outcome = readAndReport(client: client, diagnostics: diagnostics)
          // Kept only after the reports, so no reader sees an outcome ahead of its log.
          kept.setValue(outcome)
          return outcome
        }
      }
    )
  }

  private static func readAndReport(
    client: CatalogClient, diagnostics: DiagnosticsClient
  ) -> CatalogOutcome {
    do {
      let result = try client.load()
      // The decoder returns skips as data; reporting them is this load's job.
      for skip in result.ingredientSkips { diagnostics.recordIngredientSkip(skip) }
      for dropped in result.droppedAlternatives { diagnostics.recordDroppedAlternatives(dropped) }
      for skip in result.skips { diagnostics.recordSkip(skip) }
      return .success(result)
    } catch {
      let failure = error as? CatalogError ?? .unreadable
      diagnostics.recordFailure(failure.diagnosticReason)
      return .failure(failure)
    }
  }

  /// Runs the first operation it is given and hands that one result to every caller.
  private actor OnceTask {
    private var task: Task<CatalogOutcome, Never>?

    func value(_ operation: @escaping @Sendable () -> CatalogOutcome) async -> CatalogOutcome {
      // Detached: the read is not isolated to this actor, and cancelling whoever asked first
      // does not cancel it.
      let task = self.task ?? Task.detached { operation() }
      self.task = task
      return await task.value
    }
  }
}

extension SharedCatalog: DependencyKey {
  static let liveValue = SharedCatalog.loadingOnce(
    client: .liveValue,
    diagnostics: .liveValue,
    drawingsFailure: { Drawings.shared.failure?.rawValue }
  )

  /// Unimplemented, so a test that reaches the catalog without overriding this fails.
  static let testValue = SharedCatalog(
    current: unimplemented("SharedCatalog.current", placeholder: nil),
    outcome: unimplemented("SharedCatalog.outcome", placeholder: .failure(.unreadable))
  )
}

extension DependencyValues {
  var sharedCatalog: SharedCatalog {
    get { self[SharedCatalog.self] }
    set { self[SharedCatalog.self] = newValue }
  }
}
