import Foundation
import Testing

@testable import HomeBar

/// Runs every case of the shared match fixture (constitution Principle V). One test per case
/// id, named with the id, so `scripts/verify-match-coverage.py` and the test report both show
/// it. The fixture is read from `specs/` directly; there is no copy to drift.
struct MatchEngineTests {
  @Test("empty-pantry")
  func emptyPantry() throws { try assertCase("empty-pantry") }

  @Test("all-owned")
  func allOwned() throws { try assertCase("all-owned") }

  @Test("optional-garnish-does-not-block")
  func optionalGarnishDoesNotBlock() throws { try assertCase("optional-garnish-does-not-block") }

  @Test("garnish-category-required-line")
  func garnishCategoryRequiredLine() throws { try assertCase("garnish-category-required-line") }

  @Test("one-away-ordered-by-unlock-score")
  func oneAwayOrderedByUnlockScore() throws { try assertCase("one-away-ordered-by-unlock-score") }

  @Test("one-away-tie-broken-by-missing-name")
  func oneAwayTieBrokenByMissingName() throws { try assertCase("one-away-tie-broken-by-missing-name") }

  @Test("duplicate-line-counts-once")
  func duplicateLineCountsOnce() throws { try assertCase("duplicate-line-counts-once") }

  @Test("owned-ids-compare-case-insensitively")
  func ownedIdsCompareCaseInsensitively() throws { try assertCase("owned-ids-compare-case-insensitively") }

  @Test("unknown-and-unreferenced-owned-ids-ignored")
  func unknownAndUnreferencedOwnedIdsIgnored() throws { try assertCase("unknown-and-unreferenced-owned-ids-ignored") }

  @Test("next-bottles-capped-at-three")
  func nextBottlesCappedAtThree() throws { try assertCase("next-bottles-capped-at-three") }

  @Test("every-required-owned-no-garnish")
  func everyRequiredOwnedNoGarnish() throws { try assertCase("every-required-owned-no-garnish") }

  @Test("strict-policy-garnish-blocks")
  func strictPolicyGarnishBlocks() throws { try assertCase("strict-policy-garnish-blocks") }

  @Test("strict-policy-every-required-owned-no-garnish")
  func strictPolicyEveryRequiredOwnedNoGarnish() throws {
    try assertCase("strict-policy-every-required-owned-no-garnish")
  }

  @Test("shipped default treats unmeasured garnishes as optional")
  func shippedDefault() {
    // Guards the garnish decision (FR-006, 2026-12-18). Changing the default is a product
    // decision: update this assertion together with MatchPolicy.default and the Android constant.
    #expect(MatchPolicy.default == MatchPolicy(garnishesOptional: true))
  }

  // MARK: - Harness

  private struct Fixture {
    let ingredients: [Ingredient]
    let recipes: [Recipe]
    let cases: [[String: Any]]
  }

  private static let groupKeys: [(String, MatchGroup)] = [
    ("ready", .ready), ("oneAway", .oneAway), ("twoAway", .twoAway), ("notYet", .notYet)
  ]

  private func loadFixture() throws -> Fixture {
    let url = FixtureLoader.fixturesDirectory.appendingPathComponent("match/match-cases.json")
    let root = try #require(
      try JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any]
    )
    let catalog = try #require(root["catalog"] as? [String: Any])
    let ingredients = try #require(catalog["ingredients"] as? [[String: Any]]).map { object in
      Ingredient(
        id: UUID(uuidString: object["id"] as? String ?? "")!,
        name: object["name"] as? String ?? "",
        category: IngredientCategory(rawValue: object["category"] as? String ?? "")!
      )
    }
    let recipes = try #require(catalog["recipes"] as? [[String: Any]]).map { object in
      Recipe(
        id: UUID(uuidString: object["id"] as? String ?? "")!,
        name: object["name"] as? String ?? "",
        descriptor: "",
        ingredients: (object["ingredients"] as? [[String: Any]] ?? []).map { line in
          RecipeIngredientLine(
            ingredientId: UUID(uuidString: line["ingredientId"] as? String ?? "")!,
            // The match fixture still writes v2 measure strings. Until US1 reads a per-line
            // `optional`, the rule asks only whether there is a measure, so any amount will do.
            amount: line["measure"] is String ? 1 : nil,
            unit: nil,
            preparation: line["preparation"] as? String,
            optional: false
          )
        },
        steps: [],
        updatedAt: Date(timeIntervalSince1970: 0),
        deletedAt: nil,
        ownerId: nil
      )
    }
    let cases = try #require(root["cases"] as? [[String: Any]])
    return Fixture(ingredients: ingredients, recipes: recipes, cases: cases)
  }

  private func assertCase(_ id: String) throws {
    let fixture = try loadFixture()
    let testCase = try #require(fixture.cases.first { $0["id"] as? String == id })
    let owned = Set((testCase["owned"] as? [String] ?? []).compactMap(UUID.init(uuidString:)))
    let policy = MatchPolicy(garnishesOptional: try #require(testCase["garnishesOptional"] as? Bool))
    let outcome = MatchEngine.match(
      ingredients: fixture.ingredients, recipes: fixture.recipes, owned: owned, policy: policy
    )
    let expected = try #require(testCase["expected"] as? [String: Any])

    func ingredientName(_ id: UUID) -> String {
      fixture.ingredients.first { $0.id == id }?.name ?? id.uuidString
    }
    func describe(_ match: MatchResult) -> String {
      let tier: String =
        switch match.tier {
        case .ready: "ready"
        case .missingOne: "missingOne"
        case .unavailable: "unavailable"
        }
      return [
        fixture.recipes.first { $0.id == match.recipeId }?.name ?? "?",
        tier,
        match.missing.map(ingredientName).joined(separator: ","),
        match.optionalMissing.map(ingredientName).joined(separator: ","),
        "score=\(match.unlockScore)"
      ].joined(separator: " | ")
    }

    for (key, group) in Self.groupKeys {
      let rows = expected[key] as? [[String: Any]] ?? []
      let want = rows.map { object -> String in
        let score = (key == "oneAway" || key == "twoAway") ? (object["unlockScore"] as? Int ?? -1) : 0
        return [
          object["recipe"] as? String ?? "",
          object["tier"] as? String ?? "",
          (object["missing"] as? [String] ?? []).joined(separator: ","),
          (object["optionalMissing"] as? [String] ?? []).joined(separator: ","),
          "score=\(score)"
        ].joined(separator: " | ")
      }
      #expect(outcome.results(in: group).map(describe) == want, "\(id): group \(key)")
    }

    let wantBottles = (expected["nextBottles"] as? [[String: Any]] ?? []).map { object -> String in
      let name = object["ingredient"] as? String ?? ""
      let ready = object["readyUnlocks"] as? Int ?? -1
      let closer = object["recipesCloser"] as? Int ?? -1
      return "\(name) ready=\(ready) closer=\(closer)"
    }
    let gotBottles = outcome.nextBottles.map {
      "\(ingredientName($0.ingredientId)) ready=\($0.readyUnlocks) closer=\($0.recipesCloser)"
    }
    #expect(gotBottles == wantBottles, "\(id): nextBottles")
  }
}
