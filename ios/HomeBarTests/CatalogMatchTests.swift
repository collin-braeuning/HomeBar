import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// 004's state layer: the owned set arrives, fails, and changes; the match is derived from it.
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
      })
  }

  private func loaded(_ pantry: PantryClient) async throws -> (TestStoreOf<CatalogFeature>, CatalogLoadResult) {
    let shipped = FixtureLoader.shippedCatalog
    let expected = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: shipped) }).load()
    let store = TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.catalog = .decoding(loadCatalogData: { try Data(contentsOf: shipped) })
      $0.diagnostics.recordSkip = { _ in }
      $0.diagnostics.recordIngredientSkip = { _ in }
      $0.diagnostics.recordFailure = { _ in }
      $0.pantry = pantry
    }
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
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
    let shipped = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }).load()
    let s = try ids(["Gin", "Campari", "Sweet vermouth"], in: shipped)
    let (store, result) = try await loaded(pantry(owned: { s }))
    #expect(store.state.owned == nil)
    #expect(store.state.match == nil)
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.owned = s }
    #expect(store.state.match == expectedOutcome(s, result))
    #expect(!(store.state.match?.ready.isEmpty ?? true))
  }

  @Test("owned read fails: notice, no match, catalog usable; first emission clears the notice")
  func readFailure() async throws {
    let result = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }).load()
    let s = try ids(["Gin"], in: result)
    let (store, _) = try await loaded(pantry(owned: { throw PantryFailure() }, changes: [s]))
    await store.send(.observePantry)
    await store.receive(\.pantryUnreadable) { $0.pantryNotice = true }
    #expect(store.state.match == nil)
    guard case .loaded = store.state.status else { Issue.record("catalog not usable"); return }
    await store.receive(\.ownedChanged) {
      $0.owned = s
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

  @Test("owned set changes: groups recompute and the selection survives")
  func changeKeepsSelection() async throws {
    let result = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }).load()
    let s1 = try ids(["Gin"], in: result)
    let s2 = try ids(["Gin", "Campari", "Sweet vermouth"], in: result)
    let (store, _) = try await loaded(pantry(owned: { s1 }, changes: [s2]))
    let selected = try #require(result.recipes.first).id
    await store.send(.select(selected)) { $0.selectedRecipeID = selected }
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.owned = s1 }
    let before = store.state.match
    await store.receive(\.ownedChanged) { $0.owned = s2 }
    #expect(store.state.match != before)
    #expect(store.state.match == expectedOutcome(s2, result))
    #expect(store.state.selectedRecipeID == selected)
    #expect(store.state.selectedRecipe?.id == selected)
  }

  @Test("near-miss rows follow engine order and name what is missing")
  func nearMissOrderAndText() async throws {
    let result = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }).load()
    let s = try ids(["Gin", "Sweet vermouth", "Dry vermouth", "Bourbon"], in: result)
    let (store, _) = try await loaded(pantry(owned: { s }))
    await store.send(.observePantry)
    await store.receive(\.ownedChanged) { $0.owned = s }
    let outcome = expectedOutcome(s, result)
    #expect(store.state.match?.oneAway.map(\.recipeId) == outcome.oneAway.map(\.recipeId))
    #expect(store.state.match?.twoAway.map(\.recipeId) == outcome.twoAway.map(\.recipeId))
    for row in outcome.oneAway {
      let names = row.missing.map { id in result.ingredients.first { $0.id == id }!.name }
      #expect(store.state.needsText(for: row) == "Needs " + names[0])
    }
    for row in outcome.twoAway {
      let names = row.missing.map { id in result.ingredients.first { $0.id == id }!.name }
      #expect(store.state.needsText(for: row) == "Needs \(names[0]) and \(names[1])")
    }
    #expect(store.state.needsText(for: try #require(outcome.ready.first)) == nil)
  }
}
