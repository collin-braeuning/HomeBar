import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

@MainActor
struct IngredientsFeatureTests {
  private func store(
    fixture: String,
    skips: LockIsolated<[SkipRecord]> = LockIsolated([]),
    ingredientSkips: LockIsolated<[IngredientSkipRecord]> = LockIsolated([]),
    failures: LockIsolated<[String]> = LockIsolated([])
  ) -> TestStoreOf<IngredientsFeature> {
    TestStore(initialState: IngredientsFeature.State()) {
      IngredientsFeature()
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

  @Test("ingredient skips are reported once without the recipe list")
  func skipsReportedWithoutRecipes() async throws {
    let expected = try FixtureLoader.client(fixture: "malformed-ingredient.json").load().ingredients
    let skips = LockIsolated<[SkipRecord]>([])
    let ingredientSkips = LockIsolated<[IngredientSkipRecord]>([])
    let store = store(
      fixture: "malformed-ingredient.json", skips: skips, ingredientSkips: ingredientSkips
    )
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.status = .loaded(IdentifiedArray(uniqueElements: IngredientsFeature.ordered(expected)))
    }
    #expect(ingredientSkips.value.map(\.index) == [1])
    #expect(ingredientSkips.value.map(\.field) == [["category"]])
    // The recipe naming the skipped ingredient cascades, and is reported here too.
    #expect(skips.value.map(\.index) == [0])
    #expect(skips.value.map(\.field) == [["ingredients[1].ingredientId"]])
  }

  @Test("a catalog failure is reported once without the recipe list")
  func failureReportedWithoutRecipes() async {
    let failures = LockIsolated<[String]>([])
    let store = store(fixture: "not-json.json", failures: failures)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.notJSON) }
    #expect(failures.value == ["not valid JSON"])
  }

  @Test("a kept outcome is applied on appear")
  func keptOutcomeOnAppear() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load().ingredients
    let shared = FixtureLoader.sharedCatalog(
      fixture: "valid-minimal.json", diagnostics: FixtureLoader.silentDiagnostics
    )
    _ = await shared.outcome()
    let store = TestStore(initialState: IngredientsFeature.State()) {
      IngredientsFeature()
    } withDependencies: {
      $0.sharedCatalog = shared
    }
    // Loaded in the appearance step itself: no `.loadFinished` to receive.
    await store.send(.onAppear) {
      $0.hasStartedLoading = true
      $0.status = .loaded(IdentifiedArray(uniqueElements: IngredientsFeature.ordered(expected)))
    }
  }

  @Test("populated: loaded, ordered by normalised name")
  func populated() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load().ingredients
    let store = store(fixture: "valid-minimal.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.status = .loaded(IdentifiedArray(uniqueElements: IngredientsFeature.ordered(expected)))
    }
    #expect(!expected.isEmpty)
  }

  @Test("empty catalog reaches the empty state")
  func empty() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
  }

  @Test("unreadable catalog reaches the failed state, not the empty one")
  func unreadable() async {
    let store = store(fixture: "not-json.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.notJSON) }
  }

  @Test("a second appearance does not start a second load")
  func appearsOnce() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
    await store.send(.onAppear)
  }

  @Test("ordering follows filter-cases.json, Crème de Cassis before Creme Fraiche")
  func ordering() throws {
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("filter-cases.json"))
    let root = try #require(try JSONSerialization.jsonObject(with: data) as? [String: Any])
    let raw = try #require(root["ingredients"] as? [[String: Any]])
    let cases = try #require(root["cases"] as? [[String: Any]])
    let all = try #require(cases.first { $0["name"] as? String == "empty-category-set" })
    let expected = try #require(all["expectedNames"] as? [String])
    let ingredients = try raw.map { entry in
      Ingredient(
        id: try #require(UUID(uuidString: entry["id"] as? String ?? "")),
        name: try #require(entry["name"] as? String),
        category: try #require(IngredientCategory(rawValue: entry["category"] as? String ?? ""))
      )
    }
    #expect(IngredientsFeature.ordered(ingredients.reversed()).map(\.name) == expected)
    #expect(IngredientsFeature.ordered(ingredients).map(\.name) == expected)
  }

  @Test("rows read name and category as one sentence-case label")
  func accessibilityLabel() {
    let ingredient = Ingredient(id: UUID(), name: "Bourbon", category: .spirit)
    #expect(ingredient.accessibilityLabel == "Bourbon, Spirit, not owned")
    #expect(IngredientCategory.allCases.map(\.displayName) == [
      "Spirit", "Liqueur", "Mixer", "Juice", "Syrup", "Bitters", "Garnish", "Other"
    ])
    #expect(IngredientCategory.spirit.rawValue == "spirit")
  }
}

