import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

@MainActor
struct CatalogFeatureTests {
  private func store(
    fixture: String,
    skips: LockIsolated<[SkipRecord]> = LockIsolated([]),
    ingredientSkips: LockIsolated<[IngredientSkipRecord]> = LockIsolated([]),
    failures: LockIsolated<[String]> = LockIsolated([])
  ) -> TestStoreOf<CatalogFeature> {
    TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: fixture,
        diagnostics: DiagnosticsClient(
          recordSkip: { skip in skips.withValue { $0.append(skip) } },
          recordIngredientSkip: { skip in ingredientSkips.withValue { $0.append(skip) } },
          recordFailure: { reason in failures.withValue { $0.append(reason) } }
        )
      )
    }
  }

  @Test("successful load populates recipes")
  func success() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let store = store(fixture: "valid-minimal.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
  }

  @Test("empty catalog reaches the empty state")
  func empty() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
  }

  @Test("v1-document reaches the error state, not a read of its recipes")
  func v1Document() async {
    let failures = LockIsolated<[String]>([])
    let store = store(fixture: "v1-document.json", failures: failures)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.unsupportedSchemaVersion(1)) }
    #expect(failures.value == ["unsupported schemaVersion 1"])
  }

  @Test("dangling-reference: loaded, one recipe skip, no ingredient skip, no error")
  func danglingReference() async throws {
    let skips = LockIsolated<[SkipRecord]>([])
    let ingredientSkips = LockIsolated<[IngredientSkipRecord]>([])
    let expected = try FixtureLoader.client(fixture: "dangling-reference.json").load()
    let store = store(
      fixture: "dangling-reference.json", skips: skips, ingredientSkips: ingredientSkips
    )
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    #expect(expected.recipes.count == 1)
    #expect(skips.value.map(\.field) == [["ingredients[1].ingredientId"]])
    #expect(ingredientSkips.value.isEmpty)
  }

  @Test("malformed-ingredient: skips reported on their own channels, cascade included")
  func malformedIngredient() async throws {
    let skips = LockIsolated<[SkipRecord]>([])
    let ingredientSkips = LockIsolated<[IngredientSkipRecord]>([])
    let expected = try FixtureLoader.client(fixture: "malformed-ingredient.json").load()
    let store = store(
      fixture: "malformed-ingredient.json", skips: skips, ingredientSkips: ingredientSkips
    )
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    #expect(ingredientSkips.value.map(\.field) == [["category"]])
    #expect(skips.value.map(\.field) == [["ingredients[1].ingredientId"]])
  }

  private func loadedCount(_ state: CatalogFeature.State) -> Int? {
    if case .loaded(let recipes) = state.status { return recipes.count }
    return nil
  }

  /// Loads `fixture` through the feature and returns what reached state and both channels.
  private func run(_ fixture: String) async throws
    -> (state: CatalogFeature.State, skips: [SkipRecord], ingredientSkips: [IngredientSkipRecord])
  {
    let skips = LockIsolated<[SkipRecord]>([])
    let ingredientSkips = LockIsolated<[IngredientSkipRecord]>([])
    let expected = try FixtureLoader.client(fixture: fixture).load()
    let store = store(fixture: fixture, skips: skips, ingredientSkips: ingredientSkips)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    return (store.state, skips.value, ingredientSkips.value)
  }

  @Test("multiple-failures: one recipe in state, both skips carry sorted field lists")
  func multipleFailures() async throws {
    let r = try await run("multiple-failures.json")
    #expect(loadedCount(r.state) == 1)
    #expect(r.skips.map(\.index) == [1, 2])
    #expect(
      r.skips.map(\.field) == [
        ["ingredients[0].ingredientId", "ingredients[1].measure", "steps[1]"],
        ["ingredients[10].measure", "ingredients[2].measure"]
      ]
    )
    #expect(r.ingredientSkips.isEmpty)
  }

  @Test("absent-metadata-key: one recipe in state, absent keys reported")
  func absentMetadataKey() async throws {
    let r = try await run("absent-metadata-key.json")
    #expect(loadedCount(r.state) == 1)
    #expect(r.skips.map(\.field) == [["deletedAt"], ["deletedAt", "ownerId"]])
    #expect(r.ingredientSkips.isEmpty)
  }

  @Test("accumulation-edges: both channels reach diagnostics with accumulated lists")
  func accumulationEdges() async throws {
    let r = try await run("accumulation-edges.json")
    #expect(r.state.ingredients.count == 2)
    #expect(loadedCount(r.state) == 1)
    #expect(r.ingredientSkips.map(\.field) == [["category", "name"], ["category", "id"], ["category"]])
    #expect(r.skips.map(\.field) == [
      ["ingredients", "name"], ["ingredients", "name"], ["ingredients", "name"], ["descriptor", "id"]
    ])
  }

  @Test("mixed-case-ids: a case-only duplicate is skipped and the recipe still resolves")
  func mixedCaseIds() async throws {
    let r = try await run("mixed-case-ids.json")
    #expect(r.state.ingredients.count == 2)
    #expect(loadedCount(r.state) == 1)
    #expect(r.ingredientSkips.map(\.field) == [["id"]])
    #expect(r.skips.isEmpty)
  }

  @Test("unreferenced-ingredient: loads, and the ingredient is in state")
  func unreferencedIngredient() async throws {
    let expected = try FixtureLoader.client(fixture: "unreferenced-ingredient.json").load()
    let store = store(fixture: "unreferenced-ingredient.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    #expect(store.state.ingredients.count == 8)
  }

  @Test("empty-ingredients: empty state, not an error, both skips reported")
  func emptyIngredients() async {
    let skips = LockIsolated<[SkipRecord]>([])
    let store = store(fixture: "empty-ingredients.json", skips: skips)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
    #expect(skips.value.count == 2)
  }

  @Test("unreadable catalog reaches the error state, not empty")
  func unreadable() async {
    let store = store(fixture: "not-json.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.notJSON) }
  }

  @Test("malformed entry reaches neither empty nor error, and reports exactly one skip")
  func malformedEntry() async throws {
    let skips = LockIsolated<[SkipRecord]>([])
    let expected = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    let store = store(fixture: "one-malformed-entry.json", skips: skips)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    #expect(skips.value.count == 1)
    #expect(skips.value.first?.index == 1)
    #expect(skips.value.first?.field == ["ingredients"])
  }

  @Test("a second onAppear does not reload or re-report skips")
  func onAppearIsIdempotent() async throws {
    let expected = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    let skips = LockIsolated<[SkipRecord]>([])
    let store = store(fixture: "one-malformed-entry.json", skips: skips)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    // No state change asserted: the flag is already set, so this is refused before it can
    // start a second read.
    await store.send(.onAppear)
    #expect(skips.value.count == 1)
  }

  @Test("an unknown schema version reaches the error state and is reported")
  func unsupportedSchemaVersion() async {
    let failures = LockIsolated<[String]>([])
    let store = store(fixture: "unknown-schema-version.json", failures: failures)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.unsupportedSchemaVersion(99)) }
    // A whole-catalog failure is observable, not just swallowed into a generic error view.
    #expect(failures.value == ["unsupported schemaVersion 99"])
  }

  @Test("a catalog-level failure is reported exactly once")
  func failureIsReported() async {
    let failures = LockIsolated<[String]>([])
    let store = store(fixture: "not-json.json", failures: failures)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.notJSON) }
    #expect(failures.value == ["not valid JSON"])
  }

  @Test("a kept outcome is applied on appear")
  func keptOutcomeOnAppear() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let shared = FixtureLoader.sharedCatalog(
      fixture: "valid-minimal.json", diagnostics: FixtureLoader.silentDiagnostics
    )
    _ = await shared.outcome()
    let store = TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.sharedCatalog = shared
    }
    // Loaded in the appearance step itself: no effect, so nothing to receive.
    await store.send(.onAppear) {
      $0.hasStartedLoading = true
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
  }

  // MARK: - Selection (T034)

  private let daiquiri = UUID(uuidString: "7c9e6679-7425-40de-944b-e07fc1f90ae7")!
  private let negroni = UUID(uuidString: "1b4e28ba-2fa1-11d2-883f-0016d3cca427")!
  /// The entry `one-malformed-entry.json` skips; it is not in the loaded set.
  private let skipped = UUID(uuidString: "2c9e6679-7425-40de-944b-e07fc1f90ae7")!

  private func loadedStore(fixture: String = "one-malformed-entry.json") async throws
    -> TestStoreOf<CatalogFeature>
  {
    let expected = try FixtureLoader.client(fixture: fixture).load()
    let store = store(fixture: fixture)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    return store
  }

  @Test("selecting sets the id")
  func selectSets() async throws {
    let store = try await loadedStore()
    await store.send(.select(daiquiri)) { $0.selectedRecipeID = daiquiri }
    #expect(store.state.selectedRecipe?.name == "Daiquiri")
  }

  @Test("selecting another recipe replaces the selection")
  func selectReplaces() async throws {
    let store = try await loadedStore()
    await store.send(.select(daiquiri)) { $0.selectedRecipeID = daiquiri }
    await store.send(.select(negroni)) { $0.selectedRecipeID = negroni }
  }

  @Test("deselecting resets to nil")
  func deselectClears() async throws {
    let store = try await loadedStore()
    await store.send(.select(daiquiri)) { $0.selectedRecipeID = daiquiri }
    await store.send(.deselect) { $0.selectedRecipeID = nil }
  }

  @Test("a skipped recipe can never become the selection")
  func skippedCannotBeSelected() async throws {
    let store = try await loadedStore()
    // The fixture really did skip this id, so the assertion below is about a real case.
    #expect(store.state.status.isLoaded(without: skipped))
    await store.send(.select(skipped))  // no state change: the reducer refused it
    #expect(store.state.selectedRecipeID == nil)
    // Refusal does not disturb an existing valid selection either.
    await store.send(.select(daiquiri)) { $0.selectedRecipeID = daiquiri }
    await store.send(.select(skipped))
    #expect(store.state.selectedRecipeID == daiquiri)
  }

  @Test("selecting before the catalog loads is refused")
  func selectBeforeLoad() async {
    let store = store(fixture: "valid-minimal.json")
    await store.send(.select(daiquiri))
    #expect(store.state.selectedRecipeID == nil)
  }
}

extension CatalogFeature.State.Status {
  fileprivate func isLoaded(without id: UUID) -> Bool {
    guard case .loaded(let recipes) = self else { return false }
    return recipes[id: id] == nil
  }
}
