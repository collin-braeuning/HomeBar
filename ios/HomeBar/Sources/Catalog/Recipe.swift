import Foundation

/// One cocktail. See `specs/001-recipe-catalog-browsing/data-model.md`.
struct Recipe: Equatable, Identifiable, Sendable {
  let id: UUID
  let name: String
  /// One short phrase shown on the card.
  let descriptor: String
  let ingredients: [IngredientEntry]
  /// Order is array order. May be empty: some drinks are built in the glass.
  let steps: [String]
  /// Inert in this slice; present so sync does not force a migration (FR-016).
  let updatedAt: Date
  let deletedAt: Date?
  /// `nil` means owned by the bundled catalog.
  let ownerId: UUID?
}

/// One line of a recipe. Has no identity of its own; it exists only within a recipe.
struct IngredientEntry: Equatable, Sendable {
  let name: String
  /// `nil` for garnishes and rinses. Must render as absent, never as a placeholder.
  let measure: String?
}

/// Not part of the wire format. Produced while decoding and returned alongside the
/// valid recipes, so a test can assert on it (FR-020, research R2).
struct SkipRecord: Equatable, Sendable {
  /// Position in the source array. Always present, so an entry too corrupt to
  /// identify is still accounted for.
  let index: Int
  /// The id if it was readable; `nil` otherwise.
  let recipeId: UUID?
  /// The top-level recipe field that failed validation.
  let field: String
  /// Human-readable cause, for diagnostics only. Never shown to a person.
  let reason: String
}
