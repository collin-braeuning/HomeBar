/// Which recipe lines can be left out (`specs/004-match-tiers/contracts/match-engine.md`).
///
/// Only the catalog's `optional` field says so: category, amount and unit never do. The match
/// engine and the recipe detail both ask here, so a label cannot disagree with a match.
enum MatchPolicy {
  static func isOptional(_ line: RecipeIngredientLine) -> Bool {
    line.optional
  }
}
