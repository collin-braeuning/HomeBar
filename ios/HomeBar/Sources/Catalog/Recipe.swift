import Foundation

/// One cocktail. See `specs/001-recipe-catalog-browsing/data-model.md`.
struct Recipe: Equatable, Identifiable, Sendable {
  let id: UUID
  let name: String
  /// One short phrase shown on the card.
  let descriptor: String
  /// Where the recipe comes from. `nil` means the recipe has none.
  let source: RecipeSource?
  let ingredients: [RecipeIngredientLine]
  /// Order is array order. May be empty: some drinks are built in the glass.
  let steps: [String]
  /// Inert in this slice; present so sync does not force a migration (FR-016).
  let updatedAt: Date
  let deletedAt: Date?
  /// `nil` means owned by the bundled catalog.
  let ownerId: UUID?
}

/// Where a recipe comes from (`specs/009-recipe-source/contracts/catalog-format-v4.md`).
struct RecipeSource: Equatable, Sendable {
  /// Shown as written. Never blank.
  let name: String
  /// Free text, e.g. a year. `nil` means none.
  let edition: String?
  /// A named group within the source. `nil` means none.
  let collection: String?
  /// Where to read it, always a contract *web address*. `nil` means none. Never changes the words.
  var url: URL?

  /// The line recipe detail shows (`specs/009-recipe-source/contracts/copy.md`).
  var displayText: String {
    "\(Copy.Source.label): \(name)"
      + (edition.map { " (\($0))" } ?? "")
      + (collection.map { " · \($0)" } ?? "")
  }

  /// The same line as VoiceOver reads it: no symbols.
  var spokenText: String {
    ([Copy.Source.label, name, edition, collection] as [String?])
      .compactMap { $0 }.joined(separator: ", ")
  }
}

/// One line of a recipe: which ingredient, how much, and in what form. Has no identity of
/// its own; it exists only within a recipe. It carries no name: the name comes from the
/// resolved catalog `Ingredient`, which is what makes FR-006 true by construction.
struct RecipeIngredientLine: Equatable, Sendable {
  let ingredientId: UUID
  /// How much, from 1 to 10000. `nil` for most garnishes and rinses. Must render as absent,
  /// never as a placeholder.
  let amount: Int?
  /// `nil` with an `amount` means a count (`8` mint leaves). Never set without one.
  let unit: LineUnit?
  /// `nil` when the ingredient goes in as itself (`peel`, `wheel`, `leaves`...).
  let preparation: String?
  /// Whether the drink can be made without this line. Stated per line by the catalog.
  let optional: Bool
}

/// The unit a line is written in (`specs/008-recipe-options/contracts/catalog-format-v3.md`).
enum LineUnit: String, Sendable {
  /// Raw values are the wire names.
  case milliliters = "ml"
  case dash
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
