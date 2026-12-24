import Foundation

/// The constitution's three tiers, and only these (constitution, Matching semantics).
enum MatchTier: Equatable, Sendable {
  case ready, missingOne, unavailable
}

/// Presentation groups, in display order. `twoAway` and `notYet` both hold `.unavailable`
/// results, split by how many ingredients are missing; they are not tiers.
enum MatchGroup: CaseIterable, Equatable, Sendable {
  case ready, oneAway, twoAway, notYet
}

/// One recipe's match. `missing` and `optionalMissing` are ingredient ids in display order.
/// `unlockScore` is the number of non-ready recipes this recipe's missing ingredients would
/// finish (itself included); it is reported for near-miss groups and is 0 otherwise.
struct MatchResult: Equatable, Sendable {
  let recipeId: UUID
  let tier: MatchTier
  let missing: [UUID]
  let optionalMissing: [UUID]
  let unlockScore: Int
}

/// An unowned ingredient that would finish `readyUnlocks` recipes and appears in
/// `recipesCloser`.
struct NextBottle: Equatable, Sendable {
  let ingredientId: UUID
  let readyUnlocks: Int
  let recipesCloser: Int
}

/// Every decoded recipe in exactly one group, each group already ordered. Callers must not
/// re-sort.
struct MatchOutcome: Equatable, Sendable {
  let ready: [MatchResult]
  let oneAway: [MatchResult]
  let twoAway: [MatchResult]
  let notYet: [MatchResult]
  let nextBottles: [NextBottle]

  func results(in group: MatchGroup) -> [MatchResult] {
    switch group {
    case .ready: ready
    case .oneAway: oneAway
    case .twoAway: twoAway
    case .notYet: notYet
    }
  }
}

/// The match engine, implementing `specs/004-match-tiers/contracts/match-engine.md`
/// (matchContractVersion 1). Pure: no I/O, no clock, no state. The shared fixture
/// `specs/contracts/fixtures/match/match-cases.json` is its executable specification.
enum MatchEngine {
  static let maxNextBottles = 3

  // One pass over the recipes, kept whole so it reads against the contract step by step.
  // swiftlint:disable:next function_body_length
  static func match(
    ingredients: [Ingredient],
    recipes: [Recipe],
    owned: Set<UUID>,
    policy: MatchPolicy = .default
  ) -> MatchOutcome {
    let byId = Dictionary(ingredients.map { ($0.id, $0) }, uniquingKeysWith: { first, _ in first })
    var normalized: [UUID: String] = [:]
    func norm(_ id: UUID) -> String {
      if let cached = normalized[id] { return cached }
      let value = normalizeIngredientName(byId[id]?.name ?? id.uuidString)
      normalized[id] = value
      return value
    }
    func nameOrdered(_ ids: [UUID]) -> [UUID] {
      ids.sorted { a, b in
        let (na, nb) = (norm(a), norm(b))
        if na != nb { return na < nb }
        return a.uuidString.lowercased() < b.uuidString.lowercased()
      }
    }
    func isOptional(_ line: RecipeIngredientLine) -> Bool {
      policy.isOptional(line, category: byId[line.ingredientId]?.category)
    }
    // Acceptable ids for a line: exactly the line's own ingredient in this contract version.
    // A substitution feature widens this and nothing else (FR-016).
    func satisfied(_ line: RecipeIngredientLine) -> Bool {
      owned.contains(line.ingredientId)
    }
    func distinct(_ ids: [UUID]) -> [UUID] {
      var seen = Set<UUID>()
      return ids.filter { seen.insert($0).inserted }
    }

    struct Evaluated {
      let index: Int
      let recipe: Recipe
      let required: Set<UUID>
      let missing: [UUID]
      let optionalMissing: [UUID]
      var score = 0
    }

    var evaluated: [Evaluated] = recipes.enumerated().map { index, recipe in
      let required = Set(recipe.ingredients.filter { !isOptional($0) }.map(\.ingredientId))
      let missing = nameOrdered(
        distinct(
          recipe.ingredients.filter { !isOptional($0) && !satisfied($0) }.map(\.ingredientId)
        )
      )
      let optionalMissing = nameOrdered(
        distinct(
          recipe.ingredients
            .filter { isOptional($0) && !satisfied($0) && !required.contains($0.ingredientId) }
            .map(\.ingredientId)
        )
      )
      return Evaluated(
        index: index, recipe: recipe, required: required, missing: missing,
        optionalMissing: optionalMissing
      )
    }

    let missingSets = evaluated.map { Set($0.missing) }.filter { !$0.isEmpty }
    for i in evaluated.indices where !evaluated[i].missing.isEmpty {
      let mine = Set(evaluated[i].missing)
      evaluated[i].score = missingSets.filter { $0.isSubset(of: mine) }.count
    }

    func result(_ e: Evaluated, reportScore: Bool) -> MatchResult {
      let tier: MatchTier =
        switch e.missing.count {
        case 0: .ready
        case 1: .missingOne
        default: .unavailable
        }
      return MatchResult(
        recipeId: e.recipe.id, tier: tier, missing: e.missing,
        optionalMissing: e.optionalMissing, unlockScore: reportScore ? e.score : 0
      )
    }
    func nearMissOrder(_ a: Evaluated, _ b: Evaluated) -> Bool {
      if a.score != b.score { return a.score > b.score }
      let (an, bn) = (a.missing.map { norm($0) }, b.missing.map { norm($0) })
      if an != bn { return an.lexicographicallyPrecedes(bn) }
      return a.index < b.index
    }

    let ready = evaluated.filter { $0.missing.isEmpty }.map { result($0, reportScore: false) }
    let oneAway = evaluated.filter { $0.missing.count == 1 }.sorted(by: nearMissOrder)
      .map { result($0, reportScore: true) }
    let twoAway = evaluated.filter { $0.missing.count == 2 }.sorted(by: nearMissOrder)
      .map { result($0, reportScore: true) }
    let notYet = evaluated.filter { $0.missing.count >= 3 }.map { result($0, reportScore: false) }

    let candidates = evaluated.reduce(into: Set<UUID>()) { $0.formUnion($1.required) }
      .subtracting(owned)
    let nextBottles =
      candidates
      .map { id in
        NextBottle(
          ingredientId: id,
          readyUnlocks: evaluated.filter { $0.missing == [id] }.count,
          recipesCloser: evaluated.filter { $0.missing.contains(id) }.count
        )
      }
      .filter { $0.readyUnlocks >= 1 }
      .sorted { a, b in
        if a.readyUnlocks != b.readyUnlocks { return a.readyUnlocks > b.readyUnlocks }
        if a.recipesCloser != b.recipesCloser { return a.recipesCloser > b.recipesCloser }
        let (na, nb) = (norm(a.ingredientId), norm(b.ingredientId))
        if na != nb { return na < nb }
        return a.ingredientId.uuidString.lowercased() < b.ingredientId.uuidString.lowercased()
      }
      .prefix(maxNextBottles)

    return MatchOutcome(
      ready: ready, oneAway: oneAway, twoAway: twoAway, notYet: notYet,
      nextBottles: Array(nextBottles)
    )
  }
}
