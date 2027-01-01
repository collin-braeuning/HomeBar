import Foundation

// What the recipe list lists (REC-090, 015 FR-004 to FR-008). Pure, so both apps assert
// `recipe-filter-cases.json`, and the list, its count line, the "Show" number, "No matches" and
// REC-026 can't disagree.

/// The choices of the filter sheet. Never saved.
struct RecipeFilter: Equatable, Sendable {
  var favoritesOnly = false
  /// Liquors by name (CAT-076). A drink passes with any of them.
  var liquors: Set<String> = []
  /// A drink passes with all of them.
  var ingredients: Set<Ingredient.ID> = []

  /// How many filters are on: each liquor and ingredient, and one for Favorites.
  var count: Int { liquors.count + ingredients.count + (favoritesOnly ? 1 : 0) }
  var isOn: Bool { count > 0 }

  /// Whether the list shows `recipe`. `liquorOf` is each spirit's liquor.
  func lists(
    _ recipe: Recipe, search: String, favorites: Set<Recipe.ID>, liquorOf: [Ingredient.ID: String]
  ) -> Bool {
    let needle = normalizeIngredientName(search)
    if !needle.isEmpty, !normalizeIngredientName(recipe.name).contains(needle) { return false }
    if favoritesOnly, !favorites.contains(recipe.id) { return false }
    let uses = recipe.usedIngredients
    let hasLiquor = liquors.isEmpty || uses.contains { liquorOf[$0].map(liquors.contains) ?? false }
    return hasLiquor && uses.isSuperset(of: ingredients)
  }
}

/// Why the list lists nothing (REC-025, 015 FR-017).
enum NothingListed: Equatable, Sendable {
  case noFavorites
  case noMatches

  init(filter: RecipeFilter, recipes: some Sequence<Recipe>, favorites: Set<Recipe.ID>) {
    let hasNone = !recipes.contains { favorites.contains($0.id) }
    self = filter.favoritesOnly && hasNone ? .noFavorites : .noMatches
  }
}

extension Recipe {
  /// Every choice of every line, optional or not.
  var usedIngredients: Set<Ingredient.ID> {
    Set(ingredients.flatMap { $0.choices.map(\.ingredientId) })
  }
}

extension Sequence<Ingredient> {
  var liquorByID: [Ingredient.ID: String] {
    Dictionary(compactMap { item in item.liquor.map { (item.id, $0) } }) { first, _ in first }
  }

  /// The sheet's own search, by name (015 FR-013).
  func named(_ query: String) -> [Ingredient] {
    let needle = normalizeIngredientName(query)
    guard !needle.isEmpty else { return Array(self) }
    return filter { normalizeIngredientName($0.name).contains(needle) }
  }
}

/// What the sheet offers (015 FR-003, FR-012).
enum FilterOffer {
  /// The liquors of the ingredients that `recipes` use, by name.
  static func liquors(
    _ recipes: some Sequence<Recipe>, ingredients: some Sequence<Ingredient>, liquors: [Liquor]
  ) -> [Liquor] {
    let used = recipes.reduce(into: Set<Ingredient.ID>()) { $0.formUnion($1.usedIngredients) }
    let names = Set(ingredients.filter { used.contains($0.id) }.compactMap(\.liquor))
    return liquors.filter { names.contains($0.name) }
      .sorted { normalizeIngredientName($0.name) < normalizeIngredientName($1.name) }
  }

  /// The ingredients that `recipes` use, without the always owned ones, by name.
  static func ingredients(
    _ recipes: some Sequence<Recipe>, ingredients: some Sequence<Ingredient>
  ) -> [Ingredient] {
    let used = recipes.reduce(into: Set<Ingredient.ID>()) { $0.formUnion($1.usedIngredients) }
    return IngredientsFeature.ordered(ingredients.filter { used.contains($0.id) && !$0.alwaysOwned })
  }
}
