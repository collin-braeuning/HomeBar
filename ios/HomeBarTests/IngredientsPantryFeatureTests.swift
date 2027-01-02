import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// Marking (PAN-044 to PAN-049) and filtering (PAN-020 to PAN-034) at the state layer, against
/// the real store over an in-memory container.
@MainActor
struct IngredientsPantryFeatureTests {
  let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")!

  private func store(
    fixture: String = "valid-minimal.json",
    pantry: PantryClient? = nil,
    orphans: LockIsolated<[Int]> = LockIsolated([]),
    failures: LockIsolated<[String]> = LockIsolated([])
  ) -> TestStoreOf<IngredientsFeature> {
    let store = TestStore(initialState: IngredientsFeature.State()) {
      IngredientsFeature()
    } withDependencies: {
      let diagnostics = DiagnosticsClient(
        recordSkip: { _ in }, recordIngredientSkip: { _ in }, recordFailure: { _ in },
        recordOrphanedPantry: { count in orphans.withValue { $0.append(count) } },
        recordPantryFailure: { operation, type in failures.withValue { $0.append("\(operation):\(type)") } }
      )
      $0.sharedCatalog = FixtureLoader.sharedCatalog(fixture: fixture, diagnostics: diagnostics)
      $0.pantry = pantry ?? .inMemory(owner: owner)
      $0.diagnostics = diagnostics
    }
    store.exhaustivity = .off
    return store
  }

  private func loaded(_ store: TestStoreOf<IngredientsFeature>) async -> [Ingredient] {
    // Read the catalog first, so `.onAppear` applies it in place. The read runs off the main
    // actor, so as an effect it races the pantry's first emission, and a `receive` for either
    // one could skip past the other.
    _ = await store.dependencies.sharedCatalog.outcome()
    await store.send(.onAppear)
    return store.state.visible
  }

  /// The catalog is read off the main actor, so on a first launch the pantry can arrive first.
  @Test("marks that arrive before the catalog are kept, and orphans reported once it loads")
  func ownedBeforeCatalog() async throws {
    let ingredients = try FixtureLoader.client(fixture: "valid-minimal.json").load().ingredients
    let known = try #require(ingredients.first).id
    let orphans = LockIsolated<[Int]>([])
    let store = store(orphans: orphans)
    await store.send(.ownedChanged([known, UUID()]))
    #expect(orphans.value.isEmpty)
    await store.send(.loadFinished(.success(ingredients)))
    await store.finish()
    #expect(store.state.owned.contains(known))
    #expect(store.state.visible.count == ingredients.count)
    #expect(orphans.value == [1])
  }

  @Test("tapping a row marks it owned at once, and tapping again unmarks it")
  func toggle() async throws {
    let store = store()
    let first = try #require(await loaded(store).first)
    await store.send(.toggleOwned(first.id)) { $0.owned = [first.id] }
    await store.receive(\.ownedChanged)
    #expect(store.state.owned == [first.id])
    await store.send(.toggleOwned(first.id)) { $0.owned = [] }
    await store.receive(\.ownedChanged)
    #expect(store.state.owned.isEmpty)
    await store.skipInFlightEffects()
  }

  @Test("two taps in one frame end on the last action")
  func lastActionWins() async throws {
    let pantry = PantryClient.inMemory(owner: owner)
    let store = store(pantry: pantry)
    let first = try #require(await loaded(store).first)
    await store.send(.toggleOwned(first.id))
    await store.send(.toggleOwned(first.id))
    #expect(store.state.owned.isEmpty)
    await store.finish(timeout: .seconds(1))
    #expect(try await pantry.owned().isEmpty)
    await store.skipInFlightEffects()
  }

  @Test("marks written earlier arrive through the observation on appear")
  func ownedArrivesOnAppear() async throws {
    let pantry = PantryClient.inMemory(owner: owner)
    let id = try #require(UUID(uuidString: "a1000000-0000-4000-8000-000000000001"))
    try await pantry.setOwned(id, true)
    let store = store(pantry: pantry)
    _ = await loaded(store)
    await store.receive(\.ownedChanged)
    #expect(store.state.owned == [id])
    await store.skipInFlightEffects()
  }

