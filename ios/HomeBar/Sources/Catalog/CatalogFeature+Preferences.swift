import ComposableArchitecture
import Foundation

/// One saved thing that can have a write of its own: the unit, or one recipe's favorite. Each is
/// its own cancellation id, so writes to different things never cancel each other.
enum PreferenceWrite: Hashable, Sendable {
  case unit
  case favorite(Recipe.ID)
}

/// The saved unit and favorites: every change shows at once and is then written (REC-063).
/// The store is on the device, so being offline is never a failed write.
extension CatalogFeature {
  func reducePreferences(into state: inout State, action: Action) -> Effect<Action> {
    switch action {
    case .observePreferences:
      return .run { [recipePreferences] send in
        for await saved in recipePreferences.observe() {
          await send(.preferencesChanged(favorites: saved.favorites, unit: saved.unit))
        }
      }
    case .preferencesChanged(let favorites, let unit):
      state.take(favorites: favorites)
      state.take(unit: unit)
    case .unitChosen(let unit):
      return choose(unit, in: &state)
    case .favoriteTapped(let id):
      return toggleFavorite(id, in: &state)
    case .favoritesFilterToggled:
      state.closingIfUnlisted { $0.favoritesOnly.toggle() }
    case .preferencesWriteFinished(let write):
      state.unsaved.remove(write)
    default:
      break
    }
    return .none
  }

  private func choose(_ unit: DisplayUnit, in state: inout State) -> Effect<Action> {
    guard unit != state.unit else { return .none }
    state.unit = unit
    return save(.unit, in: &state) { [recipePreferences] in try await recipePreferences.setUnit(unit) }
  }

  private func toggleFavorite(_ id: Recipe.ID, in state: inout State) -> Effect<Action> {
    guard case .loaded(let recipes) = state.status, recipes[id: id] != nil else { return .none }
    let favorite = !state.favorites.contains(id)
    state.closingIfUnlisted { $0.show(id, asFavorite: favorite) }
    return save(.favorite(id), in: &state) { [recipePreferences] in
      try await recipePreferences.setFavorite(id, favorite)
    }
  }

  /// Only the latest write of one thing stays in flight; a superseded one is cancelled, which is
  /// not a failure to report. A failed one stays in `unsaved`, so the choice stays on screen.
  private func save(
    _ write: PreferenceWrite,
    in state: inout State,
    _ operation: @escaping @Sendable () async throws -> Void
  ) -> Effect<Action> {
    state.unsaved.insert(write)
    return .run { [diagnostics] send in
      do {
        try await operation()
        await send(.preferencesWriteFinished(write))
      } catch is CancellationError {
        return
      } catch {
        diagnostics.recordPreferencesFailure("write", String(describing: type(of: error)))
      }
    }
    .cancellable(id: write, cancelInFlight: true)
  }
}

extension CatalogFeature.State {
  /// What the store holds, except for choices it does not have yet.
  mutating func take(favorites saved: Set<Recipe.ID>) {
    var shown = saved
    for case .favorite(let id) in unsaved {
      if favorites.contains(id) { shown.insert(id) } else { shown.remove(id) }
    }
    favorites = shown
  }

  mutating func take(unit saved: DisplayUnit?) {
    if !unsaved.contains(.unit) { unit = saved ?? .standard }
  }

  /// Runs a change the person made to the filter or a favorite. With two panes, a selected recipe
  /// that the change takes off the list closes. With one pane it is a screen of its own and stays
  /// (REC-026). A recipe that was already hidden stays too, and what the store emits never comes
  /// through here.
  mutating func closingIfUnlisted(_ change: (inout Self) -> Void) {
    let wasListed = selectedRecipeID.map(isListed) ?? false
    change(&self)
    if showsTwoPanes, wasListed, let id = selectedRecipeID, !isListed(id) { clearSelection() }
  }

  mutating func show(_ id: Recipe.ID, asFavorite favorite: Bool) {
    if favorite { favorites.insert(id) } else { favorites.remove(id) }
  }
}
