import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

private let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")!

private struct WriteError: Error {}

private func shipped() throws -> CatalogLoadResult {
  try CatalogClient.decoding(loadCatalogData: {
    try Data(contentsOf: FixtureLoader.shippedCatalog)
  }).load()
}

private func recipe(_ name: String) throws -> Recipe {
  try #require(try shipped().recipes.first { $0.name == name })
}

private func loadedState() throws -> CatalogFeature.State {
  var state = CatalogFeature.State()
  state.apply(.success(try shipped()))
  return state
}

@MainActor
private func store(
  _ preferences: RecipePreferencesClient,
  state: CatalogFeature.State? = nil,
  failures: LockIsolated<[String]> = LockIsolated([])
) throws -> TestStoreOf<CatalogFeature> {
  let initial = try state ?? loadedState()
  return TestStore(initialState: initial) {
    CatalogFeature()
  } withDependencies: {
    var diagnostics = FixtureLoader.silentDiagnostics
    diagnostics.recordPreferencesFailure = { operation, type in
      failures.withValue { $0.append("\(operation):\(type)") }
    }
    $0.diagnostics = diagnostics
    $0.recipePreferences = preferences
  }
}

/// Favorite writes that each wait until the test lets them go. One gate per recipe.
private struct Gates {
  private let streams: [UUID: (AsyncStream<Bool>, AsyncStream<Bool>.Continuation)]

  init(_ ids: [UUID]) {
    streams = Dictionary(
      uniqueKeysWithValues: ids.map { ($0, AsyncStream.makeStream(of: Bool.self)) }
    )
  }

  func finish(_ id: UUID, succeeding: Bool = true) {
    streams[id]!.1.yield(succeeding)
  }

  func client() -> RecipePreferencesClient {
    var client = RecipePreferencesClient.testValue
    client.setFavorite = { id, _ in
      for await succeeds in streams[id]!.0 {
        guard succeeds else { throw WriteError() }
        return
      }
      throw CancellationError()
    }
    return client
  }
}

/// Favorites at the state layer (REC-038, REC-063): a heart applies at once, one write per recipe.
@MainActor
struct CatalogFavoritesTests {
  @Test("a tap favorites at once and writes the desired state once; another takes it back")
  func tap() async throws {
    let writes = LockIsolated<[Bool]>([])
    var client = RecipePreferencesClient.testValue
    client.setFavorite = { _, favorite in writes.withValue { $0.append(favorite) } }
    let id = try recipe("Negroni").id
    let store = try store(client)
    await store.send(.favoriteTapped(id)) {
      $0.favorites = [id]
      $0.unsaved = [.favorite(id)]
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    await store.send(.favoriteTapped(id)) {
      $0.favorites = []
      $0.unsaved = [.favorite(id)]
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    #expect(writes.value == [true, false])
  }

  @Test("two quick taps leave the last state, shown and saved, with nothing reported")
  func lastTapWins() async throws {
    let preferences = RecipePreferencesClient.inMemory(owner: owner)
    let failures = LockIsolated<[String]>([])
    let id = try recipe("Negroni").id
    let store = try store(preferences, failures: failures)
    store.exhaustivity = .off
    await store.send(.favoriteTapped(id))
    await store.send(.favoriteTapped(id))
    await store.finish()
    #expect(store.state.favorites.isEmpty)
    #expect(try await preferences.favorites().isEmpty)
    #expect(failures.value.isEmpty)
  }

  @Test("a failed write keeps the heart and reports once; what is saved next leaves it alone")
  func failedWriteKeepsHeart() async throws {
    var client = RecipePreferencesClient.testValue
    client.setFavorite = { _, _ in throw WriteError() }
    let failures = LockIsolated<[String]>([])
    let id = try recipe("Negroni").id
    let store = try store(client, failures: failures)
    await store.send(.favoriteTapped(id)) {
      $0.favorites = [id]
      $0.unsaved = [.favorite(id)]
    }
    await store.finish()
    #expect(failures.value == ["write:WriteError"])
    // The unit is saved, and the store emits it without the favorite.
    await store.send(.preferencesChanged(favorites: [], unit: .parts)) { $0.unit = .parts }
    #expect(store.state.favorites == [id])
  }

  @Test("with two recipes in flight, one failure keeps both hearts and only its own stays unsaved")
  func oneOfTwoFails() async throws {
    let negroni = try recipe("Negroni").id
    let daiquiri = try recipe("Daiquiri").id
    let gates = Gates([negroni, daiquiri])
    let failures = LockIsolated<[String]>([])
    let store = try store(gates.client(), failures: failures)
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = [negroni]
      $0.unsaved = [.favorite(negroni)]
    }
    await store.send(.favoriteTapped(daiquiri)) {
      $0.favorites = [negroni, daiquiri]
      $0.unsaved = [.favorite(negroni), .favorite(daiquiri)]
    }
    gates.finish(negroni, succeeding: false)
    gates.finish(daiquiri)
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [.favorite(negroni)] }
    await store.finish()
    #expect(store.state.favorites == [negroni, daiquiri])
    #expect(failures.value == ["write:WriteError"])
  }

