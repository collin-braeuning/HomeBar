import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

struct LaunchArgumentsTests {
  @Test func recognisedValueSelectsThatDestination() {
    #expect(LaunchArguments.startDestination(from: ["HomeBar", "-startDestination", "ingredients"]) == .ingredients)
    #expect(LaunchArguments.startDestination(from: ["-startDestination", "recipes"]) == .recipes)
    #expect(LaunchArguments.startDestination(from: ["-startDestination", "settings"]) == .settings)
  }

  @Test func absentArgumentGivesDefault() {
    #expect(LaunchArguments.startDestination(from: ["HomeBar"]) == nil)
    #expect(LaunchArguments.startDestination(from: ["-startDestination"]) == nil)
  }

  @Test func unrecognisedValueGivesDefault() {
    #expect(LaunchArguments.startDestination(from: ["-startDestination", "bogus"]) == nil)
  }

  private static let oldFashioned = UUID(uuidString: "6aa052e5-d35d-5d5e-8e77-8abaa15963e9")!

  @Test func startRecipeParsesAValidID() {
    #expect(
      LaunchArguments.startRecipe(from: ["HomeBar", "-startRecipe", Self.oldFashioned.uuidString]) == Self.oldFashioned
    )
  }

  @Test func startRecipeAbsentOrMalformedGivesNil() {
    #expect(LaunchArguments.startRecipe(from: ["HomeBar"]) == nil)
    #expect(LaunchArguments.startRecipe(from: ["-startRecipe"]) == nil)
    #expect(LaunchArguments.startRecipe(from: ["-startRecipe", "not-a-uuid"]) == nil)
  }

  private static let scenarioPath = "/repo/specs/contracts/screenshots/scenarios.json"

  @Test func startScenarioReadsTheIDAndTheFile() throws {
    let arguments = ["HomeBar", "-startScenario", "recipe-list-store", "-scenarioFile", Self.scenarioPath]
    let request = try #require(LaunchArguments.startScenario(from: arguments)).get()
    #expect(request.id == "recipe-list-store")
    #expect(request.file.path == Self.scenarioPath)
    #expect(request.fixturesDirectory.path == "/repo/specs/contracts/fixtures")
  }

  @Test func noStartScenarioGivesNil() {
    #expect(LaunchArguments.startScenario(from: ["HomeBar"]) == nil)
    #expect(LaunchArguments.startScenario(from: ["-scenarioFile", Self.scenarioPath]) == nil)
  }

  /// SCI-021: a failure, never nil, which would start the app on its stored data.
  @Test(arguments: [
    ["-startScenario"],
    ["-startScenario", "recipe-list"],
    ["-startScenario", "recipe-list", "-scenarioFile"],
    ["-startScenario", "recipe-list", "-scenarioFile", "scenarios.json"]
  ])
  func incompleteStartScenarioFails(arguments: [String]) {
    #expect(throws: ScenarioError.self) {
      try LaunchArguments.startScenario(from: arguments)?.get()
    }
    #expect(LaunchArguments.startScenario(from: arguments) != nil)
  }

  @MainActor
  private func load(pending: Recipe.ID?) async throws -> CatalogFeature.State {
    var initial = CatalogFeature.State()
    initial.pendingSelectionID = pending
    let store = TestStore(initialState: initial) {
      CatalogFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: "valid-minimal.json", diagnostics: FixtureLoader.silentDiagnostics
      )
    }
    store.exhaustivity = .off
    await store.send(.onAppear)
    await store.receive(\.loadFinished)
    return store.state
  }

  @MainActor
  @Test func pendingRecipeIsSelectedWhenCatalogLoads() async throws {
    let expected = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let id = try #require(expected.recipes.first).id
    let state = try await load(pending: id)
    #expect(state.selectedRecipeID == id)
    #expect(state.selectedRecipe?.id == id)
    #expect(state.pendingSelectionID == nil)
  }

  @MainActor
  @Test func noPendingRecipeLeavesNothingSelected() async throws {
    let state = try await load(pending: nil)
    #expect(state.selectedRecipeID == nil)
  }

  @MainActor
  @Test func unknownPendingRecipeFallsBackToTheList() async throws {
    let state = try await load(pending: UUID())
    #expect(state.selectedRecipeID == nil)
    #expect(state.selectedRecipe == nil)
    #expect(state.pendingSelectionID == nil)
    if case .loaded = state.status {} else { Issue.record("expected loaded list") }
  }
}
