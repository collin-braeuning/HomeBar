import ComposableArchitecture
import SwiftUI

@main
struct HomeBarApp: App {
  @MainActor
  private static let store = Store(initialState: WelcomeFeature.State()) {
    WelcomeFeature()
  }

  var body: some Scene {
    WindowGroup {
      WelcomeView(store: Self.store)
    }
  }
}
