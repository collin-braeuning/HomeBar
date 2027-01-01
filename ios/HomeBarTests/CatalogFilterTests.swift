import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

extension TestStore where State == CatalogFeature.State, Action == CatalogFeature.Action {
  /// Turns the Favorites filter on or off through the sheet, as a person does. `closes` adds what
  /// "Show" is expected to change besides.
  @MainActor
  func showFavoritesOnly(_ isOn: Bool, closes: Bool = false) async {
    await send(.filtersOpened) { $0.sheet = SheetChoices(choices: $0.filter) }
    await send(.favoritesChoiceToggled) { $0.sheet?.choices.favoritesOnly = isOn }
    let scrolled = state.listTopRequest + 1
    await send(.showTapped) {
      $0.sheet = nil
      $0.filter.favoritesOnly = isOn
      $0.listTopRequest = scrolled
      if closes {
        $0.selectedRecipeID = nil
        $0.quantity = 1
        $0.focusRequest = nil
      }
    }
  }
}

private func shipped() throws -> CatalogLoadResult {
  try CatalogClient.decoding(loadCatalogData: {
    try Data(contentsOf: FixtureLoader.shippedCatalog)
  }).load()
}

private func recipeID(_ name: String) throws -> Recipe.ID {
  try #require(try shipped().recipes.first { $0.name == name }).id
}

private func ingredientID(_ name: String) throws -> Ingredient.ID {
  try #require(try shipped().ingredients.first { $0.name == name }).id
}

