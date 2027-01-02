import ComposableArchitecture
import SwiftUI

@main
struct HomeBarApp: App {
  @MainActor
  private static let store = Store(initialState: initialState()) {
    RootFeature()
  }

  private static func initialState() -> RootFeature.State {
    var state = RootFeature.State()
    #if DEBUG
      if let destination = LaunchArguments.startDestination() { state.destination = destination }
      // `-startRecipe` implies the recipes destination, so it wins over a disagreeing
      // `-startDestination`. Detail opens once the async catalog load finishes.
      if let id = LaunchArguments.startRecipe() {
        state.destination = .recipes
        state.catalog.pendingSelectionID = id
      }
    #endif
    return state
  }

  var body: some Scene {
    WindowGroup {
      #if DEBUG
        // Reading `Self.store` would open the stored pantry, so a scenario never does (SCI-038).
        if let scenario = LaunchArguments.startScenario() {
          ScenarioStartView(request: scenario)
        } else {
          RootView(store: Self.store)
        }
      #else
        RootView(store: Self.store)
      #endif
    }
  }
}
