import Foundation

/// One cocktail. See `specs/001-recipe-catalog-browsing/data-model.md`.
struct Recipe: Equatable, Identifiable, Sendable {
  let id: UUID
  let name: String
  /// One short phrase shown on the card.
  let descriptor: String
  let ingredients: [RecipeIngredientLine]
  /// Order is array order. May be empty: some drinks are built in the glass.
  let steps: [String]
  /// Inert in this slice; present so sync does not force a migration (FR-016).
  let updatedAt: Date
  let deletedAt: Date?
  /// `nil` means owned by the bundled catalog.
  let ownerId: UUID?
}

/// One line of a recipe: which ingredient, how much, and in what form. Has no identity of
/// its own; it exists only within a recipe. It carries no name: the name comes from the
/// resolved catalog `Ingredient`, which is what makes FR-006 true by construction.
struct RecipeIngredientLine: Equatable, Sendable {
  let ingredientId: UUID
  /// `nil` for garnishes and rinses. Must render as absent, never as a placeholder.
  let measure: String?
  /// `nil` when the ingredient goes in as itself (`peel`, `wheel`, `leaves`...).
  let preparation: String?
}

/// Not part of the wire format. Produced while decoding and returned alongside the
/// valid recipes, so a test can assert on it (FR-020, research R2).
struct SkipRecord: Equatable, Sendable {
  /// Position in the source array. Always present, so an entry too corrupt to
  /// identify is still accounted for.
  let index: Int
  /// The id if it was readable; `nil` otherwise.
  let recipeId: UUID?
  /// Every field path that failed, sorted by code point (`sorted()`, never a locale collator).
  let field: [String]
  /// Human-readable cause, for diagnostics only. Never shown to a person.
  let reason: String
}