  @Test("filters narrow the list, compose as an intersection, and clear")
  func filters() async throws {
    let store = store()
    let all = await loaded(store)
    #expect(all.count == store.state.total)
    await store.send(.queryChanged("lime"))
    #expect(store.state.visible.allSatisfy { $0.name.lowercased().contains("lime") })
    let byName = store.state.visible.count
    await store.send(.categoryToggled(.garnish))
    #expect(store.state.visible.count <= byName)
    #expect(store.state.visible.allSatisfy { $0.category == .garnish })
    await store.send(.clearFilters)
    #expect(store.state.criteria == FilterCriteria())
    #expect(store.state.visible == all)
    await store.skipInFlightEffects()
  }

  @Test("nothing matched and an empty bar are different messages")
  func emptiness() async throws {
    let store = store()
    _ = await loaded(store)
    await store.send(.queryChanged("zzzz"))
    #expect(store.state.emptiness == .noMatches)
    await store.send(.clearFilters)
    await store.send(.ownedOnlyChanged(true))
    #expect(store.state.emptiness == .barIsEmpty)
    await store.send(.queryChanged("zzzz"))
    // Owned-only with nothing owned is still the bar-is-empty message, not "no matches".
    #expect(store.state.emptiness == .barIsEmpty)
    await store.skipInFlightEffects()
  }

  @Test("a write and a read that both fail revert only that ingredient and keep the other marks")
  func failedWriteRevertsOnlyThatMark() async throws {
    let kept = try #require(UUID(uuidString: "a1000000-0000-4000-8000-000000000001"))
    let failures = LockIsolated<[String]>([])
    let pantry = PantryClient(
      owned: { throw PantryFailure() }, setOwned: { _, _ in throw PantryFailure() },
      observe: { AsyncStream { $0.yield([kept]); $0.finish() } }
    )
    let store = store(pantry: pantry, failures: failures)
    let target = try #require(await loaded(store).first { $0.id != kept })
    await store.receive(\.ownedChanged)
    #expect(store.state.owned == [kept])
    await store.send(.toggleOwned(target.id)) { $0.owned = [kept, target.id] }
    await store.receive(\.writeReverted) { $0.owned = [kept] }
    #expect(store.state.owned == [kept])  // never []
    #expect(failures.value == ["write:\(errorDetail(PantryFailure()))"])
  }

  @Test("a failed unmark returns to owned when the store cannot be read")
  func failedUnmarkReturnsToOwned() async throws {
    let pantry = PantryClient(
      owned: { throw PantryFailure() }, setOwned: { _, _ in throw PantryFailure() },
      observe: { AsyncStream { $0.finish() } }
    )
    let store = store(pantry: pantry)
    let target = try #require(await loaded(store).first)
    await store.send(.ownedChanged([target.id]))
    await store.send(.toggleOwned(target.id)) { $0.owned = [] }
    await store.receive(\.writeReverted) { $0.owned = [target.id] }
  }

  @Test("owned-only with marks for nothing in the catalog is an empty bar, not no matches")
  func orphanOnlyIsEmptyBar() async throws {
    let pantry = PantryClient.inMemory(owner: owner)
    try await pantry.setOwned(UUID(), true)
    let store = store(pantry: pantry)
    _ = await loaded(store)
    await store.receive(\.ownedChanged)
    await store.send(.ownedOnlyChanged(true))
    #expect(store.state.owned.count == 1)
    #expect(store.state.visible.isEmpty)
    #expect(store.state.emptiness == .barIsEmpty)
    await store.skipInFlightEffects()
  }

