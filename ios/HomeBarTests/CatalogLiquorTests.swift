import Foundation
import Testing

@testable import HomeBar

/// CAT-076: the catalog's kinds of spirit, as decoded and as shipped.
extension CatalogClientTests {
  @Test("liquors: bad entries are left out, and a liquor that isn't listed means none (CAT-076)")
  func liquors() throws {
    let result = try FixtureLoader.client(fixture: "liquors.json").load()
    #expect(
      result.liquors == [
        Liquor(name: "Whiskey", color: 0xFFA24A), Liquor(name: "Gin", color: 0x45C1DE),
        Liquor(name: "No color", color: 0xABABB0), Liquor(name: "Bad color", color: 0xABABB0)
      ]
    )
    #expect(
      result.ingredients.map(\.liquor) == [
        "Whiskey", "Gin", nil, nil, nil, nil, nil, nil, "No color", "Bad color"
      ]
    )
    #expect(result.recipes.count == 1)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
  }

  @Test(
    "a liquors that is absent, null or not a list means none (CAT-076)",
    arguments: ["", #""liquors": null,"#, #""liquors": {"name": "Gin"},"#]
  )
  func noLiquorList(member: String) throws {
    let json = """
      {"schemaVersion": 11, \(member)
       "ingredients": [{"id": "a1000000-0000-4000-8000-000000000001", "name": "Gin",
        "category": "spirit", "liquor": "Gin"}],
       "recipes": []}
      """
    let result = try CatalogDecoder.decode(Data(json.utf8))
    #expect(result.liquors.isEmpty)
    #expect(result.ingredients.map(\.name) == ["Gin"])
    #expect(result.ingredients.map(\.liquor) == [nil])
    #expect(result.ingredientSkips.isEmpty)
  }
}

extension ShippedCatalogTests {
  @Test("ten liquors, and each spirit has the spec's (CAT-076, 015 FR-002)")
  func liquors() throws {
    let result = try Self.shipped()
    let table = [
      "Absinthe": ["Absinthe", "Pernod"],
      "Brandy": ["Brandy", "Calvados", "Cognac", "Grappa", "Pisco"],
      "Cachaça": ["Cachaça"],
      "Dark rum": [
        "Aged rum", "Blackstrap rum", "Dark rum", "Demerara rum", "Gold rum", "Jamaican rum", "Overproof rum"
      ],
      "Gin": ["Gin", "Old Tom gin"],
      "Light rum": ["Cuban aguardiente", "Rhum agricole", "White rum"],
      "Mezcal": ["Mezcal"],
      "Tequila": ["Tequila blanco", "Tequila reposado"],
      "Vodka": ["Vanilla vodka", "Vodka", "Vodka citron"],
      "Whiskey": ["Blended Scotch", "Bourbon", "Irish whiskey", "Islay Scotch", "Rye whiskey"]
    ]
    #expect(result.liquors.count == 10)
    #expect(Set(result.liquors.map(\.name)) == Set(table.keys))
    let spirits = result.ingredients.filter { $0.category == .spirit }
    #expect(spirits.count == 31)
    for ingredient in result.ingredients {
      let expected = table.first { $0.value.contains(ingredient.name) }?.key
      #expect(ingredient.liquor == expected, "\(ingredient.name)")
      #expect((ingredient.liquor != nil) == (ingredient.category == .spirit), "\(ingredient.name)")
    }
  }

  /// A store's state over the shipped catalog, with `filter` on.
  private func filtered(_ filter: RecipeFilter) throws -> [String] {
    var state = CatalogFeature.State()
    state.apply(.success(try Self.shipped()))
    return state.recipes(under: filter).map(\.name)
  }

  @Test("each liquor lists as many drinks as the spec's table (015 SC-003)")
  func drinksPerLiquor() throws {
    let table = [
      "Absinthe": 6, "Brandy": 16, "Cachaça": 2, "Dark rum": 11, "Gin": 27, "Light rum": 15, "Mezcal": 2,
      "Tequila": 6, "Vodka": 14, "Whiskey": 14
    ]
    for (liquor, count) in table {
      #expect(try filtered(RecipeFilter(liquors: [liquor])).count == count, "\(liquor)")
    }
  }

  @Test("134 ingredients are offered, and each of a line's choices finds its drink (015 SC-004)")
  func choices() throws {
    let result = try Self.shipped()
    #expect(FilterOffer.ingredients(result.recipes, ingredients: result.ingredients).count == 134)
    var linesWithChoice = 0
    for recipe in result.recipes {
      for line in recipe.ingredients where line.choices.count > 1 {
        linesWithChoice += 1
        for choice in line.choices {
          let listed = try filtered(RecipeFilter(ingredients: [choice.ingredientId]))
          #expect(listed.contains(recipe.name), "\(recipe.name)")
        }
      }
    }
    #expect(linesWithChoice == 73)
  }
}
