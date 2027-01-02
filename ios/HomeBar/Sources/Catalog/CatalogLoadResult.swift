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
  /// Valid JSON, but not shaped like a catalog (no whole-number `schemaVersion`, or no
  /// `ingredients` or `recipes` array).
  case malformedCatalog
  /// A whole-number `schemaVersion` this build does not know (CAT-006). One that is not a whole
  /// number is `malformedCatalog`.
  case unsupportedSchemaVersion(Int)
}

extension CatalogError {
  /// The cause, as the log and the report name it. Operator output, not UI copy:
  /// `CatalogErrorView` stays vague because a reader can do nothing with the distinction.
  var cause: String {
    switch self {
    case .unreadable: "unreadable"
    case .notJSON: "not-json"
    case .malformedCatalog: "malformed"
    case .unsupportedSchemaVersion: "unknown-version"
    }
  }

  var version: Int? {
    guard case .unsupportedSchemaVersion(let version) = self else { return nil }
    return version
  }
}
