import ComposableArchitecture
import SwiftUI

struct RootView: View {
  @Bindable var store: StoreOf<RootFeature>

  var body: some View {
    // TabView keeps each destination's view hierarchy alive, so each list's scroll position
    // survives a switch without the store knowing about it. Selection lives in the store
    // (SHL-004, SHL-005; why: 002 research R10).
    TabView(selection: $store.destination.sending(\.destinationSelected)) {
      CatalogSplitView(store: store.scope(state: \.catalog, action: \.catalog))
        .tabItem { Label(Copy.Destination.recipes, systemImage: "wineglass") }
        .tag(RootFeature.Destination.recipes)
      IngredientsView(store: store.scope(state: \.ingredients, action: \.ingredients))
        .tabItem { Label(Copy.Destination.ingredients, systemImage: "list.bullet") }
        .tag(RootFeature.Destination.ingredients)
      SettingsView(store: store.scope(state: \.settings, action: \.settings))
        .tabItem { Label(Copy.Destination.settings, systemImage: "gearshape") }
        .tag(RootFeature.Destination.settings)
    }
    // The app has no accent color of its own beyond ink (SHL-055).
    .tint(Palette.ink)
  }
}
