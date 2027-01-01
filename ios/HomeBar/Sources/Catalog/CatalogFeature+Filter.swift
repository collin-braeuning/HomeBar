import ComposableArchitecture

/// What the list shows under the filters and the search. Derived on every read, never stored; the match itself is
/// computed over the whole catalog either way (REC-024; why: 008 research R7).
extension CatalogFeature.State {
  struct VisibleGroup: Equatable {
    var group: MatchGroup
    var results: [MatchResult]
  }

  /// The match's groups in order, narrowed by the filters and search, without the empty ones.
  func visibleGroups(of match: MatchOutcome) -> [VisibleGroup] {
    let listed = Set(listedRecipes.map(\.id))
    return MatchGroup.allCases.compactMap { group in
      let results = match.results(in: group).filter { listed.contains($0.recipeId) }
      return results.isEmpty ? nil : VisibleGroup(group: group, results: results)
    }
  }

  /// The loaded recipes the filters and search let through, in catalog order: the ungrouped list.
  var listedRecipes: [Recipe] { recipes(under: filter) }

  func recipes(under filter: RecipeFilter) -> [Recipe] {
    guard case .loaded(let recipes) = status else { return [] }
    let liquorOf = ingredients.liquorByID
    return recipes.filter {
      filter.lists($0, search: search, favorites: favorites, liquorOf: liquorOf)
    }
  }

  func isListed(_ id: Recipe.ID) -> Bool {
    guard case .loaded(let recipes) = status, let recipe = recipes[id: id] else { return false }
    return filter.lists(recipe, search: search, favorites: favorites, liquorOf: ingredients.liquorByID)
  }

  /// Why nothing is listed; `nil` while something is, or before the catalog is loaded.
  var nothingListed: NothingListed? {
    guard case .loaded(let recipes) = status, listedRecipes.isEmpty else { return nil }
    return NothingListed(filter: filter, recipes: recipes, favorites: favorites)
  }

  /// The count to announce, while a filter is on or the search has text that counts (REC-094).
  var narrowingText: String? {
    guard case .loaded(let recipes) = status,
      filter.isOn || !normalizeIngredientName(search).isEmpty
    else { return nil }
    return Copy.Filters.narrowing(visible: listedRecipes.count, total: recipes.count)
  }

  /// How many drinks the list will hold with the open sheet's choices: its "Show" number.
  var shownCount: Int? {
    sheet.map { recipes(under: $0.choices).count }
  }

  var offeredLiquors: [Liquor] {
    guard case .loaded(let recipes) = status else { return [] }
    return FilterOffer.liquors(recipes, ingredients: ingredients, liquors: liquors)
  }

  /// The ingredients the sheet shows: those offered that its search leaves.
  var offeredIngredients: [Ingredient] {
    guard case .loaded(let recipes) = status, let sheet else { return [] }
    return FilterOffer.ingredients(recipes, ingredients: ingredients).named(sheet.query)
  }
}
