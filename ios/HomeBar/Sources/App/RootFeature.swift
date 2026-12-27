import ComposableArchitecture

/// Hosts both destinations' state side by side. Neither child state is ever reset by
/// switching, so the recipe selection survives it (SHL-004); `RootFeatureTests` asserts it.
/// Scroll position is view state that `TabView` keeps, not state here (SHL-005; why: 002 research R10).
@Reducer
struct RootFeature {
  enum Destination: Equatable, Sendable { case recipes, ingredients }

  @ObservableState
  struct State: Equatable {
    var destination: Destination = .recipes
    var catalog = CatalogFeature.State()
    var ingredients = IngredientsFeature.State()
  }

  enum Action: Equatable {
    case destinationSelected(Destination)
    case catalog(CatalogFeature.Action)
    case ingredients(IngredientsFeature.Action)
  }

  var body: some ReducerOf<Self> {
    Scope(state: \.catalog, action: \.catalog) { CatalogFeature() }
    Scope(state: \.ingredients, action: \.ingredients) { IngredientsFeature() }
    Reduce { state, action in
      switch action {
      case .destinationSelected(let destination):
        state.destination = destination
        return .none
      case .catalog, .ingredients:
        return .none
      }
    }
  }
}
