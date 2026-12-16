/// What a successful catalog load produces: the recipes that passed validation, plus a
/// record of every entry that did not.
///
/// An empty `recipes` array with no skips is the *empty state*, not an error.
/// Catalog-level failures never produce a result; they throw `CatalogError`.
struct CatalogLoadResult: Equatable, Sendable {
  var recipes: [Recipe]
  var skips: [SkipRecord]
}

/// Catalog-level failures. Each maps to the error state (FR-007), which is distinct
/// from the empty state.
enum CatalogError: Error, Equatable, Sendable {
  /// The catalog file is missing or could not be read.
  case unreadable
  /// The data is not valid JSON.
  case notJSON
  /// Valid JSON, but not shaped like a catalog (no `schemaVersion` integer or no
  /// `recipes` array).
  case malformedCatalog
  /// A `schemaVersion` this build does not know (FR-017). `nil` if it was not an integer.
  case unsupportedSchemaVersion(Int?)
}
