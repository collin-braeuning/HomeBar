import Foundation

/// One cocktail. See CAT-032 in specs/areas/catalog-format.md.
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
  /// Inert in this slice; present so sync does not force a migration (CAT-032).
  let updatedAt: Date
  let deletedAt: Date?
  /// `nil` means owned by the bundled catalog.
  let ownerId: UUID?
  /// How the drink is drawn (CAT-061).
  var look = Look.default
}

/// Where a recipe comes from (CAT-043 in specs/areas/catalog-format.md).
struct RecipeSource: Equatable, Sendable {
  /// Shown as written. Never blank.
  let name: String
  /// Free text, e.g. a year. `nil` means none.
  let edition: String?
  /// A named group within the source. `nil` means none.
  let collection: String?
  /// Where to read it, always a *web address* (CAT-044). `nil` means none. Never changes the words.
  var url: URL?

  /// The line recipe detail shows (REC-056; its format is in specs/areas/recipes.md, Copy).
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
/// resolved catalog `Ingredient`, which is what makes CAT-028 true by construction.
struct RecipeIngredientLine: Equatable, Sendable {
  let ingredientId: UUID
  /// How much, in quarters of the unit: the written `amount × 4`, from 1 to 40000. `nil` for most
  /// garnishes and rinses. Must render as absent, never as a placeholder.
  let amountQuarters: Int?
  /// `nil` with an amount means a count (`8` mint leaves). Which units take an amount is
  /// `LineUnit`'s to say.
  let unit: LineUnit?
  /// `nil` when the ingredient goes in as itself (`peel`, `wheel`, `leaves`...).
  let preparation: String?
  /// Whether the drink can be made without this line. Stated per line by the catalog.
  let optional: Bool
  /// The bottle the source had in mind for `ingredientId` (CAT-073).
  var brand: String?
  /// What the line accepts besides `ingredientId`, in order (CAT-072).
  var alternatives: [LineChoice] = []

  /// The line's own ingredient, then its alternatives (CAT-072).
  var choices: [LineChoice] {
    [LineChoice(ingredientId: ingredientId, brand: brand)] + alternatives
  }
}

/// One ingredient a line accepts, with its brand, if it names one.
struct LineChoice: Equatable, Sendable {
  let ingredientId: UUID
  var brand: String?
}

/// The unit a line is written in. The properties are the combination table of CAT-038
/// (specs/areas/catalog-format.md); the decoder and the formatter both ask here.
enum LineUnit: String, CaseIterable, Sendable {
  /// Raw values are the wire names.
  case milliliters = "ml"
  case dash
  case drop
  case barspoon
  case teaspoon
  case tablespoon
  case shot
  case splash
  case pinch
  case top
  case grams = "g"

  /// A line in this unit must say how much.
  var requiresAmount: Bool { !forbidsAmount }

  /// The drink leaves the amount to taste or to the glass, so the line must not give one.
  var forbidsAmount: Bool {
    switch self {
    case .splash, .pinch, .top: true
    case .milliliters, .dash, .drop, .barspoon, .teaspoon, .tablespoon, .shot, .grams: false
    }
  }

  /// The amount may have a fractional part: halves on a unit that converts, quarters otherwise.
  var allowsFraction: Bool {
    switch self {
    case .milliliters, .barspoon, .teaspoon, .tablespoon: true
    case .dash, .drop, .shot, .splash, .pinch, .top, .grams: false
    }
  }

  /// A volume, shown in ml, oz or parts as the person chose. Every other unit reads the same in all.
  var converts: Bool { self == .milliliters }
}

/// Not part of the wire format. Produced while decoding and returned alongside the
/// valid recipes, so a test can assert on it (CAT-016, SHL-039; why: 001 research R2).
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