private func loadedState(
  twoPanes: Bool = false, selected: Recipe.ID? = nil, filter: RecipeFilter = RecipeFilter()
) throws -> CatalogFeature.State {
  var state = CatalogFeature.State()
  state.apply(.success(try shipped()))
  state.showsTwoPanes = twoPanes
  state.selectedRecipeID = selected
  state.filter = filter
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

/// The filters and their sheet at the state layer (REC-023, REC-026, 015 data-model.md).
@MainActor
struct CatalogFilterTests {
  @Test("the sheet opens with what is on, and only over a loaded list")
  func opens() async throws {
    let unloaded = store(CatalogFeature.State())
    await unloaded.send(.filtersOpened)

    let chosen = RecipeFilter(favoritesOnly: true, liquors: ["Gin"])
    let loaded = store(try loadedState(filter: chosen))
    await loaded.send(.filtersOpened) { $0.sheet = SheetChoices(choices: chosen) }
    // Opening it again keeps what is being chosen.
    await loaded.send(.liquorChoiceToggled("Vodka")) { $0.sheet?.choices.liquors = ["Gin", "Vodka"] }
    await loaded.send(.filtersOpened)
  }

  @Test("choices change the sheet only, until Show applies them")
  func show() async throws {
    let mint = try ingredientID("Mint")
    let store = store(try loadedState())
    await store.send(.filtersOpened) { $0.sheet = SheetChoices(choices: RecipeFilter()) }
    await store.send(.liquorChoiceToggled("Whiskey")) { $0.sheet?.choices.liquors = ["Whiskey"] }
    #expect(store.state.shownCount == 14)
    await store.send(.liquorChoiceToggled("Gin")) { $0.sheet?.choices.liquors = ["Whiskey", "Gin"] }
    #expect(store.state.shownCount == 41)
    await store.send(.ingredientChoiceToggled(mint)) { $0.sheet?.choices.ingredients = [mint] }
    await store.send(.ingredientChoiceToggled(mint)) { $0.sheet?.choices.ingredients = [] }
    #expect(store.state.listedRecipes.count == 105)
    await store.send(.showTapped) {
      $0.filter.liquors = ["Whiskey", "Gin"]
      $0.sheet = nil
      $0.listTopRequest = 1
    }
    #expect(store.state.listedRecipes.count == 41)
    #expect(store.state.filter.count == 2)
  }

  @Test("Show with nothing changed keeps the list's place")
  func showUnchanged() async throws {
    let store = store(try loadedState())
    await store.send(.filtersOpened) { $0.sheet = SheetChoices(choices: RecipeFilter()) }
    await store.send(.showTapped) { $0.sheet = nil }
  }

  @Test("Cancel, or dismissing the sheet, drops the choices")
  func dismiss() async throws {
    let store = store(try loadedState())
    await store.send(.filtersOpened) { $0.sheet = SheetChoices(choices: RecipeFilter()) }
    await store.send(.favoritesChoiceToggled) { $0.sheet?.choices.favoritesOnly = true }
    await store.send(.sheetDismissed) { $0.sheet = nil }
    #expect(!store.state.filter.isOn)
  }

  @Test("Clear all turns everything off in the sheet, which stays open and keeps its search")
  func clearAll() async throws {
    let chosen = RecipeFilter(favoritesOnly: true, liquors: ["Gin"])
    let store = store(try loadedState(filter: chosen))
    await store.send(.filtersOpened) { $0.sheet = SheetChoices(choices: chosen) }
    await store.send(.ingredientQueryChanged("rum")) { $0.sheet?.query = "rum" }
    await store.send(.choicesCleared) { $0.sheet?.choices = RecipeFilter() }
    #expect(store.state.filter == chosen)
  }

  @Test("the sheet's search narrows its ingredients only, and is empty when it opens again (REC-091)")
  func ingredientSearch() async throws {
    let mint = try ingredientID("Mint")
    let store = store(try loadedState())
    await store.send(.filtersOpened) { $0.sheet = SheetChoices(choices: RecipeFilter()) }
    #expect(store.state.offeredIngredients.count == 134)
    await store.send(.ingredientChoiceToggled(mint)) { $0.sheet?.choices.ingredients = [mint] }
    let count = store.state.shownCount
    await store.send(.ingredientQueryChanged("RUM")) { $0.sheet?.query = "RUM" }
    #expect(store.state.offeredIngredients.count == 8)
    #expect(!store.state.offeredIngredients.contains { $0.id == mint })
    // What it hides stays chosen, and neither the number nor the liquors change.
    #expect(store.state.shownCount == count)
    #expect(store.state.offeredLiquors.count == 10)
    await store.send(.ingredientQueryChanged("zzz")) { $0.sheet?.query = "zzz" }
    #expect(store.state.offeredIngredients.isEmpty)
    await store.send(.sheetDismissed) { $0.sheet = nil }
    await store.send(.filtersOpened) { $0.sheet = SheetChoices(choices: RecipeFilter()) }
    #expect(store.state.offeredIngredients.count == 134)
  }

  @Test(
    "every sheet event is ignored while the sheet is closed",
    arguments: [
      CatalogFeature.Action.favoritesChoiceToggled, .liquorChoiceToggled("Gin"),
      .ingredientChoiceToggled(UUID()), .ingredientQueryChanged("a"), .choicesCleared, .showTapped,
      .sheetDismissed
    ]
  )
  func closed(action: CatalogFeature.Action) async throws {
    let store = store(try loadedState())
    await store.send(action)
  }

  @Test("Clear filters turns every filter off and starts the list at its top")
  func clearFilters() async throws {
    let store = store(try loadedState(filter: RecipeFilter(liquors: ["Gin"])))
    await store.send(.filtersCleared) {
      $0.filter = RecipeFilter()
      $0.listTopRequest = 1
    }
    await store.send(.filtersCleared)
  }

  @Test("Show closes a recipe it takes off the list only beside the list (REC-026)", arguments: [false, true])
  func showAndOpenRecipe(twoPanes: Bool) async throws {
    let negroni = try recipeID("Negroni")
    let store = store(try loadedState(twoPanes: twoPanes, selected: negroni))
    store.exhaustivity = .off
    await store.send(.filtersOpened)
    await store.send(.liquorChoiceToggled("Whiskey"))
    await store.send(.showTapped)
    #expect(store.state.selectedRecipeID == (twoPanes ? nil : negroni))
    // Clearing restores nothing.
    await store.send(.filtersCleared)
    #expect(store.state.selectedRecipeID == (twoPanes ? nil : negroni))
  }

  @Test("Clear filters never closes the open recipe", arguments: [false, true])
  func clearKeepsRecipe(twoPanes: Bool) async throws {
    let negroni = try recipeID("Negroni")
    let store = store(
      try loadedState(twoPanes: twoPanes, selected: negroni, filter: RecipeFilter(liquors: ["Gin"]))
    )
    store.exhaustivity = .off
    await store.send(.filtersCleared)
    #expect(store.state.selectedRecipeID == negroni)
  }

  @Test("a favorite that changes while the sheet is open changes the Show number")
  func favoriteChangesNumber() async throws {
    let negroni = try recipeID("Negroni")
    let store = store(try loadedState())
    store.exhaustivity = .off
    await store.send(.filtersOpened)
    await store.send(.favoritesChoiceToggled)
    #expect(store.state.shownCount == 0)
    await store.send(.preferencesChanged(favorites: [negroni], unit: nil))
    #expect(store.state.shownCount == 1)
  }

  @Test("the filters and search last through a visit to Ingredients and a change of width (REC-023)")
  func lasts() async throws {
    let chosen = RecipeFilter(liquors: ["Gin"])
    var state = RootFeature.State()
    state.catalog = try loadedState(filter: chosen)
    let store = TestStore(initialState: state) { RootFeature() }
    await store.send(.catalog(.searchChanged("gin"))) {
      $0.catalog.search = "gin"
      $0.catalog.listTopRequest = 1
    }
    await store.send(.catalog(.filtersOpened)) { $0.catalog.sheet = SheetChoices(choices: chosen) }
    await store.send(.destinationSelected(.ingredients)) { $0.destination = .ingredients }
    await store.send(.destinationSelected(.recipes)) { $0.destination = .recipes }
    await store.send(.catalog(.paneCountChanged(twoPanes: true))) { $0.catalog.showsTwoPanes = true }
    #expect(store.state.catalog.filter == chosen)
    #expect(store.state.catalog.search == "gin")
    #expect(store.state.catalog.sheet?.choices == chosen)
  }

  @Test("the list's search narrows as it is typed, and starts the list at its top (REC-095, REC-096)")
  func search() async throws {
    let store = store(try loadedState())
    await store.send(.searchChanged("SOUR")) {
      $0.search = "SOUR"
      $0.listTopRequest = 1
    }
    #expect(store.state.listedRecipes.count == 4)
    #expect(store.state.narrowingText == "Showing 4 of 105 recipes")
    // The same text again moves nothing.
    await store.send(.searchChanged("SOUR"))
    await store.send(.searchChanged("campari")) {
      $0.search = "campari"
      $0.listTopRequest = 2
    }
    #expect(store.state.nothingListed == .noMatches)
    // Text that normalises to empty is no search.
    await store.send(.searchChanged("  ")) {
      $0.search = "  "
      $0.listTopRequest = 3
    }
    #expect(store.state.listedRecipes.count == 105)
    #expect(store.state.narrowingText == nil)
  }

  @Test("Show counts the search, which the sheet neither shows nor clears (REC-096)")
  func searchAndSheet() async throws {
    let store = store(try loadedState())
    store.exhaustivity = .off
    await store.send(.searchChanged("sour"))
    await store.send(.filtersOpened)
    #expect(store.state.sheet?.query == "")
    #expect(store.state.shownCount == 4)
    await store.send(.ingredientQueryChanged("rum"))
    await store.send(.choicesCleared)
    #expect(store.state.search == "sour")
    await store.send(.showTapped)
    #expect(store.state.search == "sour")
    // The search is not one of the Filter button's count.
    #expect(store.state.filter.count == 0)
  }

  @Test("Clear filters empties the search too (REC-094)")
  func clearSearch() async throws {
    var state = try loadedState()
    state.search = "sour"
    let store = store(state)
    await store.send(.filtersCleared) {
      $0.search = ""
      $0.listTopRequest = 1
    }
  }

  @Test("a search closes a recipe it hides only beside the list (REC-026)", arguments: [false, true])
  func searchAndOpenRecipe(twoPanes: Bool) async throws {
    let negroni = try recipeID("Negroni")
    let store = store(try loadedState(twoPanes: twoPanes, selected: negroni))
    store.exhaustivity = .off
    await store.send(.searchChanged("neg"))
    #expect(store.state.selectedRecipeID == negroni)
    await store.send(.searchChanged("sour"))
    #expect(store.state.selectedRecipeID == (twoPanes ? nil : negroni))
    await store.send(.filtersCleared)
    #expect(store.state.selectedRecipeID == (twoPanes ? nil : negroni))
  }

  @Test("the filter strings are the contract's")
  func copy() {
    #expect(Copy.Filters.button == "Filter")
    #expect(Copy.Filters.noneOn == "None on")
    #expect(Copy.Filters.on(3) == "3 on")
    #expect(Copy.Filters.narrowing(visible: 3, total: 105) == "Showing 3 of 105 recipes")
    #expect(Copy.Filters.show(0) == "Show 0 drinks")
    #expect(Copy.Filters.show(1) == "Show 1 drink")
    #expect(Copy.Filters.show(14) == "Show 14 drinks")
    #expect(Copy.Filters.liquor("Gin") == "Gin, liquor")
    #expect(Copy.Filters.ingredient("Gin") == "Gin, ingredient")
    #expect(Copy.Filters.listSearchPrompt == "Search recipes")
  }
}
