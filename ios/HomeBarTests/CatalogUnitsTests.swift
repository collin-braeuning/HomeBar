import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// REC-042 at the state layer: one saved unit, applied at once, for every recipe.
@MainActor
struct CatalogUnitsTests {
  private let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")!

  private struct WriteError: Error {}

  private func shipped() throws -> CatalogLoadResult {
    try CatalogClient.decoding(loadCatalogData: {
      try Data(contentsOf: FixtureLoader.shippedCatalog)
    }).load()
  }

  private func store(
    _ preferences: RecipePreferencesClient, failures: LockIsolated<[String]> = LockIsolated([])
  ) throws -> TestStoreOf<CatalogFeature> {
    var state = CatalogFeature.State()
    state.apply(.success(try shipped()))
    let store = TestStore(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      var diagnostics = FixtureLoader.silentDiagnostics
      diagnostics.recordPreferencesFailure = { operation, type in
        failures.withValue { $0.append("\(operation):\(type)") }
      }
      $0.diagnostics = diagnostics
      $0.recipePreferences = preferences
    }
    return store
  }

  /// Records each unit written, and writes it to nothing.
  private func recording(_ writes: LockIsolated<[DisplayUnit]>) -> RecipePreferencesClient {
    var client = RecipePreferencesClient.testValue
    client.setUnit = { unit in writes.withValue { $0.append(unit) } }
    return client
  }

  /// Writes that each wait until the test lets them go, for holding one in flight. One gate per
  /// unit: cancelling a waiting write ends its stream.
  private struct Gates {
    private let streams: [DisplayUnit: (AsyncStream<Bool>, AsyncStream<Bool>.Continuation)]

    init() {
      streams = Dictionary(
        uniqueKeysWithValues: DisplayUnit.allCases.map { ($0, AsyncStream.makeStream(of: Bool.self)) }
      )
    }

    func finish(_ unit: DisplayUnit, succeeding: Bool = true) {
      streams[unit]!.1.yield(succeeding)
    }

    func client(writes: LockIsolated<[DisplayUnit]> = LockIsolated([])) -> RecipePreferencesClient {
      var client = RecipePreferencesClient.testValue
      client.setUnit = { unit in
        for await succeeds in streams[unit]!.0 {
          guard succeeds else { throw WriteError() }
          writes.withValue { $0.append(unit) }
          return
        }
        throw CancellationError()
      }
      return client
    }
  }

  @Test("oz before any choice, and still oz when the store has none")
  func ouncesUntilChosen() async throws {
    let store = try store(.inMemory(owner: owner))
    #expect(store.state.unit == .ounces)
    await store.send(.preferencesChanged(favorites: [], unit: nil))
    #expect(store.state.unit == .ounces)
  }

  @Test("choosing ml sets state at once and writes once")
  func chooseWritesOnce() async throws {
    let writes = LockIsolated<[DisplayUnit]>([])
    let store = try store(recording(writes))
    await store.send(.unitChosen(.milliliters)) {
      $0.unit = .milliliters
      $0.unsaved = [.unit]
    }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    #expect(writes.value == [.milliliters])
  }

  @Test("choosing the unit already showing writes nothing")
  func sameUnitWritesNothing() async throws {
    let writes = LockIsolated<[DisplayUnit]>([])
    let store = try store(recording(writes))
    await store.send(.preferencesChanged(favorites: [], unit: .milliliters)) { $0.unit = .milliliters }
    await store.send(.unitChosen(.milliliters))
    await store.finish()
    #expect(writes.value.isEmpty)
  }

  @Test("two quick choices leave the last, and the superseded write is not reported")
  func lastChoiceWins() async throws {
    let gates = Gates()
    let writes = LockIsolated<[DisplayUnit]>([])
    let failures = LockIsolated<[String]>([])
    let store = try store(gates.client(writes: writes), failures: failures)
    await store.send(.unitChosen(.milliliters)) {
      $0.unit = .milliliters
      $0.unsaved = [.unit]
    }
    await store.send(.unitChosen(.parts)) { $0.unit = .parts }
    gates.finish(.parts)
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    await store.finish()
    #expect(store.state.unit == .parts)
    #expect(writes.value == [.parts])
    #expect(failures.value.isEmpty)
  }

  @Test("two quick choices end saved as the last one")
  func lastChoiceIsSaved() async throws {
    let preferences = RecipePreferencesClient.inMemory(owner: owner)
    let store = try store(preferences)
    store.exhaustivity = .off
    await store.send(.unitChosen(.milliliters))
    await store.send(.unitChosen(.parts))
    await store.finish()
    #expect(store.state.unit == .parts)
    #expect(try await preferences.unit() == .parts)
  }

  @Test("an earlier write's emission does not overwrite a newer choice still being written")
  func staleEmission() async throws {
    let gates = Gates()
    let store = try store(gates.client())
    await store.send(.unitChosen(.parts)) {
      $0.unit = .parts
      $0.unsaved = [.unit]
    }
    // The store holds ml now, and the newer choice stays.
    await store.send(.preferencesChanged(favorites: [], unit: .milliliters))
    #expect(store.state.unit == .parts)
    gates.finish(.parts)
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    await store.send(.preferencesChanged(favorites: [], unit: .parts))
  }

  @Test("a failed write keeps the choice and reports once, with no user data; what is saved next leaves it alone")
  func failedWriteKeepsChoice() async throws {
    var client = RecipePreferencesClient.testValue
    client.setUnit = { _ in throw WriteError() }
    let failures = LockIsolated<[String]>([])
    let store = try store(client, failures: failures)
    await store.send(.preferencesChanged(favorites: [], unit: .milliliters)) { $0.unit = .milliliters }
    await store.send(.unitChosen(.parts)) {
      $0.unit = .parts
      $0.unsaved = [.unit]
    }
    await store.finish()
    #expect(failures.value == ["write:\(errorDetail(WriteError()))"])
    // A favorite is saved, and the store emits it with the old unit.
    let negroni = try #require(try shipped().recipes.first { $0.name == "Negroni" }).id
    await store.send(.preferencesChanged(favorites: [negroni], unit: .milliliters)) {
      $0.favorites = [negroni]
    }
    #expect(store.state.unit == .parts)
  }

