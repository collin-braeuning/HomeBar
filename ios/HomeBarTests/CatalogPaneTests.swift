import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

private func shipped() throws -> CatalogLoadResult {
  try CatalogClient.decoding(loadCatalogData: {
    try Data(contentsOf: FixtureLoader.shippedCatalog)
  }).load()
}

private func recipeID(_ name: String) throws -> Recipe.ID {
  try #require(try shipped().recipes.first { $0.name == name }).id
}

private func loadedState(
  twoPanes: Bool,
  selected: Recipe.ID? = nil,
  quantity: Int = 1,
  favorites: Set<Recipe.ID> = [],
  favoritesOnly: Bool = false
) throws -> CatalogFeature.State {
  var state = CatalogFeature.State()
  state.apply(.success(try shipped()))
  state.showsTwoPanes = twoPanes
  state.selectedRecipeID = selected
  state.quantity = quantity
  state.favorites = favorites
  state.favoritesOnly = favoritesOnly
  return state
}

@MainActor
private func store(_ state: CatalogFeature.State) -> TestStoreOf<CatalogFeature> {
  TestStore(initialState: state) {
    CatalogFeature()
  } withDependencies: {
    var client = RecipePreferencesClient.testValue
    client.setFavorite = { _, _ in }
    $0.recipePreferences = client
    $0.diagnostics = FixtureLoader.silentDiagnostics
  }
}

/// The open recipe beside the list, or on a screen of its own: what changes with the pane count.
@MainActor
struct CatalogPaneTests {
  @Test("nothing reports two panes until a view does")
  func startsWithOnePane() {
    let state = CatalogFeature.State()
    #expect(!state.showsTwoPanes)
    #expect(state.focusRequest == nil)
  }

  @Test(
    "a pane count change keeps the selection and quantity, listed or not", arguments: [false, true]
  )
  func paneCountKeepsSelection(hiddenByFilter: Bool) async throws {
    let negroni = try recipeID("Negroni")
    let store = store(
      try loadedState(
        twoPanes: false, selected: negroni, quantity: 3, favoritesOnly: hiddenByFilter
      )
    )
    await store.send(.paneCountChanged(twoPanes: true)) { $0.showsTwoPanes = true }
    await store.send(.paneCountChanged(twoPanes: true))
    await store.send(.paneCountChanged(twoPanes: false)) { $0.showsTwoPanes = false }
    #expect(store.state.selectedRecipeID == negroni)
    #expect(store.state.quantity == 3)
    #expect(store.state.focusRequest == nil)
  }

  @Test("with two panes, turning the filter on closes a recipe it stops listing")
  func filterOnClosesWithTwoPanes() async throws {
    let negroni = try recipeID("Negroni")
    var state = try loadedState(twoPanes: true, selected: negroni, quantity: 3)
    state.focusRequest = negroni
    let store = store(state)
    await store.send(.favoritesFilterToggled) {
      $0.favoritesOnly = true
      $0.selectedRecipeID = nil
      $0.quantity = 1
      $0.focusRequest = nil
    }
    // Turning it off restores nothing.
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = false }
    #expect(store.state.selectedRecipeID == nil)
  }

  @Test("with two panes, turning the filter on keeps a favorite open")
  func filterOnKeepsFavorite() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(
      try loadedState(twoPanes: true, selected: negroni, quantity: 3, favorites: [negroni])
    )
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = true }
    #expect(store.state.selectedRecipeID == negroni)
    #expect(store.state.quantity == 3)
  }

  @Test("with one pane, turning the filter on keeps the recipe open (REC-026)")
  func filterOnKeepsWithOnePane() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(try loadedState(twoPanes: false, selected: negroni, quantity: 3))
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = true }
    #expect(store.state.selectedRecipeID == negroni)
    #expect(store.state.quantity == 3)
  }

  @Test("with two panes, unfavoriting the open recipe under the filter closes it")
  func unfavoriteClosesWithTwoPanes() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(
      try loadedState(
        twoPanes: true, selected: negroni, quantity: 3, favorites: [negroni], favoritesOnly: true
      )
    )
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = []
      $0.unsaved = [.favorite(negroni)]
      $0.selectedRecipeID = nil
      $0.quantity = 1
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    // Favoriting it again, or turning the filter off, restores nothing.
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = [negroni]
      $0.unsaved = [.favorite(negroni)]
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = false }
    #expect(store.state.selectedRecipeID == nil)
  }

  @Test(
    "unfavoriting the open recipe keeps it with one pane, or with the filter off",
    arguments: [(false, true), (true, false), (false, false)]
  )
  func unfavoriteKeeps(twoPanes: Bool, favoritesOnly: Bool) async throws {
    let negroni = try recipeID("Negroni")
    let store = store(
      try loadedState(
        twoPanes: twoPanes, selected: negroni, quantity: 3,
        favorites: [negroni], favoritesOnly: favoritesOnly
      )
    )
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = []
      $0.unsaved = [.favorite(negroni)]
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    #expect(store.state.selectedRecipeID == negroni)
    #expect(store.state.quantity == 3)
  }

  @Test("a recipe the filter already hid stays open through everything but the filter turned on")
  func hiddenRecipeSurvives() async throws {
    let negroni = try recipeID("Negroni")
    let daiquiri = try recipeID("Daiquiri")
    // Opened with one pane under the filter, then the window widened.
    let store = store(
      try loadedState(
        twoPanes: false, selected: negroni, quantity: 3,
        favorites: [daiquiri], favoritesOnly: true
      )
    )
    await store.send(.paneCountChanged(twoPanes: true)) { $0.showsTwoPanes = true }
    await store.send(.favoriteTapped(daiquiri)) {
      $0.favorites = []
      $0.unsaved = [.favorite(daiquiri)]
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    await store.send(.preferencesChanged(favorites: [daiquiri], unit: nil)) {
      $0.favorites = [daiquiri]
    }
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = false }
    #expect(store.state.selectedRecipeID == negroni)
    #expect(store.state.quantity == 3)
  }

  @Test("favoriting then unfavoriting a hidden open recipe closes it: it left the list")
  func relistedRecipeCloses() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(
      try loadedState(twoPanes: true, selected: negroni, quantity: 3, favoritesOnly: true)
    )
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = [negroni]
      $0.unsaved = [.favorite(negroni)]
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = []
      $0.unsaved = [.favorite(negroni)]
      $0.selectedRecipeID = nil
      $0.quantity = 1
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
  }

  @Test("what the store emits never closes the open recipe")
  func emissionsKeepSelection() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(
      try loadedState(
        twoPanes: true, selected: negroni, quantity: 3, favorites: [negroni], favoritesOnly: true
      )
    )
    await store.send(.preferencesChanged(favorites: [], unit: nil)) { $0.favorites = [] }
    #expect(store.state.selectedRecipeID == negroni)
    #expect(store.state.quantity == 3)
  }
}

