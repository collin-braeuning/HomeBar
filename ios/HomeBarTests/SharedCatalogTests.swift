import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// The shared load: SHL-012 to SHL-018 in specs/areas/app-shell.md (006's obligations S1 to S6).
struct SharedCatalogTests {
  /// Records every report, in call order, into one log.
  private func recording(_ log: LockIsolated<[String]>) -> DiagnosticsClient {
    DiagnosticsClient(
      recordSkip: { skip in log.withValue { $0.append("recipe \(skip.index)") } },
      recordIngredientSkip: { skip in log.withValue { $0.append("ingredient \(skip.index)") } },
      recordDroppedAlternatives: { dropped in
        log.withValue { $0.append("alternatives \(dropped.index) \(dropped.field) \(dropped.count)") }
      },
      recordFailure: { failure in log.withValue { $0.append("failure \(failure.cause)") } },
      recordDrawingsFailure: { failure in log.withValue { $0.append("drawings \(failure.rawValue)") } }
    )
  }

  @Test("concurrent askers share one read")
  func concurrentAskers() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let reads = LockIsolated(0)
    let shared = SharedCatalog.loadingOnce(
      client: FixtureLoader.countingClient(fixture: "valid-minimal.json", reads: reads),
      diagnostics: FixtureLoader.silentDiagnostics
    )
    async let first = shared.outcome()
    async let second = shared.outcome()
    async let third = shared.outcome()
    let outcomes = await [first, second, third]
    #expect(outcomes == Array(repeating: .success(expected), count: 3))
    #expect(reads.value == 1)
  }

  @Test("malformed-ingredient reports each skip once")
  func malformedIngredient() async {
    let log = LockIsolated<[String]>([])
    let shared = FixtureLoader.sharedCatalog(
      fixture: "malformed-ingredient.json", diagnostics: recording(log)
    )
    _ = await shared.outcome()
    _ = await shared.outcome()
    // Ingredient skips, then the recipe skips they cascade into.
    #expect(log.value == ["ingredient 1", "recipe 0"])
  }

  @Test("line-choices reports each line cut short once (CAT-075)")
  func alternativesDropped() async {
    let log = LockIsolated<[String]>([])
    let shared = FixtureLoader.sharedCatalog(fixture: "line-choices.json", diagnostics: recording(log))
    _ = await shared.outcome()
    _ = await shared.outcome()
    #expect(
      log.value.filter { $0.hasPrefix("alternatives") } == [
        "alternatives 0 ingredients[2].alternatives 3", "alternatives 0 ingredients[8].alternatives 3"
      ]
    )
  }

  @Test("one-malformed-entry reports one recipe skip once")
  func oneMalformedEntry() async {
    let log = LockIsolated<[String]>([])
    let shared = FixtureLoader.sharedCatalog(
      fixture: "one-malformed-entry.json", diagnostics: recording(log)
    )
    _ = await shared.outcome()
    _ = await shared.outcome()
    #expect(log.value == ["recipe 1"])
  }

  @Test("a failure is reported once, before the outcome is returned, and kept")
  func failure() async {
    let reads = LockIsolated(0)
    let log = LockIsolated<[String]>([])
    let shared = SharedCatalog.loadingOnce(
      client: FixtureLoader.countingClient(fixture: "not-json.json", reads: reads),
      diagnostics: recording(log)
    )
    let first = await shared.outcome()
    log.withValue { $0.append("returned") }
    let second = await shared.outcome()
    log.withValue { $0.append("returned") }
    #expect(first == .failure(.notJSON))
    #expect(second == .failure(.notJSON))
    #expect(log.value == ["failure not-json", "returned", "returned"])
    #expect(reads.value == 1)
  }

  @Test("a drawings failure is reported once, before the catalog's reports, and the catalog still loads")
  func drawingsFailure() async throws {
    let expected = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    let log = LockIsolated<[String]>([])
    let shared = SharedCatalog.loadingOnce(
      client: FixtureLoader.client(fixture: "one-malformed-entry.json"),
      diagnostics: recording(log),
      drawingsFailure: { .notJSON }
    )
    #expect(await shared.outcome() == .success(expected))
    log.withValue { $0.append("returned") }
    _ = await shared.outcome()
    #expect(log.value == ["drawings not JSON", "recipe 1", "returned"])
  }

  @Test("a drawings failure and a catalog failure are each reported once")
  func bothFailures() async {
    let log = LockIsolated<[String]>([])
    let shared = SharedCatalog.loadingOnce(
      client: FixtureLoader.client(fixture: "not-json.json"),
      diagnostics: recording(log),
      drawingsFailure: { .notFound }
    )
    _ = await shared.outcome()
    _ = await shared.outcome()
    #expect(log.value == ["drawings not found", "failure not-json"])
  }

  @Test("valid-minimal reports nothing")
  func nothingToReport() async {
    let log = LockIsolated<[String]>([])
    let shared = FixtureLoader.sharedCatalog(
      fixture: "valid-minimal.json", diagnostics: recording(log)
    )
    _ = await shared.outcome()
    #expect(log.value.isEmpty)
  }

  @Test("current is nil before and the outcome after")
  func current() async {
    let reads = LockIsolated(0)
    let shared = SharedCatalog.loadingOnce(
      client: FixtureLoader.countingClient(fixture: "valid-minimal.json", reads: reads),
      diagnostics: FixtureLoader.silentDiagnostics
    )
    #expect(shared.current() == nil)
    #expect(reads.value == 0)
    let outcome = await shared.outcome()
    #expect(shared.current() == outcome)
    #expect(reads.value == 1)
  }

  @Test("a cancelled first asker still keeps and reports the read")
  func cancelledFirstAsker() async throws {
    let expected = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    let reads = LockIsolated(0)
    let log = LockIsolated<[String]>([])
    let counting = FixtureLoader.countingClient(fixture: "one-malformed-entry.json", reads: reads)
    let gate = DispatchSemaphore(value: 0)
    let (entered, enteredContinuation) = AsyncStream.makeStream(of: Void.self)
    let shared = SharedCatalog.loadingOnce(
      client: CatalogClient(load: {
        enteredContinuation.yield()
        gate.wait()
        // A read that took on its asker's cancellation would fail here.
        try Task.checkCancellation()
        return try counting.load()
      }),
      diagnostics: recording(log)
    )

    let first = Task { await shared.outcome() }
    for await _ in entered { break }
    first.cancel()
    gate.signal()

    let second = await shared.outcome()
    #expect(second == .success(expected))
    #expect(shared.current() == second)
    #expect(reads.value == 1)
    #expect(log.value == ["recipe 1"])
  }
}
