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

/// What one unsettled line still needs: any one of these ingredient ids, in the line's order (MAT-009).
typealias Need = [UUID]

/// One recipe's match. `missing` and `optionalMissing` are needs in display order.
/// `unlockScore` is the number of non-ready recipes that buying for this recipe's needs would also
/// finish (itself included); it is reported for near-miss groups and is 0 otherwise.
struct MatchResult: Equatable, Sendable {
  let recipeId: UUID
  let tier: MatchTier
  let missing: [Need]
  let optionalMissing: [Need]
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

/// The match engine, implementing specs/areas/matching.md (MAT-001 to MAT-025)
/// (matchContractVersion 4). Pure: no I/O, no clock, no state. The shared fixture
/// `specs/contracts/fixtures/match/match-cases.json` is its executable specification.
enum MatchEngine {
  static let maxNextBottles = 3

  static func match(
    ingredients: [Ingredient],
    recipes: [Recipe],
    owned: Set<UUID>
  ) -> MatchOutcome {
    let catalog = IngredientLookup(ingredients)
    let alwaysOwned = ingredients.alwaysOwnedIds
    var evaluated = recipes.enumerated().map { index, recipe in
      evaluate(recipe, at: index, owned: owned, alwaysOwned: alwaysOwned, catalog: catalog)
    }
    score(&evaluated)

    let nearMissOrder = { (first: Evaluated, second: Evaluated) in
      precedes(first, second, catalog: catalog)
    }
    let ready = evaluated.filter { $0.missing.isEmpty }.map { result($0, reportScore: false) }
    let oneAway = evaluated.filter { $0.missing.count == 1 }.sorted(by: nearMissOrder)
      .map { result($0, reportScore: true) }
    let twoAway = evaluated.filter { $0.missing.count == 2 }.sorted(by: nearMissOrder)
      .map { result($0, reportScore: true) }
    let notYet = evaluated.filter { $0.missing.count >= 3 }.map { result($0, reportScore: false) }

    return MatchOutcome(
      ready: ready, oneAway: oneAway, twoAway: twoAway, notYet: notYet,
      nextBottles: nextBottles(from: evaluated, catalog: catalog)
    )
  }
}

extension MatchEngine {
  private struct Evaluated {
    let index: Int
    let recipe: Recipe
    let missing: [Need]
    let optionalMissing: [Need]
    var score = 0
  }

  /// Normalised ingredient names by id, and the orders built on them.
  private struct IngredientLookup {
    private let names: [UUID: String]

    init(_ ingredients: [Ingredient]) {
      names = Dictionary(
        ingredients.map { ($0.id, normalizeIngredientName($0.name)) },
        uniquingKeysWith: { first, _ in first }
      )
    }

    func name(_ id: UUID) -> String {
      names[id] ?? normalizeIngredientName(id.uuidString)
    }

    /// By normalised name, then id (MAT-012).
    func precedes(_ first: UUID, _ second: UUID) -> Bool {
      let (firstName, secondName) = (name(first), name(second))
      if firstName != secondName { return firstName < secondName }
      return first.uuidString.lowercased() < second.uuidString.lowercased()
    }

    /// Choice by choice; when one need runs out, the shorter is first.
    func precedes(_ first: Need, _ second: Need) -> Bool {
      first.lexicographicallyPrecedes(second, by: precedes)
    }
  }

