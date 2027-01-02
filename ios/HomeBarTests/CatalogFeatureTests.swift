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
    failures: LockIsolated<[CatalogError]> = LockIsolated([])
  ) -> TestStoreOf<CatalogFeature> {
    TestStore(initialState: CatalogFeature.State()) {
      CatalogFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: fixture,
        diagnostics: DiagnosticsClient(
          recordSkip: { skip in skips.withValue { $0.append(skip) } },
          recordIngredientSkip: { skip in ingredientSkips.withValue { $0.append(skip) } },
          recordFailure: { failure in failures.withValue { $0.append(failure) } }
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
      $0.liquors = expected.liquors
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
  }

  @Test("the selected recipe reaches detail's state with its whole source")
  func selectedRecipeSource() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let second = try #require(expected.recipes.last)
    let store = store(fixture: "valid-minimal.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.liquors = expected.liquors
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    await store.send(.select(second.id)) { $0.selectedRecipeID = second.id }
    #expect(
      store.state.selectedRecipe?.source
        == RecipeSource(
          name: "IBA Official Cocktails", edition: "2023", collection: "The Unforgettables"
        )
    )
  }

  @Test("empty catalog reaches the empty state")
  func empty() async {
    let store = store(fixture: "empty-catalog.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .empty }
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
      $0.liquors = expected.liquors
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
      $0.liquors = expected.liquors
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
  private func run(_ fixture: String) async throws -> LoadRun {
    let skips = LockIsolated<[SkipRecord]>([])
    let ingredientSkips = LockIsolated<[IngredientSkipRecord]>([])
    let expected = try FixtureLoader.client(fixture: fixture).load()
    let store = store(fixture: fixture, skips: skips, ingredientSkips: ingredientSkips)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.liquors = expected.liquors
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    return LoadRun(state: store.state, skips: skips.value, ingredientSkips: ingredientSkips.value)
  }

  @Test("multiple-failures: one recipe in state, both skips carry sorted field lists")
  func multipleFailures() async throws {
    let outcome = try await run("multiple-failures.json")
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.skips.map(\.index) == [1, 2])
    #expect(
      outcome.skips.map(\.field) == [
        ["ingredients[0].ingredientId", "ingredients[1].amount", "steps[1]"],
        ["ingredients[10].amount", "ingredients[2].amount"]
      ]
    )
    #expect(outcome.ingredientSkips.isEmpty)
  }

  @Test("line-fields-v3.json: two recipes in state, three skips with their line paths")
  func lineFields() async throws {
    let outcome = try await run("line-fields-v3.json")
    #expect(loadedCount(outcome.state) == 2)
    guard case .loaded(let recipes) = outcome.state.status else {
      Issue.record("catalog not loaded")
      return
    }
    let badOptional = try #require(recipes.first { $0.name == "Bad Optional" })
    #expect(badOptional.ingredients.map(\.optional) == [false, false])
    #expect(outcome.skips.map(\.index) == [2, 3, 4])
    #expect(
      outcome.skips.map(\.field) == [
        (0..<4).map { "ingredients[\($0)].amount" },
        ["ingredients[0].unit", "ingredients[1].unit"],
        ["ingredients[0].measure"]
      ]
    )
    #expect(outcome.ingredientSkips.isEmpty)
  }

  @Test("absent-metadata-key: one recipe in state, absent keys reported")
  func absentMetadataKey() async throws {
    let outcome = try await run("absent-metadata-key.json")
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.skips.map(\.field) == [["deletedAt"], ["deletedAt", "ownerId"]])
    #expect(outcome.ingredientSkips.isEmpty)
  }

  @Test("accumulation-edges: both channels reach diagnostics with accumulated lists")
  func accumulationEdges() async throws {
    let outcome = try await run("accumulation-edges.json")
    #expect(outcome.state.ingredients.count == 2)
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.ingredientSkips.map(\.field) == [["category", "name"], ["category", "id"], ["category"]])
    #expect(outcome.skips.map(\.field) == [
      ["ingredients", "name"], ["ingredients", "name"], ["ingredients", "name"], ["descriptor", "id"]
    ])
  }

  @Test("mixed-case-ids: a case-only duplicate is skipped and the recipe still resolves")
  func mixedCaseIds() async throws {
    let outcome = try await run("mixed-case-ids.json")
    #expect(outcome.state.ingredients.count == 2)
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.ingredientSkips.map(\.field) == [["id"]])
    #expect(outcome.skips.isEmpty)
  }

  @Test("unreferenced-ingredient: loads, and the ingredient is in state")
  func unreferencedIngredient() async throws {
    let expected = try FixtureLoader.client(fixture: "unreferenced-ingredient.json").load()
    let store = store(fixture: "unreferenced-ingredient.json")
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) {
      $0.ingredients = IdentifiedArray(uniqueElements: expected.ingredients)
      $0.liquors = expected.liquors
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
      $0.liquors = expected.liquors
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
      $0.liquors = expected.liquors
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
    // No state change asserted: the flag is already set, so this is refused before it can
    // start a second read.
    await store.send(.onAppear)
    #expect(skips.value.count == 1)
  }

  @Test("an unknown schema version reaches the error state and is reported")
  func unsupportedSchemaVersion() async {
    let failures = LockIsolated<[CatalogError]>([])
    let store = store(fixture: "unknown-schema-version.json", failures: failures)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.unsupportedSchemaVersion(99)) }
    // A whole-catalog failure is observable, not just swallowed into a generic error view.
    #expect(failures.value == [.unsupportedSchemaVersion(99)])
  }

  @Test("a catalog-level failure is reported exactly once")
  func failureIsReported() async {
    let failures = LockIsolated<[CatalogError]>([])
    let store = store(fixture: "not-json.json", failures: failures)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.notJSON) }
    #expect(failures.value == [.notJSON])
  }
}

