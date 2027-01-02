#if DEBUG
  import ComposableArchitecture
  import Foundation

  /// A scenario turned into the state layer's inputs (SCI-017, SCI-018): an initial `RootFeature.State`
  /// holding only input fields, the actions to send once that state has loaded, and the
  /// dependencies to run it under. Derived values (filtered
  /// rows, the narrowed banner, detail content) are never set here.
  struct LoadedScenario: Sendable {
    var scenario: Scenario
    var state: RootFeature.State
    var catalog: CatalogClient
    var pantry: PantryClient
    /// In memory, so a scenario never reads or writes the person's saved unit or favorites.
    var preferences: RecipePreferencesClient
    /// How many ids the scenario's pantry holds.
    var ownedIDs: Set<UUID>
    /// For `"filtersApplied": "afterLoad"`: the actions the controls would send, in order.
    var afterLoadActions: [IngredientsFeature.Action] = []
    /// For `filterSheet`: what opens the sheet, sent once the screen has settled.
    var sheetActions: [CatalogFeature.Action] = []

    /// `diagnostics` is taken here because the shared load captures it when it is built, so
    /// overriding `dependencies.diagnostics` afterwards would not reach the catalog's reports.
    func apply(to dependencies: inout DependencyValues, diagnostics: DiagnosticsClient) {
      dependencies.diagnostics = diagnostics
      dependencies.sharedCatalog = .loadingOnce(client: catalog, diagnostics: diagnostics)
      dependencies.pantry = pantry
      dependencies.recipePreferences = preferences
    }
  }

  enum ScenarioLoader {
    /// - Parameters:
    ///   - fixturesDirectory: `specs/contracts/fixtures`, for `{ "fixture": ... }` catalogs.
    ///   - bundled: the catalog the app ships.
    ///   - owner: the current owner the seeded pantry and preference records belong to.
    static func load(
      _ scenario: Scenario,
      in file: ScenarioFile,
      fixturesDirectory: URL,
      bundled: CatalogClient = .liveValue,
      owner: UUID
    ) async throws -> LoadedScenario {
      var state = RootFeature.State()
      state.destination = scenario.destination
      // Fixed, so that the Settings images don't go out of date with every release (SCI-017).
      state.settings.version = "1.0.0"
      state.catalog.pendingSelectionID = scenario.openRecipe
      state.catalog.pendingQuantity = scenario.quantity
      state.catalog.filter = scenario.recipeFilter.filter
      state.catalog.search = scenario.recipeFilter.search
      let afterLoadActions = applyFilters(of: scenario, to: &state)
      let catalog = try catalog(for: scenario, fixturesDirectory: fixturesDirectory, bundled: bundled)
      if case .pending = scenario.catalog.source {
        state.catalog.hasStartedLoading = true
        state.ingredients.hasStartedLoading = true
      }
      let owned = try ownedIDs(for: scenario, in: file)
      let pantry = PantryClient.inMemory(owner: owner)
      for id in owned { try await pantry.setOwned(id, true) }
      // Always in memory, even when the scenario names nothing to put in it.
      let preferences = RecipePreferencesClient.inMemory(owner: owner)
      for id in scenario.favorites { try await preferences.setFavorite(id, true) }
      if let unit = scenario.unit { try await preferences.setUnit(unit) }

      return LoadedScenario(
        scenario: scenario, state: state, catalog: catalog, pantry: pantry,
        preferences: preferences, ownedIDs: owned, afterLoadActions: afterLoadActions,
        sheetActions: sheetActions(of: scenario)
      )
    }

    private static func sheetActions(of scenario: Scenario) -> [CatalogFeature.Action] {
      guard let sheet = scenario.filterSheet else { return [] }
      return [.filtersOpened] + (sheet.query.isEmpty ? [] : [.ingredientQueryChanged(sheet.query)])
    }

    /// Puts `initially` filters into `state`; returns the actions for `afterLoad` ones.
    private static func applyFilters(
      of scenario: Scenario, to state: inout RootFeature.State
    ) -> [IngredientsFeature.Action] {
      guard let filters = scenario.filters else { return [] }
      switch scenario.filtersApplied {
      case .initially:
        state.ingredients.criteria = filters.criteria
        return []
      case .afterLoad:
        var actions: [IngredientsFeature.Action] = []
        if !filters.query.isEmpty { actions.append(.queryChanged(filters.query)) }
        actions += filters.categories.map { .categoryToggled($0) }
        if filters.ownedOnly { actions.append(.ownedOnlyChanged(true)) }
        return actions
      }
    }

    private static func catalog(
      for scenario: Scenario, fixturesDirectory: URL, bundled: CatalogClient
    ) throws -> CatalogClient {
      switch scenario.catalog.source {
      case .bundled:
        return bundled
      case .fixture(let name):
        let url = fixturesDirectory.appendingPathComponent(name)
        guard FileManager.default.fileExists(atPath: url.path) else {
          throw ScenarioError.unknownFixture(scenario: scenario.id, file: name)
        }
        return .decoding(loadCatalogData: { try Data(contentsOf: url) })
      case .pending:
        return neverReturning
      }
    }

    private static func ownedIDs(for scenario: Scenario, in file: ScenarioFile) throws -> Set<UUID> {
      guard let name = scenario.pantry else { return [] }
      guard let ids = file.pantries[name] else {
        throw ScenarioError.unknownPantry(scenario: scenario.id, name: name)
      }
      return Set(ids)
    }

    /// Stands in for a source that never completes. It is never called: a `pending` scenario starts
    /// both features with `hasStartedLoading` set, so `.onAppear` starts no load and the status
    /// stays `.loading`. `CatalogClient.load` is synchronous, so a load that really waited forever
    /// would block a thread for good (T003/T016 finding). If it is ever called it fails loudly
    /// instead of hanging.
    static let neverReturning = CatalogClient(load: { throw CancellationError() })

    /// SCI-021's failure rule: a reference the loaded catalog cannot satisfy fails with the
    /// scenario id instead of rendering a default screen. Call once the state has settled.
    static func verify(_ loaded: LoadedScenario, settled state: RootFeature.State) throws {
      let id = loaded.scenario.id
      guard case .loaded(let recipes) = state.catalog.status else { return }
      if let open = loaded.scenario.openRecipe, recipes[id: open] == nil {
        throw ScenarioError.unsatisfiable(
          scenario: id, reason: "openRecipe \(open) is not in the loaded catalog"
        )
      }
      if let favorite = loaded.scenario.favorites.first(where: { recipes[id: $0] == nil }) {
        throw ScenarioError.unsatisfiable(
          scenario: id, reason: "favorite \(favorite) is not in the loaded catalog"
        )
      }
      let known = Set(state.catalog.ingredients.map(\.id))
      let filter = loaded.scenario.recipeFilter
      if let liquor = filter.liquors.first(where: { name in !state.catalog.liquors.contains { $0.name == name } }) {
        throw ScenarioError.unsatisfiable(scenario: id, reason: "liquor '\(liquor)' is not in the loaded catalog")
      }
      if let ingredient = filter.ingredients.first(where: { !known.contains($0) }) {
        throw ScenarioError.unsatisfiable(
          scenario: id, reason: "filter ingredient \(ingredient) is not in the loaded catalog"
        )
      }
      let missing = loaded.ownedIDs.subtracting(known)
      if let first = missing.first {
        throw ScenarioError.unsatisfiable(
          scenario: id, reason: "owned ingredient \(first) is not in the loaded catalog"
        )
      }
    }
  }
#endif
