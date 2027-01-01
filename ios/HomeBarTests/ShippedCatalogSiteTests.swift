import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

// MARK: - The 15 from the IBA's site (022)

extension ShippedCatalogTests {
  @Test("each of the 15 has the spec's lines in ml, and its optional marks (022 FR-003)",
        arguments: siteDrinks)
  func siteDrinkLines(drink: SiteDrink) throws {
    #expect(try lines(drink.name, .milliliters) == drink.required + drink.optional)
    let marks = try recipe(drink.name, in: try Self.shipped()).ingredients.map(\.optional)
    #expect(marks == drink.required.map { _ in false } + drink.optional.map { _ in true })
  }

  @Test("each of the 15 is ready with its required ingredients and not with one missing (022 SC-004)",
        arguments: siteDrinks)
  func siteDrinkReadiness(drink: SiteDrink) throws {
    let result = try Self.shipped()
    let id = try recipe(drink.name, in: result).id
    let needed = try ids(drink.needs, in: result)
    #expect(needed.count == drink.needs.count)
    #expect(try match(id, result, owned: needed).group == .ready)
    for missing in needed {
      #expect(try match(id, result, owned: needed.subtracting([missing])).group != .ready)
    }
  }

  @Test("Campari and Orange juice make the Garibaldi ready (022 US2 scenario 1)")
  func garibaldi() throws {
    let result = try Self.shipped()
    let owned = try ids(["Campari", "Orange juice"], in: result)
    #expect(try match(try recipe("Garibaldi", in: result).id, result, owned: owned).group == .ready)
  }

  @Test("Cachaça and Sweet vermouth leave the Rabo de Galo missing Cynar (022 US2 scenario 2)")
  func raboDeGalo() throws {
    let result = try Self.shipped()
    let owned = try ids(["Cachaça", "Sweet vermouth"], in: result)
    let found = try match(try recipe("Rabo de Galo", in: result).id, result, owned: owned)
    #expect(found.group == .oneAway)
    #expect(found.result.missing == [Array(try ids(["Cynar"], in: result))])
  }

  @Test("the 13 new ingredients are listed in their categories (022 FR-008)")
  func newIngredients() throws {
    let expected: [String: IngredientCategory] = [
      "Allspice dram": .liqueur, "Amontillado sherry": .other, "Basil": .garnish,
      "Blackstrap rum": .spirit, "Cloves": .other, "Cynar": .liqueur, "Hazelnut liqueur": .liqueur,
      "Palo Cortado sherry": .other, "Passion fruit": .garnish, "Passion fruit liqueur": .liqueur,
      "Passion fruit purée": .other, "Passion fruit syrup": .syrup, "Vanilla sugar": .syrup
    ]
    let ingredients = try Self.shipped().ingredients
    for (name, category) in expected {
      #expect(ingredients.first { $0.name == name }?.category == category, "\(name)")
    }
  }

  @Test("searching \"passion\" finds the four passion fruit ingredients (022 US3)")
  @MainActor
  func passionSearch() async throws {
    let store = TestStore(initialState: IngredientsFeature.State()) {
      IngredientsFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
    store.exhaustivity = .off
    await store.send(.loadFinished(.success(try Self.shipped().ingredients)))
    await store.send(.queryChanged("passion"))
    #expect(
      store.state.visible.map(\.name).sorted() == [
        "Passion fruit", "Passion fruit liqueur", "Passion fruit purée", "Passion fruit syrup"
      ]
    )
  }
}

// MARK: - Measured water and ice (028 user story 2)

extension ShippedCatalogTests {
  @Test("Water and Cracked ice are the only ingredients everybody has, and 134 are listed")
  func everybodyHas() throws {
    let ingredients = try Self.shipped().ingredients
    #expect(ingredients.filter(\.alwaysOwned).map(\.name).sorted() == ["Cracked ice", "Water"])
    #expect(ingredients.filter { !$0.alwaysOwned }.count == 134)
  }

  @Test("the four drinks measure their water or ice, at any quantity")
  func waterAndIceLines() throws {
    let expected = [
      "Canchanchara": ["50 ml Water", "150 ml Water"],
      "Mint Julep": ["2 teaspoons Water", "6 teaspoons Water"],
      "Old Fashioned": ["2 dashes Water", "6 dashes Water"],
      "Zombie": ["170 g Cracked ice", "510 g Cracked ice"]
    ]
    let result = try Self.shipped()
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    let everybody = result.ingredients.alwaysOwnedIds
    var found: [String: [String]] = [:]
    for recipe in result.recipes {
      let base = MeasureFormatter.base(lines: recipe.ingredients)
      for line in recipe.ingredients where everybody.contains(line.ingredientId) {
        found[recipe.name, default: []] += [1, 3].map {
          line.displayText(in: ingredients, unit: .milliliters, base: base, quantity: $0)
        }
      }
    }
    #expect(found == expected)
  }

