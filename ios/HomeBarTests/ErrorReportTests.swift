import Dependencies
import Foundation
import Testing

@testable import HomeBar

/// Every row of specs/contracts/fixtures/reports/error-report-cases.json, and how a report is sent
/// (SHL-037 to SHL-039 in specs/areas/app-shell.md).
struct ErrorReportTests {
  /// Calls the channel a case names, with its input.
  private func raise(_ test: ReportCase, on diagnostics: DiagnosticsClient) throws {
    switch test.channel {
    case "recipe-skipped", "ingredient-skipped", "alternatives-dropped":
      try raiseEntry(test, on: diagnostics)
    case "catalog-failed":
      try raiseCatalog(test, on: diagnostics)
    case "drawings-failed":
      let failures: [String: Drawings.Failure] = [
        "not-found": .notFound, "not-json": .notJSON, "unknown-version": .unknownVersion,
        "bad-contents": .badContents
      ]
      let cause = try #require(test.input.cause)
      diagnostics.recordDrawingsFailure(try #require(failures[cause]))
    case "pantry-store-failed", "preferences-store-failed":
      let name = try #require(test.input.operation)
      let operation = try #require(StoreOperation(rawValue: name))
      let error = try #require(test.input.error)
      if test.channel == "pantry-store-failed" {
        diagnostics.recordPantryFailure(operation, error)
      } else {
        diagnostics.recordPreferencesFailure(operation, error)
      }
    case "orphaned-pantry":
      diagnostics.recordOrphanedPantry(try #require(test.input.count))
    default:
      Issue.record("\(test.id): unknown channel \(test.channel)")
    }
  }

  private func raiseEntry(_ test: ReportCase, on diagnostics: DiagnosticsClient) throws {
    let input = test.input
    let index = try #require(input.index)
    switch try #require(input.field) {
    case .one(let field):
      diagnostics.recordDroppedAlternatives(
        DroppedAlternatives(
          index: index, recipeId: try #require(input.entryId), field: field,
          count: try #require(input.count)
        )
      )
    case .many(let field):
      let reason = try #require(input.reason)
      if test.channel == "recipe-skipped" {
        diagnostics.recordSkip(
          SkipRecord(index: index, recipeId: input.entryId, field: field, reason: reason)
        )
      } else {
        diagnostics.recordIngredientSkip(
          IngredientSkipRecord(index: index, ingredientId: input.entryId, field: field, reason: reason)
        )
      }
    }
  }

  private func raiseCatalog(_ test: ReportCase, on diagnostics: DiagnosticsClient) throws {
    let text = test.input.catalog
    let client = CatalogClient.decoding(loadCatalogData: {
      guard let text else { throw CocoaError(.fileNoSuchFile) }
      return Data(text.utf8)
    })
    do {
      _ = try client.load()
      Issue.record("\(test.id): the catalog loaded")
    } catch let failure as CatalogError {
      diagnostics.recordFailure(failure)
    }
  }

  /// A log that writes the channel's name into `events`.
  private func recordingLog(_ events: LockIsolated<[String]>) -> DiagnosticsClient {
    let add: @Sendable (String) -> Void = { event in events.withValue { $0.append(event) } }
    return DiagnosticsClient(
      recordSkip: { _ in add("log recipe") },
      recordIngredientSkip: { _ in add("log ingredient") },
      recordDroppedAlternatives: { _ in add("log alternatives") },
      recordFailure: { _ in add("log catalog") },
      recordDrawingsFailure: { _ in add("log drawings") },
      recordOrphanedPantry: { _ in add("log orphaned") },
      recordPantryFailure: { _, _ in add("log pantry") },
      recordPreferencesFailure: { _, _ in add("log preferences") }
    )
  }

  @Test("the shared cases were read")
  func casesWereRead() {
    #expect(ReportCase.all.count == 25)
    #expect(Set(ReportCase.all.map(\.id)).count == ReportCase.all.count)
  }

  @Test("each case logs, then makes the report the table gives", arguments: ReportCase.all)
  func sharedCase(test: ReportCase) throws {
    let events = LockIsolated<[String]>([])
    let sent = LockIsolated<[ErrorReport]>([])
    let diagnostics = DiagnosticsClient.reporting(
      recordingLog(events),
      to: ErrorReportingClient(send: { report in
        events.withValue { $0.append("report") }
        sent.withValue { $0.append(report) }
      })
    )
    try raise(test, on: diagnostics)
    #expect(sent.value == test.expected)
    #expect(events.value.count == 1 + test.expected.count)
    #expect(events.value.first?.hasPrefix("log ") == true)
  }

  @Test("no report holds an entry's id or a skip's reason")
  func nothingFromTheEntry() throws {
    let sent = LockIsolated<[ErrorReport]>([])
    let diagnostics = DiagnosticsClient.reporting(
      FixtureLoader.silentDiagnostics,
      to: ErrorReportingClient(send: { report in sent.withValue { $0.append(report) } })
    )
    let cases = ReportCase.all.filter { $0.input.entryId != nil }
    for test in cases { try raise(test, on: diagnostics) }
    #expect(sent.value.count == cases.count && !cases.isEmpty)
    let text = String(describing: sent.value).lowercased()
    for test in cases {
      #expect(!text.contains(try #require(test.input.entryId).uuidString.lowercased()))
      if let reason = test.input.reason { #expect(!text.contains(reason)) }
    }
  }

  @Test("a name is sent once, and another name still goes")
  func oncePerName() {
    let sent = LockIsolated<[ErrorReport]>([])
    let reporter = ErrorReportingClient.oncePerName { report in sent.withValue { $0.append(report) } }
    reporter.send(ErrorReport(name: "a", details: ["index": .number(1)]))
    reporter.send(ErrorReport(name: "a", details: ["index": .number(2)]))
    reporter.send(ErrorReport(name: "b"))
    #expect(sent.value == [ErrorReport(name: "a", details: ["index": .number(1)]), ErrorReport(name: "b")])
  }

  @Test("the same name sent from many threads goes once")
  func oncePerNameFromManyThreads() {
    let count = LockIsolated(0)
    let reporter = ErrorReportingClient.oncePerName { _ in count.withValue { $0 += 1 } }
    DispatchQueue.concurrentPerform(iterations: 200) { _ in reporter.send(ErrorReport(name: "a")) }
    #expect(count.value == 1)
  }

  @Test("every occurrence is logged, and one report follows the first")
  func logKeepsEveryOccurrence() {
    let events = LockIsolated<[String]>([])
    let diagnostics = DiagnosticsClient.reporting(
      recordingLog(events),
      to: .oncePerName { _ in events.withValue { $0.append("report") } }
    )
    diagnostics.recordPantryFailure(.write, "MadeUpError")
    diagnostics.recordPantryFailure(.write, "MadeUpError")
    #expect(events.value == ["log pantry", "report", "log pantry"])
  }

  @Test("before reporting can start, a report is dropped and nothing fails")
  func droppedWithoutStart() {
    withDependencies {
      // The real one, which this debug build never starts.
      $0.crashReporting = .liveValue
    } operation: {
      ErrorReportingClient.liveValue.send(ErrorReport(name: "dropped"))
    }
  }

  @Test("`error` is the type, the domain and the code, never the message")
  func errorText() {
    let error = NSError(
      domain: "SwiftData.SwiftDataError", code: 7,
      userInfo: [NSLocalizedDescriptionKey: "a person's drink"]
    )
    #expect(errorDetail(error) == "NSError SwiftData.SwiftDataError 7")

    enum StoreError: Error { case full(String) }
    let swift = StoreError.full("a person's drink")
    #expect(errorDetail(swift).hasPrefix("StoreError "))
    #expect(errorDetail(swift).hasSuffix(" \((swift as NSError).code)"))
    #expect(!errorDetail(swift).contains("drink"))
  }
}
