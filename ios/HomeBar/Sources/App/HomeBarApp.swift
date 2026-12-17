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
    #endif
    return state
  }

  var body: some Scene {
    WindowGroup {
      RootView(store: Self.store)
    }
  }
}
