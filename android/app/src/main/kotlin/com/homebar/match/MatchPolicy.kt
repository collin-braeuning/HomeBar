package com.homebar.match

/**
 * Which recipe lines the match engine counts as required (`specs/004-match-tiers/spec.md`,
 * FR-006; `contracts/match-engine.md`).
 *
 * When [garnishesOptional] is true, a line is optional exactly when its ingredient's category is
 * garnish and the line has no measure, so a missing orange peel does not stop a Negroni being
 * ready but a Mojito still needs its eight mint leaves. When false, every line is required.
 */
data class MatchPolicy(val garnishesOptional: Boolean) {
  companion object {
    /**
     * The shipped default: garnishes are optional (spec FR-006, decided 2026-12-18). To make
     * garnishes required, flip this and the matching constant in
     * `ios/HomeBar/Sources/Match/MatchPolicy.swift`. Nothing else needs to change; the shared
     * fixture covers both settings.
     */
    val DEFAULT = MatchPolicy(garnishesOptional = true)
  }
}
