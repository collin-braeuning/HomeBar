import Foundation

/// Which recipe lines the match engine counts as required (`specs/003-match-tiers/spec.md`,
/// FR-006; `contracts/match-engine.md`).
///
/// When `garnishesOptional` is true, a line is optional exactly when its ingredient's category
/// is garnish and the line has no measure, so a missing orange peel does not stop a Negroni
/// being ready but a Mojito still needs its eight mint leaves. When false, every line is
/// required.
struct MatchPolicy: Equatable, Sendable {
  var garnishesOptional: Bool

  /// The shipped default. OPEN QUESTION (spec FR-006): whether a missing garnish should block a
  /// drink is not yet decided by the product owner. Flip this, and `MatchPolicy.DEFAULT` in
  /// `android/app/src/main/kotlin/com/homebar/match/MatchPolicy.kt`, to make garnishes
  /// required. Nothing else needs to change; the shared fixture covers both settings.
  static let `default` = MatchPolicy(garnishesOptional: true)
}
