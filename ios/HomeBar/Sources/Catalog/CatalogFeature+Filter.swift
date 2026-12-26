import ComposableArchitecture

/// What the list shows under the favorites filter. Derived on every read, never stored; the match
/// itself is computed over the whole catalog either way (REC-024; why: 008 research R7).
extension CatalogFeature.State {
  struct VisibleGroup: Equatable {
    var group: MatchGroup
    var results: [MatchResult]
  }

  /// The match's groups in order, narrowed by the filter, without the empty ones.
  func visibleGroups(of match: MatchOutcome) -> [VisibleGroup] {
    MatchGroup.allCases.compactMap { group in
      let results = match.results(in: group).filter { isListed($0.recipeId) }
      return results.isEmpty ? nil : VisibleGroup(group: group, results: results)
    }
  }

  /// The loaded recipes the filter lets through, in catalog order: the ungrouped list.
  var listedRecipes: [Recipe] {
    guard case .loaded(let recipes) = status else { return [] }
    return recipes.filter { isListed($0.id) }
  }

  /// Counted over loaded recipes, so favorites of recipes the catalog lacks show the note too.
  var showsEmptyFavorites: Bool {
    guard favoritesOnly, case .loaded = status else { return false }
    return listedRecipes.isEmpty
  }

  private func isListed(_ id: Recipe.ID) -> Bool {
    !favoritesOnly || favorites.contains(id)
  }
}
