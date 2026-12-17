import ComposableArchitecture
import SwiftUI

@main
struct HomeBarApp: App {
  @MainActor
  private static let store = Store(initialState: CatalogFeature.State()) {
    CatalogFeature()
  }

  var body: some Scene {
    WindowGroup {
      CatalogListView(store: Self.store)
    }
  }
}