// MARK: - Versions and sources

extension CatalogFeatureTests {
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
      $0.liquors = expected.liquors
      $0.status = .loaded(IdentifiedArray(uniqueElements: expected.recipes))
    }
  }

  @Test("line-fields-iba.json: one recipe in state, seven skips with their line paths")
  func lineFieldsIBA() async throws {
    let outcome = try await run("line-fields-iba.json")
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.skips.map(\.index) == Array(1...7))
    #expect(
      outcome.skips.map(\.field) == [
        ["ingredients[0].amount"], ["ingredients[0].amount"], ["ingredients[0].amount"],
        ["ingredients[0].amount"], ["ingredients[0].unit"], ["ingredients[0].unit"],
        ["ingredients[0].amount", "ingredients[0].unit"]
      ]
    )
    #expect(outcome.ingredientSkips.isEmpty)
  }

  @Test(
    "an earlier version's document reaches the error state, not a read of its recipes",
    arguments: [
      (1, "v1-document.json"), (2, "v2-document.json"), (3, "v3-document.json"), (4, "v4-document.json"),
      (5, "v5-document.json"), (6, "v6-document.json"), (7, "v7-document.json"), (8, "v8-document.json"),
      (9, "v9-document.json"), (10, "v10-document.json")
    ]
  )
  func earlierDocument(version: Int, fixture: String) async {
    let failures = LockIsolated<[CatalogError]>([])
    let store = store(fixture: fixture, failures: failures)
    await store.send(.onAppear) { $0.hasStartedLoading = true }
    await store.receive(\.loadFinished) { $0.status = .failed(.unsupportedSchemaVersion(version)) }
    #expect(failures.value == [.unsupportedSchemaVersion(version)])
  }

  @Test("look-fields.json: fifteen recipes in state, twenty-four skips each reported once")
  func lookFields() async throws {
    let outcome = try await run("look-fields.json")
    #expect(loadedCount(outcome.state) == 15)
    #expect(outcome.skips.map(\.index) == Array(4...14) + Array(26...38))
    #expect(outcome.ingredientSkips.isEmpty)
  }

  @Test("liquors.json: everything loads, and nothing is skipped (CAT-076)")
  func liquors() async throws {
    let outcome = try await run("liquors.json")
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.skips.isEmpty)
    #expect(outcome.ingredientSkips.isEmpty)
    #expect(outcome.state.ingredients.compactMap(\.liquor) == ["Whiskey", "Gin", "No color", "Bad color"])
  }

  @Test("ingredient-colors.json: one recipe in state, one recipe and nine ingredients skipped")
  func ingredientColors() async throws {
    let outcome = try await run("ingredient-colors.json")
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.skips.map(\.index) == [1])
    #expect(outcome.ingredientSkips.map(\.index) == Array(3...11))
  }

  @Test("line-choices.json: one recipe in state, seven recipes and one ingredient skipped")
  func lineChoices() async throws {
    let outcome = try await run("line-choices.json")
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.skips.map(\.index) == Array(1...7))
    #expect(outcome.ingredientSkips.map(\.index) == [7])
  }

  @Test("source-fields.json: three recipes in state, five skips each reported once")
  func sourceFields() async throws {
    let outcome = try await run("source-fields.json")
    #expect(loadedCount(outcome.state) == 3)
    #expect(outcome.skips.map(\.index) == [3, 4, 5, 6, 7])
    #expect(
      outcome.skips.map(\.field) == [
        ["source"], ["source.name"], ["source.collection", "source.edition"], ["name"], ["source.url"]
      ]
    )
    #expect(outcome.ingredientSkips.isEmpty)
  }
}

private struct LoadRun {
  let state: CatalogFeature.State
  let skips: [SkipRecord]
  let ingredientSkips: [IngredientSkipRecord]
}

extension CatalogFeatureTests {
  @Test("unreadable-entries: entries, ids, lines, steps and timestamps that cannot be read are each reported")
  func unreadableEntries() async throws {
    let outcome = try await run("unreadable-entries.json")
    #expect(outcome.state.ingredients.count == 1)
    #expect(loadedCount(outcome.state) == 1)
    #expect(outcome.ingredientSkips.map(\.index) == [1, 2, 3])
    #expect(outcome.ingredientSkips.map(\.field) == [["ingredient"], ["id"], ["name"]])
    #expect(outcome.skips.map(\.index) == [1, 2, 3, 4, 5, 6])
    #expect(outcome.skips.map(\.field) == [
      ["recipe"],
      ["id"],
      ["ingredients[0]", "ingredients[1].ingredientId", "ingredients[2].ingredientId", "ingredients[3].preparation"],
      ["steps"],
      ["updatedAt"],
      ["updatedAt"]
    ])
  }
}
