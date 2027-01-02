import ComposableArchitecture
import SwiftUI

@main
struct HomeBarApp: App {
  init() {
    self.init(crashReporting: .liveValue)
  }

  /// Reporting starts before a store or the catalog is opened, so that a crash there is reported
  /// (SHL-063). The store below is made when `body` first reads it.
  init(crashReporting: CrashReporting) {
    crashReporting.start()
  }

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
      RootView(store: Self.store)
    }
  }
}
