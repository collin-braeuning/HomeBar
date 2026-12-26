import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// REC-044 and REC-045 at the state layer: 1 to 4 drinks, for the open recipe only, never saved.
@MainActor
struct CatalogQuantityTests {
  private func shipped() throws -> CatalogLoadResult {
    try CatalogClient.decoding(loadCatalogData: {
      try Data(contentsOf: FixtureLoader.shippedCatalog)
    }).load()
  }

  private func recipeIDs() throws -> (first: UUID, second: UUID) {
    let recipes = try shipped().recipes
    return (recipes[0].id, recipes[1].id)
  }

  private func store(opening id: UUID? = nil) throws -> TestStoreOf<CatalogFeature> {
    var state = CatalogFeature.State()
    state.apply(.success(try shipped()))
    state.selectedRecipeID = id
    return TestStore(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
      $0.recipePreferences = .inMemory(owner: UUID())
    }
  }

  @Test("starts at 1, goes up to 4 and down to 1, and no further either way")
  func bounds() async throws {
    let store = try store(opening: try recipeIDs().first)
    #expect(store.state.quantity == 1)
    await store.send(.quantityDecreased)
    for quantity in 2...4 {
      await store.send(.quantityIncreased) { $0.quantity = quantity }
    }
    await store.send(.quantityIncreased)
    for quantity in [3, 2, 1] {
      await store.send(.quantityDecreased) { $0.quantity = quantity }
    }
    await store.send(.quantityDecreased)
  }

  @Test("choosing a unit and tapping the favorite keep it")
  func otherChoicesKeepIt() async throws {
    let id = try recipeIDs().first
    let store = try store(opening: id)
    await store.send(.quantityIncreased) { $0.quantity = 2 }
    store.exhaustivity = .off
    await store.send(.unitChosen(.parts))
    await store.send(.favoriteTapped(id))
    await store.finish()
    #expect(store.state.quantity == 2)
  }

  @Test("going back and opening the same recipe starts at 1")
  func deselectResets() async throws {
    let id = try recipeIDs().first
    let store = try store(opening: id)
    await store.send(.quantityIncreased) { $0.quantity = 2 }
    await store.send(.deselect) {
      $0.selectedRecipeID = nil
      $0.quantity = 1
    }
    await store.send(.select(id)) { $0.selectedRecipeID = id }
  }

  @Test("opening another recipe starts at 1; selecting the open one keeps the quantity")
  func selectResetsOnlyOnChange() async throws {
    let ids = try recipeIDs()
    let store = try store(opening: ids.first)
    await store.send(.quantityIncreased) { $0.quantity = 2 }
    await store.send(.select(ids.first))
    await store.send(.select(ids.second)) {
      $0.selectedRecipeID = ids.second
      $0.quantity = 1
    }
  }

  @Test("a new catalog outcome resets it")
  func applyResets() async throws {
    let store = try store(opening: try recipeIDs().first)
    await store.send(.quantityIncreased) { $0.quantity = 2 }
    let result = try shipped()
    await store.send(.loadFinished(.success(result))) {
      $0.selectedRecipeID = nil
      $0.quantity = 1
    }
  }

  @Test(
    "a pending quantity is applied with the pending recipe, clamped, and cleared",
    arguments: [(3, 3), (0, 1), (9, 4)]
  )
  func pendingQuantity(seed: Int, shown: Int) throws {
    let id = try recipeIDs().first
    var state = CatalogFeature.State()
    state.pendingSelectionID = id
    state.pendingQuantity = seed
    state.apply(.success(try shipped()))
    #expect(state.selectedRecipeID == id)
    #expect(state.quantity == shown)
    #expect(state.pendingQuantity == nil)
    // It seeds that opening only.
    state.apply(.success(try shipped()))
    #expect(state.quantity == 1)
  }

  @Test("a pending quantity with a recipe the catalog lacks is dropped")
  func pendingQuantityWithoutRecipe() throws {
    var state = CatalogFeature.State()
    state.pendingSelectionID = UUID()
    state.pendingQuantity = 3
    state.apply(.success(try shipped()))
    #expect(state.selectedRecipeID == nil)
    #expect(state.quantity == 1)
    #expect(state.pendingQuantity == nil)
  }

  @Test("counts with no volume have an amount to multiply and no unit to choose")
  func countsOnly() {
    let lines = [
      RecipeIngredientLine(
        ingredientId: UUID(), amountQuarters: 4, unit: nil, preparation: "cube", optional: false
      )
    ]
    #expect(MeasureFormatter.hasAmount(lines: lines))
    #expect(!MeasureFormatter.hasVolume(lines: lines))
  }

  @Test("the quantity strings are the contract's")
  func copy() {
    #expect(Copy.Quantity.control == "Quantity")
    #expect(Copy.Quantity.decrease == "Decrease quantity")
    #expect(Copy.Quantity.increase == "Increase quantity")
    #expect((1...4).map(Copy.Quantity.value) == ["1 drink", "2 drinks", "3 drinks", "4 drinks"])
  }
}
