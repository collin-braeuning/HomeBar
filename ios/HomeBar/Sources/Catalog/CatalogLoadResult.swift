import Foundation

/// What a successful catalog load produces: the recipes that passed validation, plus a
/// record of every entry that did not.
///
/// An empty `recipes` array is the *empty state*, not an error, even when it is empty because
/// every recipe was skipped (`empty-ingredients.json`).
/// Catalog-level failures never produce a result; they throw `CatalogError`.
struct CatalogLoadResult: Equatable, Sendable {
  var recipes: [Recipe]
  var skips: [SkipRecord]
  var ingredients: [Ingredient]
  var ingredientSkips: [IngredientSkipRecord]
  /// Lines of loaded recipes that had alternatives ignored (CAT-075).
  var droppedAlternatives: [DroppedAlternatives] = []
  /// The kinds of spirit, in the catalog's order (CAT-076).
  var liquors: [Liquor] = []
}

/// A line of a recipe that loads with more alternatives than the limit. Nothing was skipped.
struct DroppedAlternatives: Equatable, Sendable {
  /// The recipe's position in the source array.
  let index: Int
  let recipeId: UUID
  /// `ingredients[<n>].alternatives`.
  let field: String
  /// How many the line had.
  let count: Int
}

/// Catalog-level failures (CAT-009). Each maps to the error state, which is distinct
/// from the empty state.
enum CatalogError: Error, Equatable, Sendable {
  /// The catalog file is missing or could not be read.
  case unreadable
  /// The data is not valid JSON.
  case notJSON
  /// Valid JSON, but not shaped like a catalog (no `schemaVersion` integer, or no
  /// `ingredients` or `recipes` array).
  case malformedCatalog
  /// A `schemaVersion` this build does not know (CAT-006). `nil` if it was not an integer.
  case unsupportedSchemaVersion(Int?)
}

extension CatalogError {
  /// Stable, deliberately non-localized text for the diagnostics log. This is operator
  /// output, not UI copy: it names the cause, where `CatalogErrorView` stays vague because
  /// a reader can do nothing with the distinction.
  var diagnosticReason: String {
    switch self {
    case .unreadable: "catalog file missing or unreadable"
    case .notJSON: "not valid JSON"
    case .malformedCatalog: "no schemaVersion integer, or no ingredients or recipes array"
    case .unsupportedSchemaVersion(let version):
      "unsupported schemaVersion \(version.map(String.init) ?? "(not an integer)")"
    }
  }
}
