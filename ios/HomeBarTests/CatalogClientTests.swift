import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

struct CatalogClientTests {
  private func id(_ number: Int) -> UUID {
    UUID(uuidString: String(format: "a1000000-0000-4000-8000-%012d", number))!
  }

  @Test("valid-minimal: 2 recipes, 4+ ingredients resolved, null measure and empty steps preserved")
  func validMinimal() throws {
    let result = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    #expect(result.recipes.count == 2)
    #expect(result.ingredients.count == 7)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.recipes.contains { $0.steps.isEmpty })
    #expect(result.recipes.flatMap(\.ingredients).contains { $0.measure == nil })
    // Every line resolves, and the same ingredient carries a different measure per recipe.
    let known = Set(result.ingredients.map(\.id))
    #expect(result.recipes.flatMap(\.ingredients).allSatisfy { known.contains($0.ingredientId) })
  }

  @Test("empty-catalog: empty state, not an error")
  func emptyCatalog() throws {
    let result = try FixtureLoader.client(fixture: "empty-catalog.json").load()
    #expect(result.recipes.isEmpty)
    #expect(result.ingredients.isEmpty)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
  }

  @Test("one-malformed-entry: 2 loaded, 1 skip at index 1 for ingredients")
  func oneMalformedEntry() throws {
    let result = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    #expect(result.recipes.map(\.name) == ["Daiquiri", "Negroni"])
    #expect(result.ingredients.count == 7)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.skips.count == 1)
    let skip = try #require(result.skips.first)
    #expect(skip.index == 1)
    #expect(skip.recipeId == UUID(uuidString: "2c9e6679-7425-40de-944b-e07fc1f90ae7"))
    #expect(skip.field == ["ingredients"])
    #expect(!skip.reason.isEmpty)
  }

