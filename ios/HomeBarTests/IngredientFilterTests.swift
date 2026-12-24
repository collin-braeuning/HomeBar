import Foundation
import Testing

@testable import HomeBar

/// Every case in `filter-cases.json`, in order (contracts/filtering.md, "Fixtures"). Android
/// asserts the same file, so the two platforms agree on every visible list.
struct IngredientFilterTests {
  private struct Fixture {
    var ingredients: [Ingredient]
    var cases: [[String: Any]]
    var defaultOwned: Set<UUID>
  }

  private static func load() throws -> Fixture {
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("filter-cases.json"))
    let root = try #require(JSONSerialization.jsonObject(with: data) as? [String: Any])
    let raw = try #require(root["ingredients"] as? [[String: Any]])
    let ingredients = try raw.map { entry in
      Ingredient(
        id: try #require(UUID(uuidString: entry["id"] as? String ?? "")),
        name: try #require(entry["name"] as? String),
        category: try #require(IngredientCategory(rawValue: entry["category"] as? String ?? ""))
      )
    }
    let pantry = try #require(root["pantry"] as? [String: Any])
    return Fixture(
      ingredients: IngredientsFeature.ordered(ingredients),
      cases: try #require(root["cases"] as? [[String: Any]]),
      defaultOwned: try ownedSet(pantry)
    )
  }

  /// Owned = the `owned` ids that are not also soft-deleted, built through the real store so
  /// that "soft deletion is not ownership" is asserted against the shipped transitions.
  private static func ownedSet(_ pantry: [String: Any]) throws -> Set<UUID> {
    let owned = (pantry["owned"] as? [String] ?? []).compactMap(UUID.init(uuidString:))
    return Set(owned)
  }

  private func ownedThroughStore(_ pantry: [String: Any]) async throws -> Set<UUID> {
    let owner = UUID()
    let client = PantryClient.inMemory(owner: owner)
    for id in (pantry["owned"] as? [String] ?? []).compactMap(UUID.init(uuidString:)) {
      try await client.setOwned(id, true)
    }
    for id in (pantry["softDeleted"] as? [String] ?? []).compactMap(UUID.init(uuidString:)) {
      try await client.setOwned(id, true)
      try await client.setOwned(id, false)
    }
    return try await client.owned()
  }

  @Test("every filter case yields exactly the names the fixture lists, in order")
  func allCases() async throws {
    let fixture = try Self.load()
    let root = try #require(
      JSONSerialization.jsonObject(with: Data(contentsOf: FixtureLoader.fixtureURL("filter-cases.json")))
        as? [String: Any]
    )
    let sharedPantry = try #require(root["pantry"] as? [String: Any])
    #expect(fixture.cases.count == 26)
    for testCase in fixture.cases {
      let name = testCase["name"] as? String ?? "?"
      let criteria = FilterCriteria(
        query: testCase["query"] as? String ?? "",
        categories: Set((testCase["categories"] as? [String] ?? []).compactMap(IngredientCategory.init(rawValue:))),
        ownedOnly: testCase["ownedOnly"] as? Bool ?? false
      )
      let pantry = (testCase["pantryOverride"] as? [String: Any]) ?? sharedPantry
      let owned = try await ownedThroughStore(pantry)
      let visible = IngredientFilter.apply(fixture.ingredients, criteria: criteria, owned: owned)
      #expect(visible.map(\.name) == (testCase["expectedNames"] as? [String] ?? []), "\(name)")
    }
  }

  @Test("a query that normalises to nothing is not an active criterion")
  func whitespaceIsInactive() {
    #expect(!FilterCriteria(query: "   ").isActive)
    #expect(FilterCriteria(query: "a").isActive)
    #expect(FilterCriteria(ownedOnly: true).isActive)
    #expect(FilterCriteria(categories: [.spirit]).isActive)
  }

  @Test("the contract's Turkish hazard holds under a Turkish process locale too")
  func turkishHazard() throws {
    // Run for real under `make ios-test-turkish`, which forces tr_TR for the whole suite. Here the
    // assertion is the one that fails if a locale-aware lowercasing crept in.
    let fixture = try Self.load()
    let hits = IngredientFilter.apply(fixture.ingredients, criteria: FilterCriteria(query: "ISLAY"), owned: [])
    #expect(hits.map(\.name) == ["Islay Scotch"])
    let dotless = IngredientFilter.apply(fixture.ingredients, criteria: FilterCriteria(query: "raki"), owned: [])
    #expect(dotless.isEmpty)
  }

  /// SC-004 is a claim about what ships, so this runs over the bundled catalog, not a fixture.
  @Test("every shipped ingredient is reachable by substrings of its own normalised name (SC-004)")
  func shippedNamesAreReachable() throws {
    let data = try Data(contentsOf: FixtureLoader.shippedCatalog)
    let all = try CatalogDecoder.decode(data).ingredients
    #expect(!all.isEmpty)
    for ingredient in all {
      let name = normalizeIngredientName(ingredient.name)
      let chars = Array(name)
      // Every prefix typed one character at a time keeps the ingredient visible, and the
      // visible set can only shrink as characters are added: narrowing is per keystroke, with
      // no submission step (`apply` is a pure function of the text so far).
      var previous = Set(all.map(\.id))
      for end in 1...chars.count {
        let typed = String(chars[0..<end])
        let hits = IngredientFilter.apply(all, criteria: FilterCriteria(query: typed), owned: [])
        let ids = Set(hits.map(\.id))
        #expect(ids.contains(ingredient.id), "\(ingredient.name): \(typed)")
        #expect(ids.isSubset(of: previous), "\(ingredient.name): \(typed) widened the list")
        previous = ids
      }
      // A mid-word substring, and the whole name in upper case, reach it too.
      let middle = String(chars[(chars.count / 2)...])
      #expect(
        IngredientFilter.apply(all, criteria: FilterCriteria(query: middle), owned: [])
          .contains { $0.id == ingredient.id }, "\(ingredient.name): \(middle)"
      )
      #expect(
        IngredientFilter.apply(
          all, criteria: FilterCriteria(query: ingredient.name.uppercased()), owned: []
        ).contains { $0.id == ingredient.id }, "\(ingredient.name): upper"
      )
    }
  }
}