  @Test("after a failed write, the next choice is saved and the store is followed again")
  func savesAfterFailure() async throws {
    let gates = Gates()
    let writes = LockIsolated<[DisplayUnit]>([])
    let store = try store(gates.client(writes: writes))
    gates.finish(.milliliters, succeeding: false)
    await store.send(.unitChosen(.milliliters)) {
      $0.unit = .milliliters
      $0.unsaved = [.unit]
    }
    await store.finish()
    gates.finish(.parts)
    await store.send(.unitChosen(.parts)) { $0.unit = .parts }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    #expect(writes.value == [.parts])
    await store.send(.preferencesChanged(favorites: [], unit: .ounces)) { $0.unit = .ounces }
  }

  @Test("a new launch shows the last unit saved, not the one that failed")
  func relaunchShowsLastSaved() async throws {
    let preferences = RecipePreferencesClient.inMemory(owner: owner)
    var failing = preferences
    failing.setUnit = { unit in
      guard unit != .parts else { throw WriteError() }
      try await preferences.setUnit(unit)
    }
    let first = try store(failing)
    first.exhaustivity = .off
    await first.send(.unitChosen(.milliliters))
    await first.finish()
    await first.send(.unitChosen(.parts))
    await first.finish()
    #expect(first.state.unit == .parts)

    let second = try store(preferences)
    let observation = await second.send(.observePreferences)
    await second.receive(\.preferencesChanged) { $0.unit = .milliliters }
    await observation.cancel()
  }

  @Test("after a failed write, going back to the unit already saved leaves nothing unsaved")
  func backToSaved() async throws {
    var client = RecipePreferencesClient.testValue
    client.setUnit = { unit in if unit == .parts { throw WriteError() } }
    let failures = LockIsolated<[String]>([])
    let store = try store(client, failures: failures)
    await store.send(.unitChosen(.parts)) {
      $0.unit = .parts
      $0.unsaved = [.unit]
    }
    await store.finish()
    await store.send(.unitChosen(.ounces)) { $0.unit = .ounces }
    await store.receive(\.preferencesWriteFinished) { $0.unsaved = [] }
    #expect(failures.value == ["write:\(errorDetail(WriteError()))"])
  }

  @Test("when the latest of two writes fails, the latest choice stays")
  func failedSecondWriteKeepsChoice() async throws {
    let gates = Gates()
    let failures = LockIsolated<[String]>([])
    let store = try store(gates.client(), failures: failures)
    await store.send(.unitChosen(.milliliters)) {
      $0.unit = .milliliters
      $0.unsaved = [.unit]
    }
    await store.send(.unitChosen(.parts)) { $0.unit = .parts }
    gates.finish(.parts, succeeding: false)
    await store.finish()
    #expect(store.state.unit == .parts)
    #expect(failures.value == ["write:\(errorDetail(WriteError()))"])
  }

  @Test("the saved unit is restored from what the store emits on observation")
  func restoredFromStore() async throws {
    let preferences = RecipePreferencesClient.inMemory(owner: owner)
    try await preferences.setUnit(.parts)
    let store = try store(preferences)
    let observation = await store.send(.observePreferences)
    await store.receive(\.preferencesChanged) { $0.unit = .parts }
    await observation.cancel()
  }

  @Test("a unit chosen on one recipe is the unit of the next one opened")
  func oneUnitForEveryRecipe() async throws {
    let store = try store(.inMemory(owner: owner))
    store.exhaustivity = .off
    let recipes = try shipped().recipes
    await store.send(.select(recipes[0].id))
    await store.send(.unitChosen(.milliliters))
    await store.send(.deselect)
    await store.send(.select(recipes[1].id))
    #expect(store.state.selectedRecipe?.id == recipes[1].id)
    #expect(store.state.unit == .milliliters)
    await store.finish()
  }
}

// MARK: - Shipped measures and copy

extension CatalogUnitsTests {
  @Test("parts are relative to each recipe's own smallest volume")
  func partsUseEachRecipesBase() throws {
    let result = try shipped()
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    func lines(_ name: String) throws -> [String] {
      let recipe = try #require(result.recipes.first { $0.name == name })
      let base = MeasureFormatter.base(lines: recipe.ingredients)
      return recipe.ingredients.map { $0.displayText(in: ingredients, unit: .parts, base: base) }
    }
    // The Daiquiri's sugar is in barspoons, so it is not a part of anything.
    #expect(
      try lines("Daiquiri").prefix(3) == ["3 parts White rum", "1 part Lime juice", "2 barspoons Sugar"]
    )
    #expect(
      try lines("Margarita").prefix(3) == [
        "3½ parts Tequila blanco", "1½ parts Triple sec or Cointreau", "1 part Lime juice"
      ]
    )
    #expect(try lines("Dry Martini").contains("1 part Dry vermouth"))
    #expect(try lines("Dry Martini").contains("6 parts Gin"))
  }

  @Test("the unit strings are the contract's")
  func copy() {
    #expect(Copy.Units.control == "Units")
    #expect(DisplayUnit.allCases.map(Copy.Units.label(for:)) == ["ml", "oz", "parts"])
    #expect(DisplayUnit.allCases.map(Copy.Units.spoken(for:)) == ["Milliliters", "Ounces", "Parts"])
  }
}
