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