/// The request for the screen reader's focus.
extension CatalogPaneTests {
  @Test("with two panes, selecting a different recipe asks for focus, until it is taken")
  func focusRequested() async throws {
    let negroni = try recipeID("Negroni")
    let daiquiri = try recipeID("Daiquiri")
    let store = store(try loadedState(twoPanes: true))
    await store.send(.select(negroni)) {
      $0.selectedRecipeID = negroni
      $0.focusRequest = negroni
    }
    await store.send(.select(daiquiri)) {
      $0.selectedRecipeID = daiquiri
      $0.focusRequest = daiquiri
    }
    await store.send(.focusTaken) { $0.focusRequest = nil }
    // The same recipe again asks for nothing.
    await store.send(.select(daiquiri))
  }

  @Test("a reselect, or reporting two panes again, leaves a request that has not been taken")
  func requestWaits() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(try loadedState(twoPanes: true))
    await store.send(.select(negroni)) {
      $0.selectedRecipeID = negroni
      $0.focusRequest = negroni
    }
    await store.send(.select(negroni))
    await store.send(.paneCountChanged(twoPanes: true))
    #expect(store.state.focusRequest == negroni)
  }

  @Test("going to one pane drops a request not yet taken, and widening again does not restore it")
  func foldDropsRequest() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(try loadedState(twoPanes: true))
    await store.send(.select(negroni)) {
      $0.selectedRecipeID = negroni
      $0.focusRequest = negroni
    }
    await store.send(.quantityIncreased) { $0.quantity = 2 }
    await store.send(.paneCountChanged(twoPanes: false)) {
      $0.showsTwoPanes = false
      $0.focusRequest = nil
    }
    await store.send(.paneCountChanged(twoPanes: true)) { $0.showsTwoPanes = true }
    #expect(store.state.focusRequest == nil)
    #expect(store.state.selectedRecipeID == negroni)
    #expect(store.state.quantity == 2)
  }

  @Test("one pane never asks for focus, and widening afterwards does not either")
  func noFocusWithOnePane() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(try loadedState(twoPanes: false))
    await store.send(.select(negroni)) { $0.selectedRecipeID = negroni }
    await store.send(.paneCountChanged(twoPanes: true)) { $0.showsTwoPanes = true }
    await store.send(.select(negroni))
  }

  @Test("the request clears when the selection changes or clears")
  func requestClears() async throws {
    let negroni = try recipeID("Negroni")
    let daiquiri = try recipeID("Daiquiri")
    let store = store(try loadedState(twoPanes: true))
    await store.send(.select(negroni)) {
      $0.selectedRecipeID = negroni
      $0.focusRequest = negroni
    }
    await store.send(.deselect) {
      $0.selectedRecipeID = nil
      $0.focusRequest = nil
    }
    await store.send(.select(negroni)) {
      $0.selectedRecipeID = negroni
      $0.focusRequest = negroni
    }
    // With one pane a different selection asks for nothing.
    await store.send(.paneCountChanged(twoPanes: false)) {
      $0.showsTwoPanes = false
      $0.focusRequest = nil
    }
    await store.send(.select(daiquiri)) { $0.selectedRecipeID = daiquiri }
  }

  @Test("a catalog that arrives clears the request with the selection")
  func loadClearsRequest() async throws {
    let negroni = try recipeID("Negroni")
    var state = try loadedState(twoPanes: true, selected: negroni)
    state.focusRequest = negroni
    let store = store(state)
    await store.send(.loadFinished(.failure(.unreadable))) {
      $0.ingredients = []
      $0.status = .failed(.unreadable)
      $0.selectedRecipeID = nil
      $0.focusRequest = nil
    }
  }

  @Test("a start recipe opens without asking for focus")
  func startRecipe() async throws {
    let negroni = try recipeID("Negroni")
    let result = try shipped()
    var state = CatalogFeature.State()
    state.showsTwoPanes = true
    state.pendingSelectionID = negroni
    let store = store(state)
    await store.send(.loadFinished(.success(result))) {
      $0.ingredients = IdentifiedArray(uniqueElements: result.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: result.recipes))
      $0.selectedRecipeID = negroni
      $0.pendingSelectionID = nil
    }
    #expect(store.state.focusRequest == nil)
  }
}
