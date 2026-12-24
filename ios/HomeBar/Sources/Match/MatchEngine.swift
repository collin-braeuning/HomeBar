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

  static func match(
    ingredients: [Ingredient],
    recipes: [Recipe],
    owned: Set<UUID>,
    policy: MatchPolicy = .default
  ) -> MatchOutcome {
    let catalog = IngredientLookup(ingredients)
    var evaluated = recipes.enumerated().map { index, recipe in
      evaluate(recipe, at: index, owned: owned, policy: policy, catalog: catalog)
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
      nextBottles: nextBottles(from: evaluated, owned: owned, catalog: catalog)
    )
  }
}

extension MatchEngine {
  private struct Evaluated {
    let index: Int
    let recipe: Recipe
    let required: Set<UUID>
    let missing: [UUID]
    let optionalMissing: [UUID]
    var score = 0
  }

  /// Ingredient categories and normalised names by id.
  private struct IngredientLookup {
    private let byId: [UUID: Ingredient]
    private let names: [UUID: String]

    init(_ ingredients: [Ingredient]) {
      byId = Dictionary(ingredients.map { ($0.id, $0) }, uniquingKeysWith: { first, _ in first })
      names = byId.mapValues { normalizeIngredientName($0.name) }
    }

    func category(_ id: UUID) -> IngredientCategory? {
      byId[id]?.category
    }

    func name(_ id: UUID) -> String {
      names[id] ?? normalizeIngredientName(id.uuidString)
    }

    /// By normalised name, then id.
    func precedes(_ first: UUID, _ second: UUID) -> Bool {
      let (firstName, secondName) = (name(first), name(second))
      if firstName != secondName { return firstName < secondName }
      return first.uuidString.lowercased() < second.uuidString.lowercased()
    }
  }

  private static func evaluate(
    _ recipe: Recipe, at index: Int, owned: Set<UUID>, policy: MatchPolicy, catalog: IngredientLookup
  ) -> Evaluated {
    func isOptional(_ line: RecipeIngredientLine) -> Bool {
      policy.isOptional(line, category: catalog.category(line.ingredientId))
    }
    // Acceptable ids for a line: exactly the line's own ingredient in this contract version.
    // A substitution feature widens this and nothing else (FR-016).
    func satisfied(_ line: RecipeIngredientLine) -> Bool {
      owned.contains(line.ingredientId)
    }
    /// Distinct ids of `lines`, in display order.
    func ordered(_ lines: [RecipeIngredientLine]) -> [UUID] {
      Set(lines.map(\.ingredientId)).sorted(by: catalog.precedes)
    }

    let required = Set(recipe.ingredients.filter { !isOptional($0) }.map(\.ingredientId))
    return Evaluated(
      index: index, recipe: recipe, required: required,
      missing: ordered(recipe.ingredients.filter { !isOptional($0) && !satisfied($0) }),
      optionalMissing: ordered(
        recipe.ingredients.filter { isOptional($0) && !satisfied($0) && !required.contains($0.ingredientId) }
      )
    )
  }

  /// Each non-ready recipe scores the non-ready recipes its missing ingredients would finish.
  private static func score(_ evaluated: inout [Evaluated]) {
    let missingSets = evaluated.map { Set($0.missing) }.filter { !$0.isEmpty }
    for index in evaluated.indices where !evaluated[index].missing.isEmpty {
      let mine = Set(evaluated[index].missing)
      evaluated[index].score = missingSets.filter { $0.isSubset(of: mine) }.count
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
    let (firstNames, secondNames) = (first.missing.map(catalog.name), second.missing.map(catalog.name))
    if firstNames != secondNames { return firstNames.lexicographicallyPrecedes(secondNames) }
    return first.index < second.index
  }

  private static func nextBottles(
    from evaluated: [Evaluated], owned: Set<UUID>, catalog: IngredientLookup
  ) -> [NextBottle] {
    let candidates = evaluated.reduce(into: Set<UUID>()) { $0.formUnion($1.required) }
      .subtracting(owned)
    let bottles =
      candidates
      .map { id in
        NextBottle(
          ingredientId: id,
          readyUnlocks: evaluated.filter { $0.missing == [id] }.count,
          recipesCloser: evaluated.filter { $0.missing.contains(id) }.count
        )
      }
      .filter { $0.readyUnlocks >= 1 }
      .sorted { first, second in
        if first.readyUnlocks != second.readyUnlocks { return first.readyUnlocks > second.readyUnlocks }
        if first.recipesCloser != second.recipesCloser { return first.recipesCloser > second.recipesCloser }
        return catalog.precedes(first.ingredientId, second.ingredientId)
      }
    return Array(bottles.prefix(maxNextBottles))
  }
}
