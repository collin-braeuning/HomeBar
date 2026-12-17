import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

@MainActor
struct CatalogFeatureTests {
  private func store(
    fixture: String,
    skips: LockIsolated<[SkipRecord]> = LockIsolated([]),
    failures: LockIsolated<[String]> = LockIsolated([])
  ) -> TestStoreOf<CatalogFeature> {
    TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.catalog = FixtureLoader.client(fixture: fixture)
      $0.diagnostics.recordSkip = { skip in skips.withValue { $0.append(skip) } }
      $0.diagnostics.recordFailure = { reason in failures.withValue { $0.append(reason) } }
    }
  }

  @Test("successful load populates recipes")
  func success() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let store = store(fixture: "valid-minimal.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
  }

  @Test("empty catalog reaches the empty state")
  func empty() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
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
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    #expect(skips.value.count == 1)
    #expect(skips.value.first?.index == 1)
    #expect(skips.value.first?.field == "ingredients")
  }

  @Test("a second onAppear does not reload or re-report skips")
  func onAppearIsIdempotent() async throws {
    let expected = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    let skips = LockIsolated<[SkipRecord]>([])
    let store = store(fixture: "one-malformed-entry.json", skips: skips)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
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

  @Test("null measure renders as a bare ingredient name")
  func nullMeasure() {
    #expect(IngredientEntry(name: "Lime wheel", measure: nil).displayText == "Lime wheel")
    #expect(IngredientEntry(name: "Gin", measure: "2 oz").displayText == "2 oz Gin")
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
