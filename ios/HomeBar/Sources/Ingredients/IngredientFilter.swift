import Foundation

/// The transient filter state (PAN-020, PAN-034): never persisted, reset on launch. `query` is stored as
/// typed; normalisation happens at comparison time so the field always mirrors the text box.
struct FilterCriteria: Equatable, Sendable {
  var query = ""
  /// Empty means no restriction, not "no categories match".
  var categories: Set<IngredientCategory> = []
  var ownedOnly = false

  /// Whether anything narrows the list. A query that normalises to nothing does not.
  var isActive: Bool {
    !normalizeIngredientName(query).isEmpty || !categories.isEmpty || ownedOnly
  }
}

/// PAN-025 to PAN-028: substring containment on normalised names, category membership,
/// ownership, composed as a conjunction. Input order is preserved: filtering removes entries and
/// never reorders what remains.
enum IngredientFilter {
  static func apply(
    _ ingredients: some Sequence<Ingredient>, criteria: FilterCriteria, owned: Set<UUID>
  ) -> [Ingredient] {
    let needle = normalizeIngredientName(criteria.query)
    return ingredients.filter { ingredient in
      (needle.isEmpty || normalizeIngredientName(ingredient.name).contains(needle))
        && (criteria.categories.isEmpty || criteria.categories.contains(ingredient.category))
        && (!criteria.ownedOnly || owned.contains(ingredient.id))
    }
  }
}