@MainActor
struct RootFeatureTests {
  /// FR-025, at the state layer: switching destinations and back leaves the recipe selection
  /// exactly as it was, and neither child resets. Scroll position is view state that `TabView`
  /// keeps (research R10), so it has no store value to assert here.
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

  /// FR-016, FR-025, SC-010 (T098). Holds today because the criteria live in the store; this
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
    for i in 2...10 {
      if i.isMultiple(of: 2) {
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
          recordFailure: { reason in failures.withValue { $0.append(reason) } }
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
}

/// The layout decision follows the reported fold (contracts/layout.md). Pixels are not
/// asserted here; merge gate 6 screenshots cover them.
struct IngredientGridPlanTests {
  @Test("an asymmetric fold splits where it is reported, not at the centre")
  func asymmetricFold() throws {
    let fold = CGRect(x: 500, y: 0, width: 40, height: 800)
    let plan = try #require(IngredientGridPlan.make(width: 1000, folds: [(fold, true)]))
    #expect(plan.leftWidth == 500)
    #expect(plan.rightWidth == 460)
    #expect(plan.gutter == 40)
    let off = CGRect(x: 300, y: 0, width: 24, height: 800)
    let other = try #require(IngredientGridPlan.make(width: 1000, folds: [(off, true)]))
    #expect(other.leftWidth == 300)
    #expect(other.rightWidth == 676)
    #expect(other.leftColumns == 1)
    #expect(other.rightColumns == 2)
  }

  @Test("an inactive, off-content or horizontal fold is ignored")
  func ignoredFolds() {
    let vertical = CGRect(x: 500, y: 0, width: 40, height: 800)
    #expect(IngredientGridPlan.make(width: 1000, folds: [(vertical, false)]) == nil)
    #expect(IngredientGridPlan.make(width: 400, folds: [(vertical, true)]) == nil)
    let horizontal = CGRect(x: 0, y: 400, width: 800, height: 40)
    #expect(IngredientGridPlan.make(width: 800, folds: [(horizontal, true)]) == nil)
    #expect(IngredientGridPlan.make(width: 800, folds: []) == nil)
  }

  @Test("the adaptive grid's column count matches the contract's table",
        arguments: [(400, 1), (600, 2), (900, 3), (1200, 4), (1333, 4)])
  func adaptiveColumnTable(width: Int, columns: Int) {
    #expect(IngredientGridPlan.adaptiveColumns(in: CGFloat(width)) == columns)
  }

  @Test("a window narrower than one cell still gets one column; a fold side gets none")
  func floorOfOneOnlyForTheAdaptiveGrid() {
    #expect(IngredientGridPlan.adaptiveColumns(in: 200) == 1)
    #expect(IngredientGridPlan.foldSideColumns(in: 200) == 0)
    #expect(IngredientGridPlan.minimumColumnWidth == 280)
    #expect(IngredientGridPlan.spacing == 12)
  }
}

/// The shared fold fixture (contracts/layout.md, "The fold decision"). Android asserts the same
/// file, so a change to either platform's column rule fails on both sides.
struct FoldFixtureTests {
  private struct Case: Decodable {
    struct Fold: Decodable { var minX: CGFloat; var maxX: CGFloat }
    struct Expected: Decodable {
      var leftColumns: Int; var rightColumns: Int
      var leftWidth: CGFloat; var rightWidth: CGFloat; var gutter: CGFloat
    }
    var name: String
    var contentWidth: CGFloat
    var fold: Fold
    var expected: Expected?
  }

  private static func cases() throws -> [Case] {
    struct File: Decodable { var cases: [Case] }
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("fold-cases.json"))
    return try JSONDecoder().decode(File.self, from: data).cases
  }

  @Test("every fold case yields the shared column counts and widths, and the widths sum to the content")
  func foldCases() throws {
    let all = try Self.cases()
    #expect(!all.isEmpty)
    for c in all {
      let frame = CGRect(x: c.fold.minX, y: 0, width: c.fold.maxX - c.fold.minX, height: 800)
      let plan = IngredientGridPlan.make(width: c.contentWidth, folds: [(frame, true)])
      guard let e = c.expected else {
        #expect(plan == nil, "\(c.name)")
        continue
      }
      let p = try #require(plan, "\(c.name)")
      #expect(p.leftColumns == e.leftColumns, "\(c.name)")
      #expect(p.rightColumns == e.rightColumns, "\(c.name)")
      #expect(p.leftWidth == e.leftWidth, "\(c.name)")
      #expect(p.rightWidth == e.rightWidth, "\(c.name)")
      #expect(p.gutter == e.gutter, "\(c.name)")
      // The review's overflow: columns plus the spacing between them must equal the content.
      let columns = p.columns
      let total = columns.map(\.width).reduce(0, +) + columns.dropLast().map(\.spacingAfter).reduce(0, +)
      #expect(abs(total - c.contentWidth) < 0.001, "\(c.name): \(total) != \(c.contentWidth)")
    }
  }

  @Test("an occlusion that is a horizontal island does not split columns")
  func horizontalOcclusionIgnored() {
    let island = CGRect(x: 400, y: 0, width: 120, height: 36)
    #expect(IngredientGridPlan.make(width: 1000, folds: [(island, true)]) == nil)
  }
}

/// contracts/filtering.md normalisation, driven by the fixture catalog's awkward names.
struct IngredientNameNormalisationTests {
  @Test("the fixture catalog's names normalise as the contract says",
        arguments: [
          ("Islay Scotch", "islay scotch"),  // capital I must not become dotless under tr_TR
          ("Rakı", "rakı"),  // dotless ı survives; it is not a diacritic
          ("Weißbier", "weissbier"),  // eszett expands
          ("WEIẞBIER", "weissbier"),  // capital eszett too
          ("Crème de Cassis", "creme de cassis"),
          ("Rødgrød Cordial", "rødgrød cordial"),  // ø is a letter, not a base plus a mark
          ("  Gin  ", "gin")
        ])
  func normalises(input: String, expected: String) {
    #expect(normalizeIngredientName(input) == expected)
  }

