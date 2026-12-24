#if DEBUG
  import ComposableArchitecture
  import Foundation

  /// A scenario turned into the state layer's inputs (spec FR-004): an initial `RootFeature.State`
  /// holding only input fields, the actions to send once that state has loaded, and the
  /// dependencies to run it under. Derived values (filtered
  /// rows, the narrowed banner, detail content) are never set here.
  struct LoadedScenario: Sendable {
    var scenario: Scenario
    var state: RootFeature.State
    var catalog: CatalogClient
    var pantry: PantryClient
    /// How many ids the scenario's pantry holds.
    var ownedIDs: Set<UUID>
    /// For `"filtersApplied": "afterLoad"`: the actions the controls would send, in order.
    var afterLoadActions: [IngredientsFeature.Action] = []

    /// `diagnostics` is taken here because the shared load captures it when it is built, so
    /// overriding `dependencies.diagnostics` afterwards would not reach the catalog's reports.
    func apply(to dependencies: inout DependencyValues, diagnostics: DiagnosticsClient) {
      dependencies.diagnostics = diagnostics
      dependencies.sharedCatalog = .loadingOnce(client: catalog, diagnostics: diagnostics)
      dependencies.pantry = pantry
    }
  }

  enum ScenarioLoader {
    /// - Parameters:
    ///   - fixturesDirectory: `specs/contracts/fixtures`, for `{ "fixture": ... }` catalogs.
    ///   - bundled: the catalog the app ships.
    ///   - owner: the current owner the seeded pantry records belong to.
    static func load(
      _ scenario: Scenario, in file: ScenarioFile, fixturesDirectory: URL,
      bundled: CatalogClient = .liveValue, owner: UUID
    ) async throws -> LoadedScenario {
      var state = RootFeature.State()
      state.destination = scenario.destination
      state.catalog.pendingSelectionID = scenario.openRecipe
      var afterLoadActions: [IngredientsFeature.Action] = []
      if let filters = scenario.filters {
        switch scenario.filtersApplied {
        case .initially:
          state.ingredients.criteria = filters.criteria
        case .afterLoad:
          if !filters.query.isEmpty { afterLoadActions.append(.queryChanged(filters.query)) }
          afterLoadActions += filters.categories.map { .categoryToggled($0) }
          if filters.ownedOnly { afterLoadActions.append(.ownedOnlyChanged(true)) }
        }
      }

      let catalog: CatalogClient
      switch scenario.catalog.source {
      case .bundled:
        catalog = bundled
      case .fixture(let name):
        let url = fixturesDirectory.appendingPathComponent(name)
        guard FileManager.default.fileExists(atPath: url.path) else {
          throw ScenarioError.unknownFixture(scenario: scenario.id, file: name)
        }
        catalog = .decoding(loadCatalogData: { try Data(contentsOf: url) })
      case .pending:
        catalog = neverReturning
        state.catalog.hasStartedLoading = true
        state.ingredients.hasStartedLoading = true
      }

      var owned: Set<UUID> = []
      if let name = scenario.pantry {
        guard let ids = file.pantries[name] else {
          throw ScenarioError.unknownPantry(scenario: scenario.id, name: name)
        }
        owned = Set(ids)
      }
      let pantry = PantryClient.inMemory(owner: owner)
      for id in owned { try await pantry.setOwned(id, true) }

      return LoadedScenario(
        scenario: scenario, state: state, catalog: catalog, pantry: pantry, ownedIDs: owned,
        afterLoadActions: afterLoadActions
      )
    }

    /// Stands in for a source that never completes. It is never called: a `pending` scenario starts
    /// both features with `hasStartedLoading` set, so `.onAppear` starts no load and the status
    /// stays `.loading`. `CatalogClient.load` is synchronous, so a load that really waited forever
    /// would block a thread for good (T003/T016 finding). If it is ever called it fails loudly
    /// instead of hanging.
    static let neverReturning = CatalogClient(load: { throw CancellationError() })

    /// FR-004's failure rule: a reference the loaded catalog cannot satisfy fails with the
    /// scenario id instead of rendering a default screen. Call once the state has settled.
    static func verify(_ loaded: LoadedScenario, settled state: RootFeature.State) throws {
      let id = loaded.scenario.id
      guard case .loaded(let recipes) = state.catalog.status else { return }
      if let open = loaded.scenario.openRecipe, recipes[id: open] == nil {
        throw ScenarioError.unsatisfiable(
          scenario: id, reason: "openRecipe \(open) is not in the loaded catalog"
        )
      }
      let known = Set(state.catalog.ingredients.map(\.id))
      let missing = loaded.ownedIDs.subtracting(known)
      if let first = missing.first {
        throw ScenarioError.unsatisfiable(
          scenario: id, reason: "owned ingredient \(first) is not in the loaded catalog"
        )
      }
    }
  }
#endif