  @Test("an always-owned ingredient is never listed, found or counted, and a mark for it is no orphan")
  func alwaysOwned() async {
    let water = Ingredient(id: UUID(), name: "Water", category: .other, alwaysOwned: true)
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    let orphans = LockIsolated<[Int]>([])
    let store = store(orphans: orphans)
    await store.send(.ownedChanged([water.id]))
    await store.send(.loadFinished(.success([water, gin])))
    await store.finish()
    #expect(store.state.visible == [gin])
    #expect(store.state.total == 1)
    await store.send(.queryChanged("water"))
    #expect(store.state.visible.isEmpty)
    await store.send(.clearFilters)
    await store.send(.categoryToggled(.other))
    #expect(store.state.visible.isEmpty)
    await store.send(.clearFilters)
    await store.send(.ownedOnlyChanged(true))
    #expect(store.state.emptiness == .barIsEmpty)
    #expect(orphans.value.isEmpty)
  }

  @Test("P13: a mark for an ingredient the catalog lacks is hidden, kept, and reported once redacted")
  func orphan() async throws {
    let pantry = PantryClient.inMemory(owner: owner)
    let ghost = UUID()
    try await pantry.setOwned(ghost, true)
    let orphans = LockIsolated<[Int]>([])
    let store = store(pantry: pantry, orphans: orphans)
    let visible = await loaded(store)
    await store.receive(\.ownedChanged)
    #expect(!visible.contains { $0.id == ghost })
    #expect(store.state.owned.contains(ghost))  // kept, not deleted
    #expect(orphans.value.contains(1))
    #expect(try await pantry.owned().contains(ghost))
    await store.skipInFlightEffects()
  }

  @Test("filter state is never persisted: a new store starts with the whole list")
  func filtersAreTransient() async {
    #expect(IngredientsFeature.State().criteria == FilterCriteria())
  }

  @Test("a row's label states ownership in both states (FR-026, T101)")
  func ownedLabel() {
    let bourbon = Ingredient(id: UUID(), name: "Bourbon", category: .spirit)
    #expect(bourbon.accessibilityLabel(owned: false) == "Bourbon, Spirit, not owned")
    #expect(bourbon.accessibilityLabel(owned: true) == "Bourbon, Spirit, owned")
    #expect(bourbon.accessibilityLabel(owned: false) != bourbon.accessibilityLabel(owned: true))
    // The unowned reading must not be a prefix-only match of the owned one, or "not owned"
    // could be heard as "owned".
    #expect(!bourbon.accessibilityLabel(owned: false).hasSuffix(", owned"))
  }

  /// PAN-044 at the state layer. iOS has no SwiftUI semantics harness here, so what is pinned is
  /// the reducer: one action is one transition, with no confirmation state in between, and the
  /// state carries no mode to enter or leave. That the row *exposes* exactly one accessibility
  /// action is a view property this project cannot assert (see IngredientsView.swift).
  @Test("one activation flips ownership at once: no confirmation step, no mode (SC-002)")
  func oneActivation() async throws {
    let store = store()
    let first = try #require(await loaded(store).first)
    let before = store.state
    await store.send(.toggleOwned(first.id))
    // Immediately, with no intermediate action received: the very next state is the final one.
    #expect(store.state.owned == [first.id])
    // Nothing but `owned` moved: no pending-confirmation field, no selection or edit mode.
    var expected = before
    expected.owned = [first.id]
    #expect(store.state == expected)
    await store.send(.toggleOwned(first.id))
    #expect(store.state == before)
    await store.skipInFlightEffects()
  }

  @Test("the empty-bar presentation is reachable and distinct from no matches (SC-008)")
  func fifthPresentation() async throws {
    let store = store()
    _ = await loaded(store)
    #expect(store.state.emptiness == nil)

    await store.send(.ownedOnlyChanged(true))
    #expect(store.state.emptiness == .barIsEmpty)
    let bar = Copy.nothingVisible(try #require(store.state.emptiness))

    await store.send(.ownedOnlyChanged(false))
    await store.send(.queryChanged("zzzz"))
    #expect(store.state.emptiness == .noMatches)
    let none = Copy.nothingVisible(try #require(store.state.emptiness))

    #expect(bar.body == "Mark ingredients you own and they'll appear here.")
    #expect(bar.heading == "Your bar is empty")
    #expect(none.heading == "No matches")
    #expect(bar.heading != none.heading)
    #expect(bar.announcement != none.announcement)
    #expect(bar.body != none.body)
    await store.skipInFlightEffects()
  }
}
