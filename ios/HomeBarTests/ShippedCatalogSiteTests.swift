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
