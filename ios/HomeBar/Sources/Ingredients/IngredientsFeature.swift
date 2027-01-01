import ComposableArchitecture
import Foundation

@Reducer
struct IngredientsFeature {
  /// Same shape as `CatalogFeature.State.Status`: `.empty` and `.failed` share no payload, so
  /// a failure cannot be rendered as an empty catalog (PAN-012).
  @ObservableState
  struct State: Equatable {
    var status: Status = .loading
    var hasStartedLoading = false
    /// The ingredient ids the person owns. Mirrors the pantry store; written optimistically on a
    /// toggle so the row responds at once (PAN-044), then confirmed by the store's own emission.
    var owned: Set<UUID> = []
    /// The ingredients everybody has. They are not listed, and a mark for one is no orphan (PAN-059).
    var alwaysOwned: Set<UUID> = []
    /// Search and filters. Survive width and posture changes by living here rather than in view
    /// state, and are never persisted (PAN-034).
    var criteria = FilterCriteria()

    /// Derived, never stored (Principle II): the catalog narrowed by every active criterion, in
    /// catalog order. `[]` unless the catalog is loaded.
    var visible: [Ingredient] {
      guard case .loaded(let all) = status else { return [] }
      return IngredientFilter.apply(all, criteria: criteria, owned: owned)
    }

    var total: Int {
      guard case .loaded(let all) = status else { return 0 }
      return all.count
    }

    var emptiness: Emptiness? {
      guard case .loaded(let all) = status, visible.isEmpty else { return nil }
      // Marks for ingredients the catalog lacks are never shown (PAN-049), so they do not make the
      // bar non-empty: an owned-only list of nothing but orphans is an empty bar.
      let ownsAnythingShown = owned.contains { all[id: $0] != nil }
      return criteria.ownedOnly && !ownsAnythingShown ? .barIsEmpty : .noMatches
    }
  }

  enum Action: Equatable {
    case onAppear
    case loadFinished(Result<[Ingredient], CatalogError>)
    case ownedChanged(Set<UUID>)
    /// A write failed and the store could not be read either: only this ingredient returns to
    /// what it was before the tap. Every other mark stays (PAN-063).
    case writeReverted(Ingredient.ID, wasOwned: Bool)
    /// The row's one interaction (PAN-007): flips ownership.
    case toggleOwned(Ingredient.ID)
    case queryChanged(String)
    case categoryToggled(IngredientCategory)
    case ownedOnlyChanged(Bool)
    case clearFilters
  }

  @Dependency(\.sharedCatalog) var sharedCatalog
  @Dependency(\.pantry) var pantry
  @Dependency(\.diagnostics) var diagnostics

  /// Keyed per ingredient so a second tap supersedes the first write instead of racing it.
  private struct WriteID: Hashable { let ingredient: UUID }

  /// PAN-003: by normalised name, so `Crème de Cassis` precedes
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
        let observePantry = Effect<Action>.run { [pantry] send in
          for await owned in pantry.observe() { await send(.ownedChanged(owned)) }
        }
        // Catalog problems are reported by the shared load, never by a screen (SHL-016). A read
        // that has already finished is applied here, so there is no loading frame.
        if let kept = sharedCatalog.current() {
          return .merge(observePantry, finishLoading(kept.map(\.ingredients), in: &state))
        }
        return .merge(
          .run { [sharedCatalog] send in
            await send(.loadFinished(await sharedCatalog.outcome().map(\.ingredients)))
          },
          observePantry
        )

      case .loadFinished(let outcome):
        return finishLoading(outcome, in: &state)

      case .ownedChanged(let owned):
        state.owned = owned
        return reportOrphans(in: state)

      case .writeReverted(let id, let wasOwned):
        if wasOwned { state.owned.insert(id) } else { state.owned.remove(id) }
        return .none

      case .toggleOwned(let id):
        let makeOwned = !state.owned.contains(id)
        if makeOwned { state.owned.insert(id) } else { state.owned.remove(id) }
        // Only the latest write per ingredient stays in flight, so two taps in one frame end on
        // the last action (PAN-046).
        return .run { [pantry, diagnostics] send in
          do {
            try await pantry.setOwned(id, makeOwned)
          } catch is CancellationError {
            return
          } catch {
            diagnostics.recordPantryFailure("write", String(describing: type(of: error)))
            // The write failed: show the store's state rather than a mark that is not there.
            // If the store cannot be read either, undo only this tap. Never substitute an
            // empty set, which would clear every other mark.
            if let stored = try? await pantry.owned() {
              await send(.ownedChanged(stored))
            } else {
              await send(.writeReverted(id, wasOwned: !makeOwned))
            }
          }
        }
        .cancellable(id: WriteID(ingredient: id), cancelInFlight: true)

      case .queryChanged(let query):
        state.criteria.query = query
        return .none

      case .categoryToggled(let category):
        if state.criteria.categories.contains(category) {
          state.criteria.categories.remove(category)
        } else {
          state.criteria.categories.insert(category)
        }
        return .none

      case .ownedOnlyChanged(let isOn):
        state.criteria.ownedOnly = isOn
        return .none

      case .clearFilters:
        state.criteria = FilterCriteria()
        return .none
      }
    }
  }

  /// Puts the catalog's ingredients on screen, whether they were awaited or already kept.
  private func finishLoading(
    _ outcome: Result<[Ingredient], CatalogError>, in state: inout State
  ) -> Effect<Action> {
    switch outcome {
    case .success(let all):
      // An ingredient everybody has is nothing to mark, so it is not listed, found or counted (PAN-001).
      let ingredients = all.filter { !$0.alwaysOwned }
      state.alwaysOwned = all.alwaysOwnedIds
      state.status =
        ingredients.isEmpty
        ? .empty : .loaded(IdentifiedArray(uniqueElements: Self.ordered(ingredients)))
      return reportOrphans(in: state)
    case .failure(let error):
      state.status = .failed(error)
      return .none
    }
  }

  /// PAN-049: a mark for an ingredient the catalog no longer has is never shown and never deleted,
  /// but is reported, redacted, on its own channel.
  private func reportOrphans(in state: State) -> Effect<Action> {
    guard case .loaded(let all) = state.status else { return .none }
    let orphans = state.owned.filter { all[id: $0] == nil && !state.alwaysOwned.contains($0) }.count
    guard orphans > 0 else { return .none }
    return .run { [diagnostics] _ in diagnostics.recordOrphanedPantry(orphans) }
  }
}

extension IngredientsFeature.State {
  enum Status: Equatable {
    case loading
    /// Always non-empty, ordered by normalised name ascending.
    case loaded(IdentifiedArrayOf<Ingredient>)
    case empty
    case failed(CatalogError)
  }
}

extension IngredientsFeature.State {
  /// PAN-016, PAN-017: which message a filter that hides everything gets. Distinct states.
  enum Emptiness: Equatable { case barIsEmpty, noMatches }
}
