import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

@MainActor
struct CatalogFeatureTests {
  private func store(
    fixture: String, skips: LockIsolated<[SkipRecord]> = LockIsolated([])
  ) -> TestStoreOf<CatalogFeature> {
    TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.catalog = FixtureLoader.client(fixture: fixture)
      $0.diagnostics.recordSkip = { skip in skips.withValue { $0.append(skip) } }
    }
  }

  @Test("successful load populates recipes")
  func success() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let store = store(fixture: "valid-minimal.json")
    await store.send(.onAppear)
    await store.receive(\.loadFinished) {
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
  }

  @Test("empty catalog reaches the empty state")
  func empty() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear)
    await store.receive(\.loadFinished) { $0.status = .empty }
  }

  @Test("unreadable catalog reaches the error state, not empty")
  func unreadable() async {
    let store = store(fixture: "not-json.json")
    await store.send(.onAppear)
    await store.receive(\.loadFinished) { $0.status = .failed(.notJSON) }
  }

  @Test("malformed entry reaches neither empty nor error, and reports exactly one skip")
  func malformedEntry() async throws {
    let skips = LockIsolated<[SkipRecord]>([])
    let expected = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    let store = store(fixture: "one-malformed-entry.json", skips: skips)
    await store.send(.onAppear)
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
    await store.send(.onAppear)
    await store.receive(\.loadFinished) {
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    await store.send(.onAppear)
    #expect(skips.value.count == 1)
  }

  @Test("null measure renders as a bare ingredient name")
  func nullMeasure() {
    #expect(IngredientEntry(name: "Lime wheel", measure: nil).displayText == "Lime wheel")
    #expect(IngredientEntry(name: "Gin", measure: "2 oz").displayText == "2 oz Gin")
  }
}
