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
        category: try #require(IngredientCategory(rawValue: entry["category"] as? String ?? "")))
    }
    let pantry = try #require(root["pantry"] as? [String: Any])
    return Fixture(
      ingredients: IngredientsFeature.ordered(ingredients),
      cases: try #require(root["cases"] as? [[String: Any]]),
      defaultOwned: try ownedSet(pantry))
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
        as? [String: Any])
    let sharedPantry = try #require(root["pantry"] as? [String: Any])
    #expect(fixture.cases.count == 26)
    for c in fixture.cases {
      let name = c["name"] as? String ?? "?"
      let criteria = FilterCriteria(
        query: c["query"] as? String ?? "",
        categories: Set((c["categories"] as? [String] ?? []).compactMap(IngredientCategory.init(rawValue:))),
        ownedOnly: c["ownedOnly"] as? Bool ?? false)
      let pantry = (c["pantryOverride"] as? [String: Any]) ?? sharedPantry
      let owned = try await ownedThroughStore(pantry)
      let visible = IngredientFilter.apply(fixture.ingredients, criteria: criteria, owned: owned)
      #expect(visible.map(\.name) == (c["expectedNames"] as? [String] ?? []), "\(name)")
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
}
