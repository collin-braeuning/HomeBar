import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

@MainActor
struct IngredientsFeatureTests {
  private func store(fixture: String) -> TestStoreOf<IngredientsFeature> {
    TestStore(initialState: IngredientsFeature.State()) {
      IngredientsFeature()
    } withDependencies: {
      $0.catalog = FixtureLoader.client(fixture: fixture)
    }
  }

  @Test("populated: loaded, ordered by normalised name")
  func populated() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load().ingredients
    let store = store(fixture: "valid-minimal.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.status = .loaded(IdentifiedArray(uniqueElements: IngredientsFeature.ordered(expected)))
    }
    #expect(!expected.isEmpty)
  }

  @Test("empty catalog reaches the empty state")
  func empty() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
  }

  @Test("unreadable catalog reaches the failed state, not the empty one")
  func unreadable() async {
    let store = store(fixture: "not-json.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.notJSON) }
  }

  @Test("a second appearance does not start a second load")
  func appearsOnce() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
    await store.send(.onAppear)
  }

  @Test("ordering follows filter-cases.json, Crème de Cassis before Creme Fraiche")
  func ordering() throws {
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("filter-cases.json"))
    let root = try #require(try JSONSerialization.jsonObject(with: data) as? [String: Any])
    let raw = try #require(root["ingredients"] as? [[String: Any]])
    let cases = try #require(root["cases"] as? [[String: Any]])
    let all = try #require(cases.first { $0["name"] as? String == "empty-category-set" })
    let expected = try #require(all["expectedNames"] as? [String])
    let ingredients = try raw.map { entry in
      Ingredient(
        id: try #require(UUID(uuidString: entry["id"] as? String ?? "")),
        name: try #require(entry["name"] as? String),
        category: try #require(IngredientCategory(rawValue: entry["category"] as? String ?? "")))
    }
    #expect(IngredientsFeature.ordered(ingredients.reversed()).map(\.name) == expected)
    #expect(IngredientsFeature.ordered(ingredients).map(\.name) == expected)
  }

  @Test("rows read name and category as one sentence-case label")
  func accessibilityLabel() {
    let ingredient = Ingredient(id: UUID(), name: "Bourbon", category: .spirit)
    #expect(ingredient.accessibilityLabel == "Bourbon, Spirit")
    #expect(IngredientCategory.allCases.map(\.displayName) == [
      "Spirit", "Liqueur", "Mixer", "Juice", "Syrup", "Bitters", "Garnish", "Other",
    ])
    #expect(IngredientCategory.spirit.rawValue == "spirit")
  }
}

@MainActor
struct RootFeatureTests {
  /// FR-025, at the state layer: switching destinations and back leaves both scroll
  /// positions and the recipe selection exactly as they were, and neither child resets.
  @Test("switching destinations preserves scroll positions and selection")
  func switchingPreservesState() async throws {
    let loaded = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let recipe = try #require(loaded.recipes.first)
    let ingredient = try #require(loaded.ingredients.first)

    let store = TestStore(initialState: RootFeature.State()) {
      RootFeature()
    } withDependencies: {
      $0.catalog = FixtureLoader.client(fixture: "valid-minimal.json")
      $0.diagnostics.recordSkip = { _ in }
      $0.diagnostics.recordIngredientSkip = { _ in }
      $0.diagnostics.recordFailure = { _ in }
    }
    store.exhaustivity = .off

    await store.send(.catalog(.onAppear))
    await store.receive(\.catalog.loadFinished)
    await store.send(.ingredients(.onAppear))
    await store.receive(\.ingredients.loadFinished)
    await store.send(.catalog(.select(recipe.id)))
    await store.send(.catalog(.scrolled(recipe.id)))
    await store.send(.ingredients(.scrolled(ingredient.id)))

    let before = store.state
    #expect(before.catalog.selectedRecipeID == recipe.id)

    await store.send(.destinationSelected(.ingredients))
    await store.send(.destinationSelected(.recipes))

    #expect(store.state.destination == .recipes)
    #expect(store.state.catalog == before.catalog)
    #expect(store.state.ingredients == before.ingredients)
    #expect(store.state.catalog.selectedRecipeID == recipe.id)
    #expect(store.state.catalog.scrolledID == recipe.id)
    #expect(store.state.ingredients.scrolledID == ingredient.id)
  }
}

/// The layout decision follows the reported fold (contracts/layout.md). Pixels are not
/// asserted here; merge gate 6 screenshots cover them.
struct IngredientGridPlanTests {
  @Test("an asymmetric fold splits where it is reported, not at the centre")
  func asymmetricFold() throws {
    let fold = CGRect(x: 500, y: 0, width: 40, height: 800)
    let plan = try #require(IngredientGridPlan.make(width: 1000, folds: [(fold, true)]))
    #expect(plan.leftWidth == 500)
    #expect(plan.rightWidth == 460)
    #expect(plan.gutter == 40)
    let off = CGRect(x: 300, y: 0, width: 24, height: 800)
    let other = try #require(IngredientGridPlan.make(width: 1000, folds: [(off, true)]))
    #expect(other.leftWidth == 300)
    #expect(other.rightWidth == 676)
    #expect(other.leftColumns == 1)
    #expect(other.rightColumns == 2)
  }

  @Test("an inactive, off-content or horizontal fold is ignored")
  func ignoredFolds() {
    let vertical = CGRect(x: 500, y: 0, width: 40, height: 800)
    #expect(IngredientGridPlan.make(width: 1000, folds: [(vertical, false)]) == nil)
    #expect(IngredientGridPlan.make(width: 400, folds: [(vertical, true)]) == nil)
    let horizontal = CGRect(x: 0, y: 400, width: 800, height: 40)
    #expect(IngredientGridPlan.make(width: 800, folds: [(horizontal, true)]) == nil)
    #expect(IngredientGridPlan.make(width: 800, folds: []) == nil)
  }

  @Test("the adaptive grid's column count matches the contract's table",
        arguments: [(400, 1), (600, 2), (900, 3), (1200, 4), (1333, 4)])
  func adaptiveColumnTable(width: Int, columns: Int) {
    #expect(IngredientGridPlan.adaptiveColumns(in: CGFloat(width)) == columns)
  }

  @Test("a window narrower than one cell still gets one column; a fold side gets none")
  func floorOfOneOnlyForTheAdaptiveGrid() {
    #expect(IngredientGridPlan.adaptiveColumns(in: 200) == 1)
    #expect(IngredientGridPlan.foldSideColumns(in: 200) == 0)
    #expect(IngredientGridPlan.minimumColumnWidth == 280)
    #expect(IngredientGridPlan.spacing == 12)
  }
}
