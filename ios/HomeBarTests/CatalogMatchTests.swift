import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// Matching at the state layer (MAT-024, MAT-025, REC-007 to REC-015): the owned set arrives,
/// fails, and changes; the match is derived from it.
@MainActor
struct CatalogMatchTests {
  private func pantry(
    owned: @escaping @Sendable () async throws -> Set<UUID>,
    changes: [Set<UUID>] = []
  ) -> PantryClient {
    PantryClient(
      owned: owned, setOwned: { _, _ in },
      observe: {
        AsyncStream { continuation in
          for change in changes { continuation.yield(change) }
          continuation.finish()
        }
      }
    )
  }

  private func loaded(_ pantry: PantryClient) async throws -> (TestStoreOf<CatalogFeature>, CatalogLoadResult) {
    let shipped = FixtureLoader.shippedCatalog
    let expected = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: shipped) }).load()
    let store = TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.sharedCatalog = .loadingOnce(
        client: .decoding(loadCatalogData: { try Data(contentsOf: shipped) }),
        diagnostics: FixtureLoader.silentDiagnostics
      )
      $0.pantry = pantry
    }
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.liquors = expected.liquors
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    return (store, expected)
  }

  private func ids(_ names: [String], in result: CatalogLoadResult) throws -> Set<UUID> {
    Set(try names.map { name in try #require(result.ingredients.first { $0.name == name }).id })
  }

  private func expectedOutcome(_ owned: Set<UUID>, _ result: CatalogLoadResult) -> MatchOutcome {
    MatchEngine.match(ingredients: result.ingredients, recipes: result.recipes, owned: owned)
  }

  @Test("owned set not yet read: ungrouped, then groups match the engine once it arrives")
  func ungroupedThenGrouped() async throws {
    let shipped = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let owned = try ids(["Gin", "Campari", "Sweet vermouth"], in: shipped)
    let (store, result) = try await loaded(pantry(owned: { owned }))
    #expect(store.state.owned == nil)
    #expect(store.state.match == nil)
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.owned = owned }
    #expect(store.state.match == expectedOutcome(owned, result))
    #expect(!(store.state.match?.ready.isEmpty ?? true))
  }

  @Test("owned read fails: notice, no match, catalog usable; first emission clears the notice")
  func readFailure() async throws {
    let result = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let owned = try ids(["Gin"], in: result)
    let (store, _) = try await loaded(pantry(owned: { throw PantryFailure() }, changes: [owned]))
    await store.send(.observePantry)
    await store.receive(\.pantryUnreadable) { $0.pantryNotice = true }
    #expect(store.state.match == nil)
    guard case .loaded = store.state.status else { Issue.record("catalog not usable"); return }
    await store.receive(\.ownedChanged) {
      $0.owned = owned
      $0.pantryNotice = false
    }
    #expect(store.state.match != nil)
  }

  @Test("read failure with no later emission stays ungrouped with the notice")
  func readFailureStays() async throws {
    let (store, _) = try await loaded(pantry(owned: { throw PantryFailure() }))
    await store.send(.observePantry)
    await store.receive(\.pantryUnreadable) { $0.pantryNotice = true }
    #expect(store.state.match == nil)
    #expect(store.state.pantryNotice)
  }

  @Test("a later read failure keeps the groups and shows the notice until a read succeeds")
  func laterReadFailureKeepsGroups() async throws {
    let result = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let owned = try ids(["Gin"], in: result)
    let fails = LockIsolated(false)
    let (store, _) = try await loaded(
      pantry(owned: {
        if fails.value { throw PantryFailure() }
        return owned
      })
    )
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.owned = owned }
    let before = store.state.match
    fails.setValue(true)
    await store.send(.observePantry)
    await store.receive(\.pantryUnreadable) { $0.pantryNotice = true }
    #expect(store.state.match != nil)
    #expect(store.state.match == before)
    fails.setValue(false)
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.pantryNotice = false }
  }

  @Test("owned set changes: groups recompute and the selection survives")
  func changeKeepsSelection() async throws {
    let result = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let initial = try ids(["Gin"], in: result)
    let updated = try ids(["Gin", "Campari", "Sweet vermouth"], in: result)
    let (store, _) = try await loaded(pantry(owned: { initial }, changes: [updated]))
    let selected = try #require(result.recipes.first).id
    await store.send(.select(selected)) { $0.selectedRecipeID = selected }
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.owned = initial }
    let before = store.state.match
    await store.receive(\.ownedChanged) { $0.owned = updated }
    #expect(store.state.match != before)
    #expect(store.state.match == expectedOutcome(updated, result))
    #expect(store.state.selectedRecipeID == selected)
    #expect(store.state.selectedRecipe?.id == selected)
  }

  @Test("73 lines in 56 drinks have a choice, and either one gives the same group (028 SC-001)")
  func choices() throws {
    let result = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let withChoice = result.recipes.filter { $0.ingredients.contains { !$0.alternatives.isEmpty } }
    #expect(withChoice.count == 56)
    #expect(withChoice.flatMap(\.ingredients).filter { !$0.alternatives.isEmpty }.count == 73)
    for drink in withChoice {
      let required = drink.ingredients.filter { !$0.optional }
      for (index, line) in required.enumerated() where !line.alternatives.isEmpty {
        var others = required
        others.remove(at: index)
        for choice in line.choices {
          let owned = Set(others.map(\.ingredientId) + [choice.ingredientId])
          let outcome = expectedOutcome(owned, result)
          #expect(outcome.ready.contains { $0.recipeId == drink.id }, "\(drink.name)")
        }
      }
    }
  }

  @Test("a card's label names only a line's own ingredient (REC-018)")
  func cardNamesOwnIngredient() throws {
    let rum = Ingredient(id: UUID(), name: "White rum", category: .spirit)
    let lime = Ingredient(id: UUID(), name: "Lime", category: .garnish)
    let drink = Recipe(
      id: UUID(), name: "Test", descriptor: "A drink", source: nil,
      ingredients: [
        RecipeIngredientLine(
          ingredientId: rum.id, amountQuarters: 240, unit: .milliliters, preparation: nil, optional: false,
          alternatives: [LineChoice(ingredientId: lime.id)]
        )
      ],
      steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let label = drink.accessibilityLabel(in: [rum, lime], unit: .ounces)
    #expect(label == "Test. A drink. Ingredients: 2 ounces White rum.")
  }

  @Test("near-miss rows follow engine order and name what is missing")
  func nearMissOrderAndText() async throws {
    let result = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let owned = try ids(["Gin", "Sweet vermouth", "Dry vermouth", "Bourbon"], in: result)
    let (store, _) = try await loaded(pantry(owned: { owned }))
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.owned = owned }
    let outcome = expectedOutcome(owned, result)
    #expect(store.state.match?.oneAway.map(\.recipeId) == outcome.oneAway.map(\.recipeId))
    #expect(store.state.match?.twoAway.map(\.recipeId) == outcome.twoAway.map(\.recipeId))
    // A card names each need by its first choice alone.
    func names(_ row: MatchResult) -> [String] {
      row.missing.map { need in result.ingredients.first { $0.id == need[0] }!.name }
    }
    for row in outcome.oneAway {
      let needs = names(row)
      let nearMiss = try #require(store.state.nearMiss(for: row))
      #expect(nearMiss == .one(needs[0]))
      #expect(Copy.Match.needs(nearMiss) == "Needs " + needs[0])
    }
    for row in outcome.twoAway {
      let needs = names(row)
      let nearMiss = try #require(store.state.nearMiss(for: row))
      #expect(nearMiss == .two(needs[0], needs[1]))
      #expect(Copy.Match.needs(nearMiss) == "Needs \(needs[0]) and \(needs[1])")
    }
    #expect(store.state.nearMiss(for: try #require(outcome.ready.first)) == nil)
    #expect(store.state.nearMiss(for: try #require(outcome.notYet.first)) == nil)
  }

  @Test("one ingredient, two answers: the Mojito's mint is required, the Mai Tai's is not")
  func optionalIsPerLine() throws {
    let result = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let mint = try #require(result.ingredients.first { $0.name == "Mint" })
    func mintLine(in name: String) throws -> RecipeIngredientLine {
      let recipe = try #require(result.recipes.first { $0.name == name })
      return try #require(recipe.ingredients.first { $0.ingredientId == mint.id })
    }
    let mojito = try mintLine(in: "Mojito")
    let maiTai = try mintLine(in: "Mai Tai")
    #expect(!MatchPolicy.isOptional(mojito))
    #expect(MatchPolicy.isOptional(maiTai))
  }

  @Test(
    "the rim is optional: ready without it, and it is listed as optional and missing",
    arguments: [
      ("Margarita", ["Tequila blanco", "Triple sec", "Lime juice"], "Salt"),
      ("Lemon Drop Martini", ["Vodka citron", "Triple sec", "Lemon juice"], "Sugar")
    ]
  )
  func rimIsOptional(name: String, required: [String], rim: String) throws {
    let result = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let recipe = try #require(result.recipes.first { $0.name == name })
    let outcome = expectedOutcome(try ids(required, in: result), result)
    let match = try #require(outcome.ready.first { $0.recipeId == recipe.id })
    #expect(match.optionalMissing == [Array(try ids([rim], in: result))])
  }
}
