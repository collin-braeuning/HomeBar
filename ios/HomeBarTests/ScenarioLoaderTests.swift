import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// Runs every scenario in `specs/contracts/screenshots/scenarios.json` through the loader and a
/// `TestStore`, asserting the state layer settles where the scenario says (SCI-017, SCI-022; T011).
@MainActor
struct ScenarioLoaderTests {
  nonisolated static let contractURL = FixtureLoader.repoRoot.appendingPathComponent(
    "specs/contracts/screenshots/scenarios.json"
  )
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

  /// What the catalog source should settle as, from SCI-011 and `expectations.md`.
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

  @Test("a schema version other than 8 is refused", arguments: [1, 2, 3, 4, 5, 6, 7, 9])
  func refusesOtherVersion(version: Int) {
    let json = #"{"schemaVersion":\#(version),"sizes":{},"pantries":{},"scenarios":[]}"#
    #expect(throws: ScenarioError.unsupportedSchemaVersion(version)) {
      try JSONDecoder().decode(ScenarioFile.self, from: Data(json.utf8))
    }
  }

  @Test("an unknown filtersApplied value is refused")
  func refusesUnknownFiltersApplied() {
    let json =
      #"{"id":"ingredient-list","screen":"ingredient-list","destination":"ingredients","filtersApplied":"later"}"#
    #expect(throws: DecodingError.self) {
      try JSONDecoder().decode(Scenario.self, from: Data(json.utf8))
    }
  }

  nonisolated static let afterLoadIDs = (file?.scenarios ?? [])
    .filter { $0.filtersApplied == .afterLoad }.map(\.id)

  /// SCI-022: applying filters after load ends in the state that giving them initially does.
  @Test("after-load filters match the same filters given initially", arguments: afterLoadIDs)
  func afterLoadMatchesInitially(id: String) async throws {
    let file = try #require(Self.file)
    let scenario = try file.scenario(id: id)
    let criteria = try #require(scenario.filters).criteria
    var twin = scenario
    twin.filtersApplied = .initially

    let after = try await Self.settledStore(scenario, in: file).state.ingredients
    let initial = try await Self.settledStore(twin, in: file).state.ingredients

    #expect(after.criteria == criteria)
    #expect(after.criteria == initial.criteria)
    #expect(after.visible.map(\.id) == initial.visible.map(\.id))
    #expect(after.visible.count == initial.visible.count)
    #expect(after.total == initial.total)
    #expect(after.emptiness == initial.emptiness)
    #expect(after.owned == initial.owned)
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
        bundled: FixtureLoader.client(fixture: "valid-minimal.json"), owner: Self.owner
      )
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
      bundled: FixtureLoader.client(fixture: "valid-minimal.json"), owner: Self.owner
    )
    var settled = loaded.state
    let result = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    settled.catalog.status = .loaded(IdentifiedArray(uniqueElements: result.recipes))
    settled.catalog.ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    #expect(throws: ScenarioError.self) {
      try ScenarioLoader.verify(loaded, settled: settled)
    }
  }

  /// Loads a scenario, runs both features until they settle, then sends its after-load actions.
  private static func settledStore(
    _ scenario: Scenario, in file: ScenarioFile
  ) async throws -> TestStoreOf<RootFeature> {
    let loaded = try await ScenarioLoader.load(
      scenario, in: file, fixturesDirectory: FixtureLoader.fixturesDirectory,
      bundled: shippedClient, owner: owner
    )

    #expect(loaded.state.destination == scenario.destination)
    #expect(loaded.state.settings.version == "1.0.0")
    #expect(loaded.state.catalog.pendingSelectionID == scenario.openRecipe)

    let store = TestStore(initialState: loaded.state) {
      RootFeature()
    } withDependencies: {
      loaded.apply(to: &$0, diagnostics: FixtureLoader.silentDiagnostics)
    }
    store.exhaustivity = .off

    let expected = try expectedKind(scenario)
    await store.send(.catalog(.onAppear))
    await store.send(.catalog(.observePantry))
    let preferences = await store.send(.catalog(.observePreferences))
    await store.send(.ingredients(.onAppear))
    if expected != .loading {
      // Process what the effects have sent so far until both features and the pantry have
      // settled. Bounded, so a scenario that never settles fails the caller'state assertions.
      for _ in 0..<100 {
        await store.skipReceivedActions(strict: false)
        let state = store.state
        let loadedBoth = kind(state.catalog.status) != .loading && kind(state.ingredients.status) != .loading
        let ownedArrived =
          state.catalog.owned == loaded.ownedIDs && state.ingredients.owned.count == loaded.ownedIDs.count
        let preferencesArrived =
          state.catalog.favorites == Set(scenario.favorites)
          && state.catalog.unit == scenario.unit ?? .standard
        if loadedBoth, ownedArrived, preferencesArrived {
          break
        }
        try await Task.sleep(for: .milliseconds(50))
      }
    }
    for action in loaded.afterLoadActions {
      await store.send(.ingredients(action))
    }
    for action in loaded.sheetActions {
      await store.send(.catalog(action))
    }
    // The preferences observation never ends by itself.
    await preferences.cancel()
    return store
  }

  @Test("every scenario settles where the contract puts it", arguments: scenarioIDs)
  func settles(id: String) async throws {
    let file = try #require(Self.file)
    let scenario = try file.scenario(id: id)
    let store = try await Self.settledStore(scenario, in: file)
    let expected = try Self.expectedKind(scenario)
    let owned = Set(scenario.pantry.flatMap { file.pantries[$0] } ?? [])

    let state = store.state
    #expect(Self.kind(state.catalog.status) == expected)
    #expect(Self.kind(state.ingredients.status) == expected)
    #expect(state.destination == scenario.destination)
    if expected == .loaded {
      let loaded = try await ScenarioLoader.load(
        scenario, in: file, fixturesDirectory: FixtureLoader.fixturesDirectory,
        bundled: Self.shippedClient, owner: Self.owner
      )
      try ScenarioLoader.verify(loaded, settled: state)
      // The recipe list is grouped by the same owned set (004).
      #expect(state.catalog.owned == owned)
      #expect(state.catalog.match != nil)
    }

    // Owned count.
    #expect(state.ingredients.owned == (expected == .loading ? [] : owned))

    // The saved unit and favorites, and the filters', search's and sheet's starting state.
    let started = scenario.recipeFilter
    #expect((state.catalog.filter, state.catalog.search) == (started.filter, started.search))
    #expect(state.catalog.sheet?.query == scenario.filterSheet?.query)
    if expected != .loading {
      #expect(state.catalog.favorites == Set(scenario.favorites))
      #expect(state.catalog.unit == scenario.unit ?? .standard)
    }

    // Selected recipe.
    #expect(state.catalog.selectedRecipeID == (expected == .loaded ? scenario.openRecipe : nil))
    #expect(state.catalog.quantity == (expected == .loaded ? scenario.quantity ?? 1 : 1))

    // Filtered row count, computed here from the shipped catalog without the app's filter.
    if expected == .loaded {
      let shipped = try CatalogDecoder.decode(Data(contentsOf: FixtureLoader.shippedCatalog))
      let criteria = scenario.filters
      let needle = (criteria?.query ?? "").lowercased()
      let listed = shipped.ingredients.filter { !$0.alwaysOwned }
      let rows = listed.filter { ingredient in
        (needle.isEmpty || ingredient.name.lowercased().contains(needle))
          && (criteria?.categories.isEmpty ?? true
            || criteria?.categories.contains(ingredient.category) == true)
          && (criteria?.ownedOnly != true || owned.contains(ingredient.id))
      }
      #expect(state.ingredients.visible.count == rows.count)
      #expect(state.ingredients.total == listed.count)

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

/// Version 5 (021): `appearance`.
extension ScenarioLoaderTests {
  @Test("appearance reads light and dark, and is light when absent")
  func decodesAppearance() throws {
    #expect(try decode("").appearance == .light)
    #expect(try decode(#","appearance":"light""#).appearance == .light)
    #expect(try decode(#","appearance":"dark""#).appearance == .dark)
  }

  @Test(
    "any other appearance is refused",
    arguments: [
      #","appearance":"Dark""#, #","appearance":"system""#, #","appearance":"""#,
      #","appearance":1"#, #","appearance":null"#
    ]
  )
  func refusesBadAppearance(keys: String) {
    #expect(throws: (any Error).self) { try decode(keys) }
  }
}

/// `favorites` and `unit` (008), and `recipeFilter` and `filterSheet` (015).
extension ScenarioLoaderTests {
  func decode(_ keys: String, destination: String = "recipes") throws -> Scenario {
    let json =
      #"{"id":"recipe-list","screen":"recipe-list","destination":"\#(destination)"\#(keys)}"#
    return try JSONDecoder().decode(Scenario.self, from: Data(json.utf8))
  }

  nonisolated static let first = "a120cb1f-fbef-5ba3-b501-b31bb9d74e35"

  @Test("the preference keys decode, and default to nothing")
  func decodesPreferenceKeys() throws {
    let none = try decode("")
    #expect(none.favorites.isEmpty)
    #expect(none.unit == nil)
    #expect(none.recipeFilter.filter == RecipeFilter())
    #expect(none.filterSheet == nil)

    let all = try decode(#","favorites":["\#(Self.first)"],"unit":"parts","recipeFilter":{"favoritesOnly":true}"#)
    #expect(all.favorites == [UUID(uuidString: Self.first)])
    #expect(all.unit == .parts)
    #expect(all.recipeFilter.favoritesOnly)
  }

  @Test(
    "a preference key with a duplicate, a wrong type or an unknown unit is refused",
    arguments: [
      #","favorites":["\#(first)","\#(first.uppercased())"]"#,
      #","favorites":"\#(first)""#,
      #","favorites":["negroni"]"#,
      #","favorites":null"#,
      #","unit":"cl""#,
      #","unit":1"#,
      #","unit":null"#,
      #","recipeFilter":{"favoritesOnly":"true"}"#,
      #","recipeFilter":{"favoritesOnly":null}"#,
      #","recipeFilter":{"liquors":"Gin"}"#,
      #","recipeFilter":{"spirits":[]}"#,
      #","recipeFilter":null"#,
      #","filterSheet":{"search":""}"#,
      #","filterSheet":null"#,
      #","favoritesOnly":true"#,
      #","filterSheet":{},"openRecipe":"\#(first)""#
    ]
  )
  func refusesBadPreferenceKey(keys: String) {
    #expect(throws: (any Error).self) { try decode(keys) }
  }

  @Test(
    "a preference key on the ingredients destination is refused",
    arguments: [#","favorites":[]"#, #","unit":"oz""#, #","recipeFilter":{}"#, #","filterSheet":{}"#]
  )
  func refusesPreferenceKeyOffRecipes(keys: String) {
    #expect(throws: ScenarioError.self) { try decode(keys, destination: "ingredients") }
  }

  /// Including those that name none: the device's saved preferences are never the ones read.
  @Test("every scenario's preferences store holds exactly its favorites and unit", arguments: scenarioIDs)
  func preferencesStore(id: String) async throws {
    let file = try #require(Self.file)
    let scenario = try file.scenario(id: id)
    let loaded = try await ScenarioLoader.load(
      scenario, in: file, fixturesDirectory: FixtureLoader.fixturesDirectory,
      bundled: Self.shippedClient, owner: Self.owner
    )
    #expect(try await loaded.preferences.favorites() == Set(scenario.favorites))
    #expect(try await loaded.preferences.unit() == scenario.unit)
    #expect(loaded.state.catalog.filter == scenario.recipeFilter.filter)

    var dependencies = DependencyValues()
    loaded.apply(to: &dependencies, diagnostics: FixtureLoader.silentDiagnostics)
    #expect(try await dependencies.recipePreferences.favorites() == Set(scenario.favorites))
  }

  @Test("a favorite the catalog lacks fails with the scenario id")
  func unknownFavoriteFails() async throws {
    let file = try #require(Self.file)
    var scenario = try file.scenario(id: "recipe-list")
    let orphan = UUID()
    scenario.favorites = [orphan]
    let loaded = try await ScenarioLoader.load(
      scenario, in: file, fixturesDirectory: FixtureLoader.fixturesDirectory,
      bundled: Self.shippedClient, owner: Self.owner
    )
    var settled = loaded.state
    let result = try Self.shippedClient.load()
    settled.catalog.status = .loaded(IdentifiedArray(uniqueElements: result.recipes))
    settled.catalog.ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    #expect(
      throws: ScenarioError.unsatisfiable(
        scenario: "recipe-list", reason: "favorite \(orphan) is not in the loaded catalog"
      )
    ) {
      try ScenarioLoader.verify(loaded, settled: settled)
    }
  }
}
