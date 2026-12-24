import ComposableArchitecture
import Foundation

/// One saved thing that can have a write in flight: the unit, or one recipe's favorite. Each is
/// its own cancellation id, so writes to different things never cancel each other.
enum PreferenceWrite: Hashable, Sendable {
  case unit
  case favorite(Recipe.ID)
}

/// The saved unit and favorites (008): every change shows at once and is then written.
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
      // Never clears the selection: the detail is a screen of its own, and stays (research R7).
      state.favoritesOnly.toggle()
    case .preferencesWriteFinished(let write):
      state.finish(write)
    case .preferencesWriteFailed(let write):
      state.revert(write)
    default:
      break
    }
    return .none
  }

  private func choose(_ unit: DisplayUnit, in state: inout State) -> Effect<Action> {
    guard unit != state.unit else { return .none }
    state.unitBeforeWrite = state.unitBeforeWrite ?? state.unit
    state.unit = unit
    return save(.unit) { [recipePreferences] in try await recipePreferences.setUnit(unit) }
  }

  private func toggleFavorite(_ id: Recipe.ID, in state: inout State) -> Effect<Action> {
    guard case .loaded(let recipes) = state.status, recipes[id: id] != nil else { return .none }
    let favorite = !state.favorites.contains(id)
    state.favoriteBeforeWrite[id] = state.favoriteBeforeWrite[id] ?? !favorite
    state.show(id, asFavorite: favorite)
    return save(.favorite(id)) { [recipePreferences] in
      try await recipePreferences.setFavorite(id, favorite)
    }
  }

  /// Only the latest write of one thing stays in flight; a superseded one is cancelled, which is
  /// neither a failure to report nor a reason to revert.
  private func save(
    _ write: PreferenceWrite, _ operation: @escaping @Sendable () async throws -> Void
  ) -> Effect<Action> {
    .run { [diagnostics] send in
      do {
        try await operation()
        await send(.preferencesWriteFinished(write))
      } catch is CancellationError {
        return
      } catch {
        diagnostics.recordPreferencesFailure("write", String(describing: type(of: error)))
        await send(.preferencesWriteFailed(write))
      }
    }
    .cancellable(id: write, cancelInFlight: true)
  }
}

extension CatalogFeature.State {
  /// What the store holds. A recipe with a write in flight keeps what is shown for it.
  mutating func take(favorites saved: Set<Recipe.ID>) {
    var shown = saved
    for id in favoriteBeforeWrite.keys {
      favoriteBeforeWrite[id] = saved.contains(id)
      if favorites.contains(id) { shown.insert(id) } else { shown.remove(id) }
    }
    favorites = shown
  }

  mutating func take(unit saved: DisplayUnit?) {
    if unitBeforeWrite == nil {
      unit = saved ?? .milliliters
    } else {
      unitBeforeWrite = saved ?? .milliliters
    }
  }

  mutating func show(_ id: Recipe.ID, asFavorite favorite: Bool) {
    if favorite { favorites.insert(id) } else { favorites.remove(id) }
  }

  mutating func finish(_ write: PreferenceWrite) {
    switch write {
    case .unit: unitBeforeWrite = nil
    case .favorite(let id): favoriteBeforeWrite[id] = nil
    }
  }

  /// Puts back the one thing whose write failed.
  mutating func revert(_ write: PreferenceWrite) {
    switch write {
    case .unit: unit = unitBeforeWrite ?? unit
    case .favorite(let id):
      if let before = favoriteBeforeWrite[id] { show(id, asFavorite: before) }
    }
    finish(write)
  }
}