  @Test("an emission leaves a recipe in flight as shown and updates every other")
  func emissionDuringWrite() async throws {
    let negroni = try recipe("Negroni").id
    let daiquiri = try recipe("Daiquiri").id
    let gates = Gates([negroni])
    let store = try store(gates.client())
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = [negroni]
      $0.unsaved = [.favorite(negroni)]
    }
    // The store does not have the Negroni yet, and has a Daiquiri and a unit.
    await store.send(.preferencesChanged(favorites: [daiquiri], unit: .milliliters)) {
      $0.favorites = [negroni, daiquiri]
      $0.unit = .milliliters
    }
    gates.finish(negroni)
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    await store.send(.preferencesChanged(favorites: [daiquiri, negroni], unit: .milliliters))
  }

  @Test("an unfavorite that could not be saved stays off when the store still has it")
  func failedUnfavorite() async throws {
    let negroni = try recipe("Negroni").id
    let gates = Gates([negroni])
    let store = try store(gates.client())
    await store.send(.preferencesChanged(favorites: [negroni], unit: nil)) { $0.favorites = [negroni] }
    await store.send(.favoriteTapped(negroni)) {
      $0.favorites = []
      $0.unsaved = [.favorite(negroni)]
    }
    gates.finish(negroni, succeeding: false)
    await store.finish()
    await store.send(.preferencesChanged(favorites: [negroni], unit: nil))
    #expect(store.state.favorites.isEmpty)
  }

  @Test("a tap for a recipe that did not load does nothing")
  func unknownTap() async throws {
    let store = try store(.testValue)
    await store.send(.favoriteTapped(UUID()))
  }
}

/// REC-023 to REC-025: the filter over the list.
@MainActor
struct CatalogFavoritesFilterTests {
  @Test("the filter narrows each group in 004's order and hides the empty ones")
  func filterGroups() throws {
    let result = try shipped()
    var state = try loadedState()
    state.owned = Set(
      result.ingredients.filter { ["Gin", "Campari", "Sweet vermouth"].contains($0.name) }.map(\.id)
    )
    let match = try #require(state.match)
    let unfiltered = state.visibleGroups(of: match)
    #expect(unfiltered.map(\.group) == MatchGroup.allCases.filter { !match.results(in: $0).isEmpty })

    let ready = try #require(match.ready.first).recipeId
    let notYet = match.notYet.map(\.recipeId)
    state.favorites = [ready, notYet[2], notYet[0]]
    state.favoritesOnly = true
    let visible = state.visibleGroups(of: match)
    #expect(visible.map(\.group) == [.ready, .notYet])
    #expect(visible.last?.results.map(\.recipeId) == [notYet[0], notYet[2]])
    #expect(!state.showsEmptyFavorites)
  }

  @Test("before the pantry is read, the filter narrows the ungrouped list")
  func filterUngrouped() throws {
    var state = try loadedState()
    let all = state.listedRecipes
    #expect(all.count == (try shipped().recipes.count))
    state.favorites = [all[5].id, all[1].id]
    state.favoritesOnly = true
    #expect(state.match == nil)
    #expect(state.listedRecipes.map(\.id) == [all[1].id, all[5].id])
  }

