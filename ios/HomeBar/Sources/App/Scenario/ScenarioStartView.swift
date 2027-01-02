#if DEBUG
  import ComposableArchitecture
  import SwiftUI

  /// The app started in a scenario by `-startScenario` (SCI-038): the loader's inputs in place of the
  /// stored pantry and preferences. Blank until the store is built. Any failure ends the app with
  /// the reason, never a default screen (SCI-021).
  struct ScenarioStartView: View {
    let request: Result<ScenarioRequest, ScenarioError>

    @State private var store: StoreOf<RootFeature>?
    @State private var appearance: ScenarioAppearance?

    var body: some View {
      // A ZStack, not a Group, so that the task is not restarted when the store arrives.
      ZStack {
        if let store {
          RootView(store: store)
        } else {
          Color(uiColor: .systemBackground).ignoresSafeArea()
        }
      }
      .preferredColorScheme(appearance.map { $0 == .dark ? .dark : .light })
      .task {
        do {
          try await start()
        } catch {
          fatalError("-startScenario: \(error)")
        }
      }
    }

    private func start() async throws {
      let request = try request.get()
      let file = try ScenarioFile.load(from: request.file)
      let loaded = try await ScenarioLoader.load(
        try file.scenario(id: request.id), in: file,
        fixturesDirectory: request.fixturesDirectory, owner: UUID()
      )
      let store = Store(initialState: loaded.state) {
        RootFeature()
      } withDependencies: {
        loaded.apply(to: &$0, diagnostics: .liveValue)
      }
      appearance = loaded.scenario.appearance
      self.store = store

      // A `pending` catalog stays loading, and has nothing to send onto it.
      if case .pending = loaded.scenario.catalog.source { return }
      // Only the screen on show loads itself, and `verify` needs the catalog at every destination.
      store.send(.catalog(.onAppear))
      try await settle(store, loaded)

      // As the render does: the sheet, then the after-load filters, each onto a settled screen.
      for action in loaded.sheetActions { store.send(.catalog(action)) }
      for action in loaded.afterLoadActions {
        store.send(.ingredients(action))
        try await settle(store, loaded)
      }
    }

    private func settle(_ store: StoreOf<RootFeature>, _ loaded: LoadedScenario) async throws {
      let deadline = ContinuousClock.now + .seconds(15)
      while store.state.catalog.status == .loading || !ScenarioLoader.isSettled(store.state, loaded) {
        guard ContinuousClock.now < deadline else {
          throw ScenarioError.unsatisfiable(
            scenario: loaded.scenario.id, reason: "state did not settle in 15s"
          )
        }
        try await Task.sleep(for: .milliseconds(50))
      }
      try ScenarioLoader.verify(loaded, settled: store.state)
      // Let the screen lay out and any navigation push land before more is sent.
      try await Task.sleep(for: .milliseconds(600))
    }
  }
#endif
