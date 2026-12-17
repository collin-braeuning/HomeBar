import ComposableArchitecture
import SwiftUI

@main
struct HomeBarApp: App {
  @MainActor
  private static let store = Store(initialState: RootFeature.State()) {
    RootFeature()
  }

  var body: some Scene {
    WindowGroup {
      RootView(store: Self.store)
    }
  }
}