  private static func evaluate(
    _ recipe: Recipe, at index: Int, owned: Set<UUID>, alwaysOwned: Set<UUID>, catalog: IngredientLookup
  ) -> Evaluated {
    func choices(_ line: RecipeIngredientLine) -> Need { line.choices.map(\.ingredientId) }
    /// The needs of the unsettled ones of `lines` (MAT-013): each set of choices once, shown in the
    /// order of its first line, and none that another is a proper subset of.
    func needs(_ lines: [RecipeIngredientLine]) -> [Need] {
      var seen: Set<Set<UUID>> = []
      let distinct = lines
        .filter { !MatchPolicy.isSettled($0, owned: owned, alwaysOwned: alwaysOwned) }.map(choices)
        .filter { seen.insert(Set($0)).inserted }
      return distinct
        .filter { need in !seen.contains { $0.isStrictSubset(of: need) } }
        .sorted(by: catalog.precedes)
    }

    let required = recipe.ingredients.filter { !MatchPolicy.isOptional($0) }
    let requiredChoices = required.map(choices)
    // Owning what settles a required line would settle these too (MAT-014).
    let optionalMissing = needs(recipe.ingredients.filter(MatchPolicy.isOptional)).filter { need in
      !requiredChoices.contains { Set(need).isSuperset(of: $0) }
    }
    return Evaluated(index: index, recipe: recipe, missing: needs(required), optionalMissing: optionalMissing)
  }

  /// Another recipe counts when each of its needs holds every choice of one of these (MAT-019). Only
  /// the near-miss groups report a score, so only they pay for one.
  private static func score(_ evaluated: inout [Evaluated]) {
    let missingLists = evaluated.filter { !$0.missing.isEmpty }.map { $0.missing.map(Set.init) }
    for index in evaluated.indices where (1...2).contains(evaluated[index].missing.count) {
      let mine = evaluated[index].missing.map(Set.init)
      evaluated[index].score =
        missingLists.filter { other in
          other.allSatisfy { theirs in mine.contains { $0.isSubset(of: theirs) } }
        }.count
    }
  }

  private static func result(_ evaluated: Evaluated, reportScore: Bool) -> MatchResult {
    let tier: MatchTier =
      switch evaluated.missing.count {
      case 0: .ready
      case 1: .missingOne
      default: .unavailable
      }
    return MatchResult(
      recipeId: evaluated.recipe.id, tier: tier, missing: evaluated.missing,
      optionalMissing: evaluated.optionalMissing, unlockScore: reportScore ? evaluated.score : 0
    )
  }

  private static func precedes(_ first: Evaluated, _ second: Evaluated, catalog: IngredientLookup) -> Bool {
    if first.score != second.score { return first.score > second.score }
    if first.missing.lexicographicallyPrecedes(second.missing, by: catalog.precedes) { return true }
    if second.missing.lexicographicallyPrecedes(first.missing, by: catalog.precedes) { return false }
    return first.index < second.index
  }

  /// MAT-022, MAT-023 and MAT-031, from the needs of every recipe that is not ready.
  private static func nextBottles(from evaluated: [Evaluated], catalog: IngredientLookup) -> [NextBottle] {
    let missingLists = evaluated.filter { !$0.missing.isEmpty }.map { $0.missing.map(Set.init) }
    // For each candidate, the recipes (by position) it brings closer, and those it alone would finish.
    var closer: [UUID: Int] = [:]
    var finishes: [UUID: Set<Int>] = [:]
    for (position, needs) in missingLists.enumerated() {
      // A need holds only unowned ids, so every id in one is a candidate.
      for id in needs.reduce(into: Set<UUID>(), { $0.formUnion($1) }) {
        closer[id, default: 0] += 1
        if needs.allSatisfy({ $0.contains(id) }) { finishes[id, default: []].insert(position) }
      }
    }
    let ranked = finishes
      .map { id, positions in
        NextBottle(ingredientId: id, readyUnlocks: positions.count, recipesCloser: closer[id, default: 0])
      }
      .sorted { first, second in
        if first.readyUnlocks != second.readyUnlocks { return first.readyUnlocks > second.readyUnlocks }
        if first.recipesCloser != second.recipesCloser { return first.recipesCloser > second.recipesCloser }
        return catalog.precedes(first.ingredientId, second.ingredientId)
      }
    var suggested: [NextBottle] = []
    for bottle in ranked where suggested.count < maxNextBottles {
      let mine = finishes[bottle.ingredientId, default: []]
      // Left out when one bottle already suggested finishes everything this one does.
      if !suggested.contains(where: { finishes[$0.ingredientId, default: []].isSuperset(of: mine) }) {
        suggested.append(bottle)
      }
    }
    return suggested
  }
}
