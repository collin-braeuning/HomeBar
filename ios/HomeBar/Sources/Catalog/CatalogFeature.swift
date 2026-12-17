import ComposableArchitecture

@Reducer
struct CatalogFeature {
  /// The four situations the list can be in. One enum, so an impossible combination
  /// (loading *and* failed, empty *and* a list of recipes) cannot be constructed.
  /// `.empty` and `.failed` are separate cases with no shared payload: a view that
  /// switches over `Status` cannot render a failure as an empty catalog (FR-007).
  @ObservableState
  struct State: Equatable {
    enum Status: Equatable {
      case loading
      /// Always non-empty; the reducer routes an empty result to `.empty`.
      case loaded(IdentifiedArrayOf<Recipe>)
      case empty
      case failed(CatalogError)
    }

    var status: Status = .loading
  }

  enum Action: Equatable {
    case onAppear
    case loadFinished(Result<CatalogLoadResult, CatalogError>)
  }

  @Dependency(\.catalog) var catalog
  @Dependency(\.diagnostics) var diagnostics

  var body: some ReducerOf<Self> {
    Reduce { state, action in
      switch action {
      case .onAppear:
        // onAppear fires again whenever the view returns; only the first load runs, so
        // skips are reported once per launch rather than once per appearance.
        guard state.status == .loading else { return .none }
        return .run { [catalog, diagnostics] send in
          do {
            let result = try catalog.load()
            // The decoder returns skips as data; reporting them is this reducer's job.
            for skip in result.skips { diagnostics.recordSkip(skip) }
            await send(.loadFinished(.success(result)))
          } catch let error as CatalogError {
            await send(.loadFinished(.failure(error)))
          } catch {
            await send(.loadFinished(.failure(.unreadable)))
          }
        }

      case .loadFinished(.success(let result)):
        state.status =
          result.recipes.isEmpty ? .empty : .loaded(IdentifiedArray(uniqueElements: result.recipes))
        return .none

      case .loadFinished(.failure(let error)):
        state.status = .failed(error)
        return .none
      }
    }
  }
}