  @Test("the result does not depend on the process locale")
  func localeInvariant() {
    // The hazard the contract names: a locale-aware lowercasing turns I into ı under Turkish.
    #expect("ISLAY".lowercased(with: Locale(identifier: "tr_TR")) == "ıslay")
    #expect(normalizeIngredientName("ISLAY") == "islay")
  }

  @Test("every name in filter-cases.json normalises to a distinct value")
  func fixtureNamesAreDistinct() throws {
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("filter-cases.json"))
    let root = try #require(JSONSerialization.jsonObject(with: data) as? [String: Any])
    let names = (root["ingredients"] as? [[String: Any]] ?? []).compactMap { $0["name"] as? String }
    #expect(!names.isEmpty)
    #expect(Set(names.map(normalizeIngredientName)).count == names.count)
  }
}

/// US2/US3 transitions at the state layer, against the real store over an in-memory container.
@MainActor
struct IngredientsPantryFeatureTests {
  let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")!

  private func store(
    fixture: String = "valid-minimal.json", pantry: PantryClient? = nil,
    orphans: LockIsolated<[Int]> = LockIsolated([]),
    failures: LockIsolated<[String]> = LockIsolated([])
  ) -> TestStoreOf<IngredientsFeature> {
    let store = TestStore(initialState: IngredientsFeature.State()) {
      IngredientsFeature()
    } withDependencies: {
      let diagnostics = DiagnosticsClient(
        recordSkip: { _ in }, recordIngredientSkip: { _ in }, recordFailure: { _ in },
        recordOrphanedPantry: { count in orphans.withValue { $0.append(count) } },
        recordPantryFailure: { op, type in failures.withValue { $0.append("\(op):\(type)") } }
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
    #expect(failures.value == ["write:PantryFailure"])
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

  /// SC-002 at the state layer. iOS has no SwiftUI semantics harness here, so what is pinned is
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
