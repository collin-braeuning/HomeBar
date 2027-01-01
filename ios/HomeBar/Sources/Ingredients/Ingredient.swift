import Foundation

/// One thing that goes in a drink, named once for the whole app. Bundled and read-only.
struct Ingredient: Equatable, Identifiable, Sendable {
  /// Stable forever: a pantry record written today references it next year.
  let id: UUID
  /// The canonical display name, used everywhere the ingredient appears (CAT-028).
  let name: String
  let category: IngredientCategory
  /// Its color, based on the real thing's, as `0xRRGGBB` (CAT-071). Without one it is the default look's.
  var color: UInt32 = Look.default.color
  /// Whether everybody has it, so it is never missing and never listed to own (CAT-074).
  var alwaysOwned = false
  /// The name of its kind of spirit, one the catalog lists, or none (CAT-076).
  var liquor: String?
}

/// A kind of spirit, as the catalog lists them (CAT-076).
struct Liquor: Equatable, Sendable {
  let name: String
  /// `0xRRGGBB`.
  let color: UInt32
}

extension Sequence<Ingredient> {
  /// The ids of the ingredients everybody has (CAT-074).
  var alwaysOwnedIds: Set<UUID> { Set(filter(\.alwaysOwned).map(\.id)) }
}

/// Not part of the wire format. Produced while decoding and returned alongside the valid
/// ingredients, on a channel distinct from recipe skips (CAT-011).
struct IngredientSkipRecord: Equatable, Sendable {
  /// Position in the source array.
  let index: Int
  /// The id if it was readable; `nil` otherwise.
  let ingredientId: UUID?
  /// Every failing field (`id`, `name`, `category`, `ingredient`), sorted by code point.
  let field: [String]
  /// Human-readable cause, for diagnostics only.
  let reason: String
}
