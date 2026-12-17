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

    /// The loaded ingredient catalog, kept so recipe lines can resolve their canonical name
    /// (FR-006). Populated with `status`; empty while loading or failed.
    var ingredients: IdentifiedArrayOf<Ingredient> = []

    /// True once `.onAppear` has started this launch's one load. Deliberately not the same
    /// as `status == .loading`: that stays true for as long as the load is in flight, so a
    /// second `.onAppear` arriving before the first finished would pass a status check and
    /// start a second read, reporting every skip twice.
    var hasStartedLoading = false

    /// `nil` or the id of a recipe in `.loaded` (data-model.md, Selection). Not persisted.
    /// Writes go through the reducer, which refuses any id not in the loaded set. Views
    /// read `selectedRecipe`, which re-checks membership, so a stale id can never render.
    var selectedRecipeID: Recipe.ID?

    /// A recipe to open as soon as the catalog has loaded. Set only by the DEBUG
    /// `-startRecipe` launch argument (screenshot tooling); `nil` for a real user. Consumed
    /// by `.loadFinished`, which applies it only if the id is in the loaded set.
    var pendingSelectionID: Recipe.ID?

    /// The recipe at the top of the viewport. Held in state so a destination switch cannot
    /// lose it (FR-025).
    var scrolledID: Recipe.ID?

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
    case scrolled(Recipe.ID?)
  }

  @Dependency(\.catalog) var catalog
  @Dependency(\.diagnostics) var diagnostics

  var body: some ReducerOf<Self> {
    Reduce { state, action in
      switch action {
      case .onAppear:
        // onAppear fires again whenever the view returns, and can fire twice before the
        // first load finishes; only the first starts work, so skips are reported once per
        // launch rather than once per appearance.
        guard !state.hasStartedLoading else { return .none }
        state.hasStartedLoading = true
        return .run { [catalog, diagnostics] send in
          do {
            let result = try catalog.load()
            // The decoder returns skips as data; reporting them is this reducer's job.
            for skip in result.ingredientSkips { diagnostics.recordIngredientSkip(skip) }
            for skip in result.skips { diagnostics.recordSkip(skip) }
            await send(.loadFinished(.success(result)))
          } catch let error as CatalogError {
            // Reported before the state change, so the log never trails the UI.
            diagnostics.recordFailure(error.diagnosticReason)
            await send(.loadFinished(.failure(error)))
          } catch {
            diagnostics.recordFailure(CatalogError.unreadable.diagnosticReason)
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

      case .scrolled(let id):
        state.scrolledID = id
        return .none

      case .deselect:
        state.selectedRecipeID = nil
        return .none

      case .loadFinished(.success(let result)):
        state.selectedRecipeID = nil
        state.ingredients = IdentifiedArray(uniqueElements: result.ingredients)
        state.status =
          result.recipes.isEmpty ? .empty : .loaded(IdentifiedArray(uniqueElements: result.recipes))
        // Same invariant as `.select`: only a loaded recipe can be selected, so an unknown
        // pending id just leaves the list showing.
        if let id = state.pendingSelectionID, state.selectedRecipe?.id != id,
          case .loaded(let recipes) = state.status, recipes[id: id] != nil
        {
          state.selectedRecipeID = id
        }
        state.pendingSelectionID = nil
        return .none

      case .loadFinished(.failure(let error)):
        state.selectedRecipeID = nil
        state.pendingSelectionID = nil
        state.ingredients = []
        state.status = .failed(error)
        return .none
      }
    }
  }
}