  @Test("with no favorites the filter shows the empty note, and can be turned off again")
  func emptyNote() async throws {
    let store = try store(.testValue)
    #expect(!store.state.showsEmptyFavorites)
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = true }
    #expect(store.state.showsEmptyFavorites)
    #expect(store.state.listedRecipes.isEmpty)
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = false }
    #expect(!store.state.showsEmptyFavorites)
  }

  @Test("B4: a favorite for a recipe the catalog lacks is never shown, and leaves the list empty")
  func unknownFavoriteOnly() async throws {
    let preferences = RecipePreferencesClient.inMemory(owner: owner)
    let unknown = UUID()
    try await preferences.setFavorite(unknown, true)
    var state = try loadedState()
    state.owned = []
    let store = try store(preferences, state: state)
    store.exhaustivity = .off
    let observation = await store.send(.observePreferences)
    await store.receive(\.preferencesChanged)
    await store.send(.favoritesFilterToggled)
    #expect(store.state.favorites == [unknown])
    #expect(store.state.listedRecipes.isEmpty)
    #expect(store.state.visibleGroups(of: try #require(store.state.match)).isEmpty)
    #expect(store.state.showsEmptyFavorites)
    #expect(try await preferences.favorites() == [unknown])
    await observation.cancel()
  }

  @Test("the filter follows what is shown when a favorite and an unfavorite could not be saved")
  func filterFollowsUnsaved() async throws {
    var client = RecipePreferencesClient.testValue
    client.setFavorite = { _, _ in throw WriteError() }
    let negroni = try recipe("Negroni").id
    let daiquiri = try recipe("Daiquiri").id
    let store = try store(client)
    store.exhaustivity = .off
    await store.send(.preferencesChanged(favorites: [daiquiri], unit: nil))
    await store.send(.favoritesFilterToggled)
    await store.send(.favoriteTapped(negroni))
    await store.send(.favoriteTapped(daiquiri))
    await store.finish()
    #expect(store.state.listedRecipes.map(\.id) == [negroni])
    // The store still has only the Daiquiri.
    await store.send(.preferencesChanged(favorites: [daiquiri], unit: nil))
    #expect(store.state.listedRecipes.map(\.id) == [negroni])
  }

  @Test("with one pane, unfavoriting the open recipe with the filter on keeps it open (REC-026)")
  func detailStaysOpen() async throws {
    let id = try recipe("Negroni").id
    var state = try loadedState()
    state.favorites = [id]
    state.favoritesOnly = true
    state.selectedRecipeID = id
    let store = try store(.inMemory(owner: owner), state: state)
    store.exhaustivity = .off
    await store.send(.favoriteTapped(id))
    await store.finish()
    #expect(store.state.listedRecipes.isEmpty)
    #expect(store.state.selectedRecipeID == id)
    #expect(store.state.selectedRecipe?.id == id)
  }

  @Test("with one pane, turning the filter on never clears the selection (REC-026)")
  func filterKeepsSelection() async throws {
    let id = try recipe("Negroni").id
    let store = try store(.testValue)
    await store.send(.select(id)) { $0.selectedRecipeID = id }
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = true }
    #expect(store.state.selectedRecipe?.id == id)
  }

  @Test("the filter changes neither the match nor the next bottles")
  func nextBottlesUnchanged() async throws {
    var state = try loadedState()
    state.owned = Set(try shipped().ingredients.filter { $0.name == "Gin" }.map(\.id))
    let store = try store(.testValue, state: state)
    let before = try #require(store.state.match)
    #expect(!before.nextBottles.isEmpty)
    await store.send(.favoritesFilterToggled) { $0.favoritesOnly = true }
    #expect(store.state.match == before)
  }

  @Test("saved favorites come back; the filter does not")
  func restored() async throws {
    let preferences = RecipePreferencesClient.inMemory(owner: owner)
    let id = try recipe("Negroni").id
    try await preferences.setFavorite(id, true)
    let store = try store(preferences)
    #expect(!store.state.favoritesOnly)
    let observation = await store.send(.observePreferences)
    await store.receive(\.preferencesChanged) { $0.favorites = [id] }
    #expect(!store.state.favoritesOnly)
    await observation.cancel()
  }

  @Test("the favorite strings are the contract's")
  func copy() {
    #expect(Copy.Favorites.add == "Add to favorites")
    #expect(Copy.Favorites.remove == "Remove from favorites")
    #expect(Copy.Favorites.add("Negroni") == "Add Negroni to favorites")
    #expect(Copy.Favorites.remove("Negroni") == "Remove Negroni from favorites")
    #expect(Copy.Favorites.filter == "Favorites")
    #expect(Copy.Favorites.filterOn == "Showing favorites only")
    #expect(Copy.Favorites.filterOff == "Showing all recipes")
    #expect(Copy.Favorites.emptyTitle == "No favorites yet")
    #expect(Copy.Favorites.emptyBody == "Tap the heart on a recipe to add it here.")
  }
}
