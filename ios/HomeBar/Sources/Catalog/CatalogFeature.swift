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

    /// `nil` or the id of a recipe in `.loaded` (data-model.md, Selection). Not persisted.
    /// Writes go through the reducer, which refuses any id not in the loaded set. Views
    /// read `selectedRecipe`, which re-checks membership, so a stale id can never render.
    var selectedRecipeID: Recipe.ID?

    /// The selected recipe, resolved against the loaded set. `nil` if nothing is selected
    /// or the catalog is not in `.loaded`.
    var selectedRecipe: Recipe? {
      guard case .loaded(let recipes) = status, let id = selectedRecipeID else { return nil }
      return recipes[id: id]
    }
  }

  enum Action: Equatable {
    case onAppear
    case loadFinished(Result<CatalogLoadResult, CatalogError>)
    case select(Recipe.ID)
    case deselect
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

      case .select(let id):
        // The invariant: only a recipe that loaded can be selected. A skipped recipe is
        // not in the loaded set, so selecting it (or anything unknown) is a no-op.
        guard case .loaded(let recipes) = state.status, recipes[id: id] != nil else {
          return .none
        }
        state.selectedRecipeID = id
        return .none

      case .deselect:
        state.selectedRecipeID = nil
        return .none

      case .loadFinished(.success(let result)):
        state.selectedRecipeID = nil
        state.status =
          result.recipes.isEmpty ? .empty : .loaded(IdentifiedArray(uniqueElements: result.recipes))
        return .none

      case .loadFinished(.failure(let error)):
        state.selectedRecipeID = nil
        state.status = .failed(error)
        return .none
      }
    }
  }
}