  @Test("no shipped step measures water or ice per drink")
  func noPerDrinkSteps() throws {
    let saying = try Self.shipped().recipes.filter { $0.steps.contains { $0.contains("per drink") } }
    #expect(saying.map(\.name) == [])
  }
}

// MARK: - Brands (028 user story 3)

/// One row of the spec's brands table.
private struct BrandRow {
  let drinks: [String]
  let ingredient: String
  let brand: String
}

private let brandTable: [BrandRow] = [
  BrandRow(
    drinks: [
      "Aviation", "Brandy Crusta", "Casino", "Hemingway Special", "IBA Tiki", "Illegal", "Last Word",
      "Mary Pickford", "Tuxedo"
    ],
    ingredient: "Maraschino liqueur", brand: "Luxardo"
  ),
  BrandRow(drinks: ["Cuba Libre"], ingredient: "Cola", brand: "Coca-Cola"),
  BrandRow(drinks: ["Dark 'n' Stormy"], ingredient: "Dark rum", brand: "Goslings"),
  BrandRow(drinks: ["Espresso Martini"], ingredient: "Coffee liqueur", brand: "Kahlúa"),
  BrandRow(drinks: ["IBA Tiki"], ingredient: "White rum", brand: "Havana Club Profundo"),
  BrandRow(drinks: ["IBA Tiki"], ingredient: "Dark rum", brand: "Havana Club Smoky"),
  BrandRow(drinks: ["IBA Tiki"], ingredient: "Hazelnut liqueur", brand: "Frangelico"),
  BrandRow(drinks: ["Moscow Mule"], ingredient: "Vodka", brand: "Smirnoff"),
  BrandRow(drinks: ["Penicillin"], ingredient: "Islay Scotch", brand: "Lagavulin 16"),
  BrandRow(drinks: ["Rabo de Galo"], ingredient: "Sweet vermouth", brand: "Cinzano Rosso"),
  BrandRow(drinks: ["Remember the Maine"], ingredient: "Cherry liqueur", brand: "Luxardo"),
  BrandRow(drinks: ["Spicy Fifty"], ingredient: "Honey", brand: "Monin"),
  BrandRow(drinks: ["Three Dots and a Dash"], ingredient: "Allspice dram", brand: "St. Elizabeth")
]

extension ShippedCatalogTests {
  /// A drink's name as the table writes it: straight quotes, any case.
  private static func plain(_ name: String) -> String {
    name.replacingOccurrences(of: "‘", with: "'").replacingOccurrences(of: "’", with: "'").lowercased()
  }

  @Test("exactly the spec's 21 lines in 18 drinks name a brand")
  func brands() throws {
    let result = try Self.shipped()
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    var found: [String] = []
    for recipe in result.recipes {
      for choice in recipe.ingredients.flatMap(\.choices) {
        guard let brand = choice.brand else { continue }
        let ingredient = try #require(ingredients[id: choice.ingredientId]).name
        found.append("\(Self.plain(recipe.name)) | \(ingredient) | \(brand)")
      }
    }
    let expected = brandTable.flatMap { row in
      row.drinks.map { "\(Self.plain($0)) | \(row.ingredient) | \(row.brand)" }
    }
    #expect(expected.count == 21)
    #expect(Set(brandTable.flatMap(\.drinks)).count == 18)
    #expect(found.sorted() == expected.sorted())
  }

  @Test("removing every brand changes no match result (028 SC-004)")
  func brandsNeverMatch() throws {
    let result = try Self.shipped()
    let plain = result.recipes.map { recipe in
      Recipe(
        id: recipe.id, name: recipe.name, descriptor: recipe.descriptor, source: recipe.source,
        ingredients: recipe.ingredients.map { line in
          var line = line
          line.brand = nil
          line.alternatives = line.alternatives.map { LineChoice(ingredientId: $0.ingredientId) }
          return line
        },
        steps: recipe.steps, updatedAt: recipe.updatedAt, deletedAt: recipe.deletedAt,
        ownerId: recipe.ownerId, look: recipe.look
      )
    }
    let all = Set(result.ingredients.map(\.id))
    // An empty bar, a full one, each bottle alone, and everything but each bottle.
    let bars = [Set<UUID>(), all] + all.map { [$0] } + all.map { all.subtracting([$0]) }
    for owned in bars {
      let branded = MatchEngine.match(ingredients: result.ingredients, recipes: result.recipes, owned: owned)
      let unbranded = MatchEngine.match(ingredients: result.ingredients, recipes: plain, owned: owned)
      #expect(branded == unbranded)
    }
  }
}
