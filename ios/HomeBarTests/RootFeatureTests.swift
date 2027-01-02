import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

@MainActor
struct RootFeatureTests {
  /// SHL-004, at the state layer: switching destinations and back leaves the recipe selection
  /// exactly as it was, and neither child resets. Scroll position is view state that `TabView`
  /// keeps (SHL-005; why: 002 research R10), so it has no store value to assert here.
  @Test("switching destinations preserves selection and both destinations' state")
  func switchingPreservesState() async throws {
    let loaded = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let recipe = try #require(loaded.recipes.first)

    let store = TestStore(initialState: RootFeature.State()) {
      RootFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: "valid-minimal.json", diagnostics: FixtureLoader.silentDiagnostics
      )
    }
    store.exhaustivity = .off

    await store.send(.catalog(.onAppear))
    await store.receive(\.catalog.loadFinished)
    await store.send(.ingredients(.onAppear))
    await store.send(.catalog(.select(recipe.id)))

    let before = store.state
    #expect(before.catalog.selectedRecipeID == recipe.id)

    await store.send(.destinationSelected(.ingredients))
    await store.send(.destinationSelected(.recipes))

    #expect(store.state.destination == .recipes)
    #expect(store.state.catalog == before.catalog)
    #expect(store.state.ingredients == before.ingredients)
    #expect(store.state.catalog.selectedRecipeID == recipe.id)
  }

  @Test("going to Ingredients and back keeps the recipe and its quantity, and asks for no focus")
  func recipeAndQuantitySurviveDestinationSwitch() async throws {
    let loaded = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let recipe = try #require(loaded.recipes.first)
    var state = RootFeature.State()
    state.catalog.apply(.success(loaded))
    state.catalog.showsTwoPanes = true
    let store = TestStore(initialState: state) { RootFeature() }
    store.exhaustivity = .off

    await store.send(.catalog(.select(recipe.id)))
    await store.send(.catalog(.focusTaken))
    await store.send(.catalog(.quantityIncreased))
    await store.send(.destinationSelected(.ingredients))
    await store.send(.destinationSelected(.recipes))

    #expect(store.state.catalog.selectedRecipeID == recipe.id)
    #expect(store.state.catalog.quantity == 2)
    #expect(store.state.catalog.focusRequest == nil)
  }

  /// PAN-034 and SHL-004 (002 SC-010, T098). Holds today because the criteria live in the store; this
  /// pins that, so view-scoped state would fail here rather than diverge from Android silently.
  @Test("search, category and owned-only survive a destination switch and back")
  func criteriaSurviveDestinationSwitch() async throws {
    let store = TestStore(initialState: RootFeature.State()) {
      RootFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: "valid-minimal.json", diagnostics: FixtureLoader.silentDiagnostics
      )
    }
    store.exhaustivity = .off

    await store.send(.ingredients(.onAppear))
    await store.receive(\.ingredients.loadFinished)
    await store.send(.ingredients(.queryChanged("lime")))
    await store.send(.ingredients(.categoryToggled(.garnish)))
    await store.send(.ingredients(.ownedOnlyChanged(true)))
    let set = FilterCriteria(query: "lime", categories: [.garnish], ownedOnly: true)
    #expect(store.state.ingredients.criteria == set)

    await store.send(.destinationSelected(.recipes))
    #expect(store.state.destination == .recipes)
    await store.send(.destinationSelected(.ingredients))

    #expect(store.state.ingredients.criteria.query == "lime")
    #expect(store.state.ingredients.criteria.categories == [.garnish])
    #expect(store.state.ingredients.criteria.ownedOnly)
    #expect(store.state.ingredients.criteria == set)
  }

  @Test("both destinations share one read")
  func bothDestinationsShareOneRead() async throws {
    let expected = try FixtureLoader.client(fixture: "malformed-ingredient.json").load()
    let recipe = try #require(expected.recipes.first)
    let reads = LockIsolated(0)
    let skips = LockIsolated<[SkipRecord]>([])
    let ingredientSkips = LockIsolated<[IngredientSkipRecord]>([])
    let store = TestStore(initialState: RootFeature.State()) {
      RootFeature()
    } withDependencies: {
      $0.sharedCatalog = .loadingOnce(
        client: FixtureLoader.countingClient(fixture: "malformed-ingredient.json", reads: reads),
        diagnostics: DiagnosticsClient(
          recordSkip: { skip in skips.withValue { $0.append(skip) } },
          recordIngredientSkip: { skip in ingredientSkips.withValue { $0.append(skip) } },
          recordFailure: { _ in }
        )
      )
    }
    store.exhaustivity = .off

    await store.send(.catalog(.onAppear))
    await store.receive(\.catalog.loadFinished)
    await store.send(.destinationSelected(.ingredients))
    await store.send(.ingredients(.onAppear))
    // Loaded in that step, with nothing received.
    let loaded = IngredientsFeature.State.Status.loaded(
      IdentifiedArray(uniqueElements: IngredientsFeature.ordered(expected.ingredients))
    )
    #expect(store.state.ingredients.status == loaded)

    // Switches 2 through 10, each view appearing again as it would on screen.
    for index in 2...10 {
      if index.isMultiple(of: 2) {
        await store.send(.destinationSelected(.recipes))
        await store.send(.catalog(.onAppear))
        await store.send(.catalog(.select(recipe.id)))
        #expect(store.state.catalog.selectedRecipeID == recipe.id)
        await store.send(.catalog(.deselect))
      } else {
        await store.send(.destinationSelected(.ingredients))
        await store.send(.ingredients(.onAppear))
      }
    }

    #expect(reads.value == 1)
    #expect(ingredientSkips.value.count == 1)
    #expect(skips.value.count == 1)
  }

  @Test("a failed read fails both destinations and is reported once")
  func failedReadFailsBothDestinations() async {
    let failures = LockIsolated<[String]>([])
    let store = TestStore(initialState: RootFeature.State()) {
      RootFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: "not-json.json",
        diagnostics: DiagnosticsClient(
          recordSkip: { _ in }, recordIngredientSkip: { _ in },
          recordFailure: { failure in failures.withValue { $0.append(failure.cause) } }
        )
      )
    }
    store.exhaustivity = .off

    await store.send(.catalog(.onAppear))
    await store.receive(\.catalog.loadFinished)
    await store.send(.ingredients(.onAppear))

    #expect(store.state.catalog.status == .failed(.notJSON))
    #expect(store.state.ingredients.status == .failed(.notJSON))
    #expect(failures.value.count == 1)
  }

  @Test("going to Settings and back changes nothing in the other two (SHL-004)")
  func settingsKeepsTheOthers() async throws {
    let loaded = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let recipe = try #require(loaded.recipes.first)
    var state = RootFeature.State()
    state.catalog.apply(.success(loaded))
    state.catalog.selectedRecipeID = recipe.id
    state.catalog.search = "neg"
    state.ingredients.criteria.query = "lime"
    let store = TestStore(initialState: state) { RootFeature() }

    await store.send(.destinationSelected(.settings)) { $0.destination = .settings }
    await store.send(.destinationSelected(.ingredients)) { $0.destination = .ingredients }
    await store.send(.destinationSelected(.settings)) { $0.destination = .settings }
    await store.send(.destinationSelected(.recipes)) { $0.destination = .recipes }
    #expect(store.state.catalog == state.catalog)
    #expect(store.state.ingredients == state.ingredients)
    #expect(store.state.settings == state.settings)
  }

  @Test("a failed catalog doesn't change Settings")
  func failedCatalogLeavesSettings() async {
    let store = TestStore(initialState: RootFeature.State()) {
      RootFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: "not-json.json", diagnostics: FixtureLoader.silentDiagnostics
      )
    }
    store.exhaustivity = .off
    let before = store.state.settings

    await store.send(.catalog(.onAppear))
    await store.receive(\.catalog.loadFinished)
    await store.send(.destinationSelected(.settings))

    #expect(store.state.catalog.status == .failed(.notJSON))
    #expect(store.state.destination == .settings)
    #expect(store.state.settings == before)
  }
}
