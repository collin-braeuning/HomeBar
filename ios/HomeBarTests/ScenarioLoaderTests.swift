import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// Runs every scenario in `specs/contracts/screenshots/scenarios.json` through the loader and a
/// `TestStore`, asserting the state layer settles where the scenario says (005 FR-004, T011).
@MainActor
struct ScenarioLoaderTests {
  nonisolated static let contractURL = FixtureLoader.repoRoot.appendingPathComponent(
    "specs/contracts/screenshots/scenarios.json")
  nonisolated static let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000bb")!

  nonisolated static let file = try? ScenarioFile.load(from: contractURL)
  nonisolated static let scenarioIDs = (file?.scenarios ?? []).map(\.id)

  nonisolated static let shippedClient = CatalogClient.decoding(loadCatalogData: {
    try Data(contentsOf: FixtureLoader.shippedCatalog)
  })

  private enum Kind: Equatable { case loading, loaded, empty, failed }

  private static func kind(_ status: CatalogFeature.State.Status) -> Kind {
    switch status {
    case .loading: .loading
    case .loaded: .loaded
    case .empty: .empty
    case .failed: .failed
    }
  }

  private static func kind(_ status: IngredientsFeature.State.Status) -> Kind {
    switch status {
    case .loading: .loading
    case .loaded: .loaded
    case .empty: .empty
    case .failed: .failed
    }
  }

  /// What the catalog source should settle as, from the contract and `expectations.md`.
  private static func expectedKind(_ scenario: Scenario) throws -> Kind {
    switch scenario.catalog.source {
    case .bundled: return .loaded
    case .pending: return .loading
    case .fixture("empty-catalog.json"): return .empty
    case .fixture("not-json.json"): return .failed
    case .fixture(let name):
      Issue.record("no expected outcome known for fixture \(name); extend this table")
      return .loaded
    }
  }

  @Test("the contract loads and holds scenarios")
  func contractLoads() throws {
    let file = try ScenarioFile.load(from: Self.contractURL)
    #expect(!file.scenarios.isEmpty)
    #expect(Set(file.scenarios.map(\.id)).count == file.scenarios.count)
    #expect(file.sizes[.compact]?.horizontalSizeClass == .compact)
    #expect(file.sizes[.expanded]?.horizontalSizeClass == .regular)
  }

