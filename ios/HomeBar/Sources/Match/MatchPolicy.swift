import Foundation

/// Which recipe lines can be left out (MAT-007, MAT-008 in specs/areas/matching.md), and which are
/// settled (MAT-005).
///
/// Only the catalog's `optional` field says so: category, amount and unit never do. The match
/// engine and the recipe detail both ask here, so a label cannot disagree with a match.
enum MatchPolicy {
  static func isOptional(_ line: RecipeIngredientLine) -> Bool {
    line.optional
  }

  /// Whether any of the line's choices is owned or always owned (MAT-032). `alwaysOwned` is the
  /// catalog's, and is never added to `owned`.
  static func isSettled(_ line: RecipeIngredientLine, owned: Set<UUID>, alwaysOwned: Set<UUID>) -> Bool {
    line.choices.contains { owned.contains($0.ingredientId) || alwaysOwned.contains($0.ingredientId) }
  }
}
