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
}
