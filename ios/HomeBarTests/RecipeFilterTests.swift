import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// `recipe-filter-cases.json`: ingredients, drinks and favorites, and what each filter lists.
private struct FilterFixture: Decodable {
  struct Listed: Decodable {
    var name: String
    var color: String
  }
  struct Item: Decodable {
    var id: String
    var name: String
    var category: String
    var liquor: String?
    var alwaysOwned: Bool?
  }
  struct Line: Decodable {
    var ingredient: String
    var alternatives: [String]?
    var optional: Bool?
  }
  struct Drink: Decodable {
    var id: String
    var name: String
    var lines: [Line]
  }
  struct Choices: Decodable {
    var search: String?
    var favoritesOnly: Bool?
    var liquors: [String]?
    var ingredients: [String]?
  }
  struct Case: Decodable, CustomTestStringConvertible, Sendable {
    var name: String
    var filter: Choices
    var favorites: [String]?
    var expected: [String]
    var nothing: String?
    var testDescription: String { name }
  }
  struct Offered: Decodable {
    var liquors: [String]
    var ingredients: [String]
  }

  var liquors: [Listed]
  var ingredients: [Item]
  var drinks: [Drink]
  var favorites: [String]
  var offered: Offered
  var cases: [Case]

  static func load() throws -> FilterFixture {
    let url = FixtureLoader.fixturesDirectory.appendingPathComponent("recipe-filter-cases.json")
    return try JSONDecoder().decode(FilterFixture.self, from: Data(contentsOf: url))
  }

  /// A name with no entry stands for one the catalog lacks.
  func ingredientID(_ name: String) -> String {
    ingredients.first { $0.name == name }?.id ?? "a9000000-0000-4000-8000-000000000000"
  }

  /// The fixture as a catalog, read as the app reads its own.
  func catalog() throws -> CatalogLoadResult {
    let document: [String: Any] = [
      "schemaVersion": 11,
      "liquors": liquors.map { ["name": $0.name, "color": $0.color] },
      "ingredients": ingredients.map { item in
        var entry: [String: Any] = ["id": item.id, "name": item.name, "category": item.category]
        entry["liquor"] = item.liquor
        entry["alwaysOwned"] = item.alwaysOwned
        return entry
      },
      "recipes": drinks.map { drink in
        [
          "id": drink.id, "name": drink.name, "descriptor": "A test drink.", "steps": [String](),
          "updatedAt": "2026-12-31T00:00:00Z", "deletedAt": NSNull(), "ownerId": NSNull(),
          "ingredients": drink.lines.map { line in
            var entry: [String: Any] = ["ingredientId": ingredientID(line.ingredient)]
            entry["alternatives"] = line.alternatives?.map { ["ingredientId": ingredientID($0)] }
            entry["optional"] = line.optional
            return entry
          }
        ] as [String: Any]
      }
    ]
    return try CatalogDecoder.decode(JSONSerialization.data(withJSONObject: document))
  }
}

/// REC-090: the shared filter cases, each also with the device set to Turkish by `ios-test-turkish`.
@MainActor
struct RecipeFilterTests {
  private nonisolated static let cases = (try? FilterFixture.load().cases) ?? []

  private func state(favorites: [String]?) throws -> CatalogFeature.State {
    let fixture = try FilterFixture.load()
    let result = try fixture.catalog()
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    var state = CatalogFeature.State()
    state.apply(.success(result))
    let names = favorites ?? fixture.favorites
    state.favorites = Set(result.recipes.filter { names.contains($0.name) }.map(\.id))
    return state
  }

  private func filter(_ choices: FilterFixture.Choices) throws -> RecipeFilter {
    let fixture = try FilterFixture.load()
    return RecipeFilter(
      favoritesOnly: choices.favoritesOnly ?? false,
      liquors: Set(choices.liquors ?? []),
      ingredients: Set(try (choices.ingredients ?? []).map { try #require(UUID(uuidString: fixture.ingredientID($0))) })
    )
  }

  @Test("the fixture holds cases")
  func holdsCases() {
    #expect(!Self.cases.isEmpty)
  }

  @Test("lists the expected drinks, in order", arguments: cases)
  fileprivate func lists(item: FilterFixture.Case) throws {
    var state = try state(favorites: item.favorites)
    let filter = try filter(item.filter)
    let search = item.filter.search ?? ""
    let recipes = state.recipes(under: RecipeFilter())
    // The "Show" number is the number the list then holds, the search counted (REC-096).
    state.search = search
    state.sheet = SheetChoices(choices: filter)
    #expect(state.shownCount == item.expected.count)
    state.filter = filter
    #expect(state.listedRecipes.map(\.name) == item.expected)
    if item.expected.isEmpty {
      let nothing = NothingListed(filter: filter, recipes: recipes, favorites: state.favorites)
      #expect(state.nothingListed == nothing)
      #expect(nothing == (item.nothing == "noFavorites" ? .noFavorites : .noMatches))
    }
  }

  @Test("offers the liquors and ingredients the drinks use, by name")
  func offered() throws {
    let fixture = try FilterFixture.load()
    var state = try state(favorites: nil)
    state.sheet = SheetChoices(choices: RecipeFilter())
    #expect(state.offeredLiquors.map(\.name) == fixture.offered.liquors)
    #expect(state.offeredIngredients.map(\.name) == fixture.offered.ingredients)
  }
}