  @Test("a schema version other than 1 is refused")
  func refusesOtherVersion() {
    let json = #"{"schemaVersion":2,"sizes":{},"pantries":{},"scenarios":[]}"#
    #expect(throws: ScenarioError.unsupportedSchemaVersion(2)) {
      try JSONDecoder().decode(ScenarioFile.self, from: Data(json.utf8))
    }
  }

  @Test("an unknown key in a scenario is refused")
  func refusesUnknownKey() throws {
    let json = #"{"id":"recipe-list","screen":"recipe-list","destination":"recipes","ownedonly":true}"#
    #expect(throws: ScenarioError.self) {
      try JSONDecoder().decode(Scenario.self, from: Data(json.utf8))
    }
  }

  @Test("a scenario naming an unknown pantry fails with its id")
  func unknownPantryFails() async throws {
    let file = try #require(Self.file)
    var scenario = try file.scenario(id: "recipe-list")
    scenario.pantry = "nope"
    await #expect(throws: ScenarioError.unknownPantry(scenario: "recipe-list", name: "nope")) {
      try await ScenarioLoader.load(
        scenario, in: file, fixturesDirectory: FixtureLoader.fixturesDirectory,
        bundled: FixtureLoader.client(fixture: "valid-minimal.json"), owner: Self.owner)
    }
  }

  @Test("an owned id the catalog lacks fails with the scenario id")
  func orphanFails() async throws {
    let file = try #require(Self.file)
    var scenario = try file.scenario(id: "ingredient-list-marked")
    var file2 = file
    file2.pantries["home-shelf"] = [UUID()]
    scenario.pantry = "home-shelf"
    let loaded = try await ScenarioLoader.load(
      scenario, in: file2, fixturesDirectory: FixtureLoader.fixturesDirectory,
      bundled: FixtureLoader.client(fixture: "valid-minimal.json"), owner: Self.owner)
    var settled = loaded.state
    let result = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    settled.catalog.status = .loaded(IdentifiedArray(uniqueElements: result.recipes))
    settled.catalog.ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    #expect(throws: ScenarioError.self) {
      try ScenarioLoader.verify(loaded, settled: settled)
    }
  }

  @Test("every scenario settles where the contract puts it", arguments: scenarioIDs)
  func settles(id: String) async throws {
    let file = try #require(Self.file)
    let scenario = try file.scenario(id: id)
    let loaded = try await ScenarioLoader.load(
      scenario, in: file, fixturesDirectory: FixtureLoader.fixturesDirectory,
      bundled: Self.shippedClient,
      owner: Self.owner)

    #expect(loaded.state.destination == scenario.destination)
    #expect(loaded.state.catalog.pendingSelectionID == scenario.openRecipe)

    let store = TestStore(initialState: loaded.state) {
      RootFeature()
    } withDependencies: {
      loaded.apply(to: &$0)
      $0.diagnostics.recordSkip = { _ in }
      $0.diagnostics.recordIngredientSkip = { _ in }
      $0.diagnostics.recordFailure = { _ in }
      $0.diagnostics.recordOrphanedPantry = { _ in }
    }
    store.exhaustivity = .off

    let expected = try Self.expectedKind(scenario)
    await store.send(.catalog(.onAppear))
    await store.send(.ingredients(.onAppear))
    if expected != .loading {
      // Process what the effects have sent so far until both features and the pantry have
      // settled. Bounded, so a scenario that never settles fails the assertions below.
      for _ in 0..<100 {
        await store.skipReceivedActions(strict: false)
        let s = store.state
        if Self.kind(s.catalog.status) != .loading, Self.kind(s.ingredients.status) != .loading,
          s.ingredients.owned.count == loaded.ownedIDs.count
        {
          break
        }
        try await Task.sleep(for: .milliseconds(50))
      }
    }

    let state = store.state
    #expect(Self.kind(state.catalog.status) == expected)
    #expect(Self.kind(state.ingredients.status) == expected)
    #expect(state.destination == scenario.destination)
    if expected == .loaded { try ScenarioLoader.verify(loaded, settled: state) }

    // Owned count.
    #expect(state.ingredients.owned == (expected == .loading ? [] : loaded.ownedIDs))

    // Selected recipe.
    #expect(state.catalog.selectedRecipeID == (expected == .loaded ? scenario.openRecipe : nil))

    // Filtered row count, computed here from the shipped catalog without the app's filter.
    if expected == .loaded {
      let shipped = try CatalogDecoder.decode(Data(contentsOf: FixtureLoader.shippedCatalog))
      let criteria = scenario.filters
      let needle = (criteria?.query ?? "").lowercased()
      let rows = shipped.ingredients.filter { ingredient in
        (needle.isEmpty || ingredient.name.lowercased().contains(needle))
          && (criteria?.categories.isEmpty ?? true
            || criteria?.categories.contains(ingredient.category) == true)
          && (criteria?.ownedOnly != true || loaded.ownedIDs.contains(ingredient.id))
      }
      #expect(state.ingredients.visible.count == rows.count)
      #expect(state.ingredients.total == shipped.ingredients.count)

      // Issue #20: the emptiness message each scenario settles to (005 T042). The row count above
      // is the independent check for -search and -category: no message, and as many rows as the
      // shipped catalog's own filter leaves.
      switch id {
      case "ingredient-list-search-empty": #expect(state.ingredients.emptiness == .noMatches)
      case "ingredient-list-bar-empty": #expect(state.ingredients.emptiness == .barIsEmpty)
      default: #expect(state.ingredients.emptiness == nil)
      }
    } else {
      #expect(state.ingredients.visible.isEmpty)
    }
  }
}