  @Test("v1-document: well-formed version 1 is refused, not read")
  func v1Document() {
    #expect(throws: CatalogError.unsupportedSchemaVersion(1)) {
      try FixtureLoader.client(fixture: "v1-document.json").load()
    }
  }

  @Test("dangling-reference: second recipe skipped at ingredients[1].ingredientId")
  func danglingReference() throws {
    let result = try FixtureLoader.client(fixture: "dangling-reference.json").load()
    #expect(result.recipes.map(\.name) == ["Daiquiri"])
    #expect(result.ingredients.count == 7)
    #expect(result.ingredientSkips.isEmpty)
    let skip = try #require(result.skips.first)
    #expect(result.skips.count == 1)
    #expect(skip.index == 1)
    #expect(skip.recipeId == UUID(uuidString: "4c9e6679-7425-40de-944b-e07fc1f90ae7"))
    #expect(skip.field == ["ingredients[1].ingredientId"])
  }

  @Test("malformed-ingredient: one ingredient skipped, and its recipe cascades")
  func malformedIngredient() throws {
    let result = try FixtureLoader.client(fixture: "malformed-ingredient.json").load()
    #expect(result.ingredients.map(\.name) == ["Gin", "Sweet vermouth"])
    #expect(result.ingredientSkips.count == 1)
    let ingredientSkip = try #require(result.ingredientSkips.first)
    #expect(ingredientSkip.index == 1)
    #expect(ingredientSkip.ingredientId == id(6))
    #expect(ingredientSkip.field == ["category"])
    // Negroni names the skipped Campari; Gin and Vermouth does not.
    #expect(result.recipes.map(\.name) == ["Gin and Vermouth"])
    #expect(result.skips.count == 1)
    let recipeSkip = try #require(result.skips.first)
    #expect(recipeSkip.index == 0)
    #expect(recipeSkip.field == ["ingredients[1].ingredientId"])
  }

  @Test("unreferenced-ingredient: loads normally with no skips")
  func unreferencedIngredient() throws {
    let result = try FixtureLoader.client(fixture: "unreferenced-ingredient.json").load()
    #expect(result.recipes.count == 1)
    #expect(result.ingredients.count == 8)
    #expect(result.ingredients.contains { $0.name == "Orgeat" })
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
  }

  @Test("empty-ingredients: every recipe skipped, both lists empty, not an error")
  func emptyIngredients() throws {
    let result = try FixtureLoader.client(fixture: "empty-ingredients.json").load()
    #expect(result.recipes.isEmpty)
    #expect(result.ingredients.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.skips.count == 2)
    // Every line is unresolvable, and every line is reported: 4 lines, then 3.
    #expect(result.skips.map(\.field) == [
      (0..<4).map { "ingredients[\($0)].ingredientId" },
      (0..<3).map { "ingredients[\($0)].ingredientId" }
    ])
  }

  @Test("multiple-failures: every failing field reported, sorted by code point")
  func multipleFailures() throws {
    let result = try FixtureLoader.client(fixture: "multiple-failures.json").load()
    #expect(result.recipes.map(\.name) == ["Negroni"])
    #expect(result.skips.count == 2)
    let three = try #require(result.skips.first { $0.index == 1 })
    #expect(
      three.field == ["ingredients[0].ingredientId", "ingredients[1].measure", "steps[1]"]
    )
    let order = try #require(result.skips.first { $0.index == 2 })
    // `[10]` before `[2]` is the contract, not a bug.
    #expect(order.field == ["ingredients[10].measure", "ingredients[2].measure"])
  }

  @Test("absent-metadata-key: an absent key is a fault even where null is legal")
  func absentMetadataKey() throws {
    let result = try FixtureLoader.client(fixture: "absent-metadata-key.json").load()
    #expect(result.recipes.map(\.name) == ["Negroni"])
    #expect(result.skips.count == 2)
    let noDeleted = try #require(result.skips.first { $0.index == 1 })
    #expect(noDeleted.field == ["deletedAt"])
    let noMeta = try #require(result.skips.first { $0.index == 2 })
    #expect(noMeta.field == ["deletedAt", "ownerId"])
  }

  @Test("accumulation-edges: ingredient and recipe faults accumulate; malformed entries reserve nothing")
  func accumulationEdges() throws {
    let result = try FixtureLoader.client(fixture: "accumulation-edges.json").load()
    #expect(result.ingredients.count == 2)
    #expect(result.recipes.count == 1)
    #expect(result.ingredientSkips.map(\.field) == [["category", "name"], ["category", "id"], ["category"]])
    #expect(result.ingredientSkips.map(\.index) == [2, 3, 4])
    #expect(result.skips.map(\.field) == [
      ["ingredients", "name"], ["ingredients", "name"], ["ingredients", "name"], ["descriptor", "id"]
    ])
    #expect(result.skips.map(\.index) == [1, 2, 3, 4])
  }

  @Test("mixed-case-ids: ids compare case-insensitively; a case-only duplicate is skipped")
  func mixedCaseIds() throws {
    let result = try FixtureLoader.client(fixture: "mixed-case-ids.json").load()
    #expect(result.ingredients.count == 2)
    #expect(result.recipes.count == 1)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.map(\.field) == [["id"]])
    #expect(result.ingredientSkips.map(\.index) == [2])
  }

  @Test("unknown-schema-version: refused outright")
  func unknownSchemaVersion() {
    #expect(throws: CatalogError.unsupportedSchemaVersion(99)) {
      try FixtureLoader.client(fixture: "unknown-schema-version.json").load()
    }
  }

  @Test("not-json: error, never the empty state")
  func notJSON() {
    #expect(throws: CatalogError.notJSON) {
      try FixtureLoader.client(fixture: "not-json.json").load()
    }
  }

  @Test("missing file is a catalog-level error")
  func missingFile() {
    #expect(throws: CatalogError.unreadable) {
      try FixtureLoader.client(fixture: "does-not-exist.json").load()
    }
  }

  @Test("shipped catalog.json decodes to exactly 24 recipes and 76 ingredients, no skips")
  func shippedCatalogCount() throws {
    let url = FixtureLoader.shippedCatalog
    let client = CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: url) })
    let result = try client.load()
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.recipes.count == 24)
    #expect(result.ingredients.count == 76)
  }

  @Test("live client finds catalog.json in the app bundle")
  func liveBundleCatalog() throws {
    let result = try CatalogClient.liveValue.load()
    #expect(result.recipes.count == 24)
    #expect(result.ingredients.count == 76)
  }

  @Test("an unknown category fails rather than coercing to other")
  func categoryIsStrict() {
    #expect(IngredientCategory(rawValue: "aperitivo") == nil)
    #expect(IngredientCategory.allCases.count == 8)
  }

  @Test("lines render [measure] [name] [preparation], each omitted when absent")
  func lineDisplay() {
    let bourbon = Ingredient(id: UUID(), name: "Bourbon", category: .spirit)
    let orange = Ingredient(id: UUID(), name: "Orange", category: .garnish)
    let sugar = Ingredient(id: UUID(), name: "Sugar", category: .syrup)
    let mint = Ingredient(id: UUID(), name: "Mint", category: .garnish)
    let all: IdentifiedArrayOf<Ingredient> = [bourbon, orange, sugar, mint]
    func text(_ ingredient: Ingredient, _ measure: String?, _ preparation: String?) -> String {
      RecipeIngredientLine(ingredientId: ingredient.id, measure: measure, preparation: preparation).displayText(in: all)
    }
    #expect(text(bourbon, "60 ml", nil) == "60 ml Bourbon")
    #expect(text(orange, nil, "peel") == "Orange peel")
    #expect(text(sugar, "1", "cube") == "1 Sugar cube")
    #expect(text(mint, "8", "leaves") == "8 Mint leaves")
  }

  /// SC-001's structure (T109), not its one-second figure: reaching the list reads the app
  /// bundle and does nothing else. The first two checks are type-level and so cannot rot; the
  /// third scans source, which is weaker and is labelled as such.
  @Test("the ingredient list is reached from the bundle: no network, no prompt, no migration")
  func firstPaintPathIsLocal() throws {
    // Synchronous and non-async: the type itself cannot await a network round trip.
    let load: @Sendable () throws -> CatalogLoadResult = CatalogClient.liveValue.load
    _ = load

    // The shipped file decodes through the same client with only a file read supplied.
    let url = FixtureLoader.shippedCatalog
    let result = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: url) }).load()
    #expect(!result.ingredients.isEmpty)

    // Source scan of the load path: bundle read, and none of the APIs that would add a network
    // call, a permission prompt or a store migration.
    let source = try String(
      contentsOf: FixtureLoader.repoRoot.appendingPathComponent(
        "ios/HomeBar/Sources/Catalog/CatalogClient.swift"
      ), encoding: .utf8
    )
    #expect(source.contains("Bundle.main.url(forResource: \"catalog\""))
    for forbidden in [
      "URLSession", "URLRequest", "NWConnection", "UNUserNotificationCenter",
      "requestAuthorization", "CLLocationManager", "AVCaptureDevice", "SwiftData",
      "ModelContainer", "migration"
    ] {
      #expect(!source.contains(forbidden), "catalog load path references \(forbidden)")
    }
  }
}

/// The shared load (specs/006-shared-catalog-load/contracts/shared-catalog.md, S1–S6).
struct SharedCatalogTests {
  /// Records every report, in call order, into one log.
  private func recording(_ log: LockIsolated<[String]>) -> DiagnosticsClient {
    DiagnosticsClient(
      recordSkip: { skip in log.withValue { $0.append("recipe \(skip.index)") } },
      recordIngredientSkip: { skip in log.withValue { $0.append("ingredient \(skip.index)") } },
      recordFailure: { reason in log.withValue { $0.append("failure \(reason)") } }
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
    #expect(log.value == ["failure not valid JSON", "returned", "returned"])
    #expect(reads.value == 1)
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
