package com.homebar.match

/**
 * Which recipe lines the match engine counts as required (`specs/003-match-tiers/spec.md`,
 * FR-006; `contracts/match-engine.md`).
 *
 * When [garnishesOptional] is true, a line is optional exactly when its ingredient's category is
 * garnish and the line has no measure, so a missing orange peel does not stop a Negroni being
 * ready but a Mojito still needs its eight mint leaves. When false, every line is required.
 */
data class MatchPolicy(val garnishesOptional: Boolean) {
  companion object {
    /**
     * The shipped default. OPEN QUESTION (spec FR-006): whether a missing garnish should block a
     * drink is not yet decided by the product owner. Flip this, and the matching constant in
     * `ios/HomeBar/Sources/Match/MatchPolicy.swift`, to make garnishes required. Nothing else
     * needs to change; the shared fixture covers both settings.
     */
    val DEFAULT = MatchPolicy(garnishesOptional = true)
  }
}
