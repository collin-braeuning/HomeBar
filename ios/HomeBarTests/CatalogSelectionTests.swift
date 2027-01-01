import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

@MainActor
struct CatalogSelectionTests {
  private let daiquiri = UUID(uuidString: "7c9e6679-7425-40de-944b-e07fc1f90ae7")!
  private let negroni = UUID(uuidString: "1b4e28ba-2fa1-11d2-883f-0016d3cca427")!
  /// The entry `one-malformed-entry.json` skips; it is not in the loaded set.
  private let skipped = UUID(uuidString: "2c9e6679-7425-40de-944b-e07fc1f90ae7")!

  private func loadedStore(
    fixture: String = "one-malformed-entry.json"
  ) async throws -> TestStoreOf<CatalogFeature> {
    let expected = try FixtureLoader.client(fixture: fixture).load()
    let store = store(fixture: fixture)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.liquors = expected.liquors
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

  @Test("an unknown id leaves nothing selected")
  func unknownCannotBeSelected() async throws {
    let store = try await loadedStore()
    await store.send(.select(UUID()))  // no state change: the reducer refused it
    #expect(store.state.selectedRecipeID == nil)
  }

  @Test("an unreadable catalog leaves nothing selected, whatever is asked for")
  func unreadableSelectsNothing() async {
    var state = CatalogFeature.State()
    state.pendingSelectionID = daiquiri
    state.apply(.failure(.unreadable))
    #expect(state.selectedRecipeID == nil)

    let store = TestStore(initialState: state) { CatalogFeature() }
    await store.send(.select(daiquiri))
    #expect(store.state.selectedRecipeID == nil)
  }

  /// `source-fields.json` with its `index`th recipe selected (none for `nil`), and what was opened.
  private func sourceStore(selecting index: Int?) throws -> (
    store: TestStoreOf<CatalogFeature>, opened: LockIsolated<[URL]>
  ) {
    let result = try FixtureLoader.client(fixture: "source-fields.json").load()
    var state = CatalogFeature.State()
    state.apply(.success(result))
    state.selectedRecipeID = index.map { result.recipes[$0].id }
    let opened = LockIsolated<[URL]>([])
    let store = TestStore(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.openURL = OpenURLEffect { url in
        opened.withValue { $0.append(url) }
        return true
      }
    }
    return (store, opened)
  }

  @Test("tapping a linked source opens the selected recipe's address, once")
  func sourceTapOpens() async throws {
    let (store, opened) = try sourceStore(selecting: 0)
    await store.send(.sourceTapped).finish()
    #expect(opened.value == [URL(string: "https://iba-world.com/cocktails/all-cocktails/")!])
  }

  /// The second recipe's source has no url, the third has no source, `nil` selects nothing.
  @Test("with no address to open, a source tap does nothing", arguments: [1, 2, nil])
  func sourceTapWithoutAddress(index: Int?) async throws {
    let (store, opened) = try sourceStore(selecting: index)
    await store.send(.sourceTapped).finish()
    #expect(opened.value.isEmpty)
  }

  private func store(fixture: String) -> TestStoreOf<CatalogFeature> {
    TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: fixture, diagnostics: FixtureLoader.silentDiagnostics
      )
    }
  }
}

extension CatalogFeature.State.Status {
  fileprivate func isLoaded(without id: UUID) -> Bool {
    guard case .loaded(let recipes) = self else { return false }
    return recipes[id: id] == nil
  }
}
