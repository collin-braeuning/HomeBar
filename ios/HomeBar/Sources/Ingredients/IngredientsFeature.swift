import ComposableArchitecture

@Reducer
struct IngredientsFeature {
  /// Same shape as `CatalogFeature.State.Status`: `.empty` and `.failed` share no payload, so
  /// a failure cannot be rendered as an empty catalog (FR-010).
  @ObservableState
  struct State: Equatable {
    enum Status: Equatable {
      case loading
      /// Always non-empty, ordered by normalised name ascending.
      case loaded(IdentifiedArrayOf<Ingredient>)
      case empty
      case failed(CatalogError)
    }

    var status: Status = .loading
    var hasStartedLoading = false
    /// The id at the top of the viewport. Held here, not in view state, so that a destination
    /// switch cannot lose it and FR-025 can be asserted against the store.
    var scrolledID: Ingredient.ID?
  }

  enum Action: Equatable {
    case onAppear
    case loadFinished(Result<[Ingredient], CatalogError>)
    case scrolled(Ingredient.ID?)
  }

  @Dependency(\.catalog) var catalog

  /// `contracts/filtering.md#ordering`: by normalised name, so `Crème de Cassis` precedes
  /// `Creme Fraiche`. Normalised names are unique, so there are no ties.
  static func ordered(_ ingredients: [Ingredient]) -> [Ingredient] {
    ingredients
      .map { (normalizeIngredientName($0.name), $0) }
      .sorted { $0.0 < $1.0 }
      .map(\.1)
  }

  var body: some ReducerOf<Self> {
    Reduce { state, action in
      switch action {
      case .onAppear:
        guard !state.hasStartedLoading else { return .none }
        state.hasStartedLoading = true
        // Skips are reported by `CatalogFeature`, which reads the same file. This slice
        // only reads the result, so nothing is logged twice.
        return .run { [catalog] send in
          do {
            await send(.loadFinished(.success(try catalog.load().ingredients)))
          } catch let error as CatalogError {
            await send(.loadFinished(.failure(error)))
          } catch {
            await send(.loadFinished(.failure(.unreadable)))
          }
        }

      case .loadFinished(.success(let ingredients)):
        state.scrolledID = nil
        state.status =
          ingredients.isEmpty
          ? .empty : .loaded(IdentifiedArray(uniqueElements: Self.ordered(ingredients)))
        return .none

      case .loadFinished(.failure(let error)):
        state.scrolledID = nil
        state.status = .failed(error)
        return .none

      case .scrolled(let id):
        state.scrolledID = id
        return .none
      }
    }
  }
}
