import Foundation

/// Which recipe lines the match engine counts as required (`specs/004-match-tiers/spec.md`,
/// FR-006; `contracts/match-engine.md`).
///
/// When `garnishesOptional` is true, a line is optional exactly when its ingredient's category
/// is garnish and the line has no measure, so a missing orange peel does not stop a Negroni
/// being ready but a Mojito still needs its eight mint leaves. When false, every line is
/// required.
struct MatchPolicy: Equatable, Sendable {
  var garnishesOptional: Bool

  /// The shipped default: garnishes are optional (spec FR-006, decided 2026-12-18). To make
  /// garnishes required, flip this and `MatchPolicy.DEFAULT` in
  /// `android/app/src/main/kotlin/com/homebar/match/MatchPolicy.kt`. Nothing else needs to
  /// change; the shared fixture covers both settings.
  static let `default` = MatchPolicy(garnishesOptional: true)

  /// Whether `line`, whose ingredient has `category`, is optional. The only statement of the
  /// rule: the engine and the recipe detail both ask here, so a label cannot disagree with a match.
  func isOptional(_ line: RecipeIngredientLine, category: IngredientCategory?) -> Bool {
    garnishesOptional && category == .garnish && line.measure == nil
  }
}
