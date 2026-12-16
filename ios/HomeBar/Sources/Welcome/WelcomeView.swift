import ComposableArchitecture
import SwiftUI

struct WelcomeView: View {
  let store: StoreOf<WelcomeFeature>

  var body: some View {
    VStack(spacing: 16) {
      Image(systemName: "wineglass")
        .font(.system(size: 72, weight: .light))
        .foregroundStyle(.tint)
        .accessibilityHidden(true)

      Text(store.greeting)
        .font(.largeTitle.weight(.semibold))
        .multilineTextAlignment(.center)

      Text("Pour from what you already own.")
        .font(.subheadline)
        .foregroundStyle(.secondary)
        .multilineTextAlignment(.center)
    }
    .padding()
    .frame(maxWidth: .infinity, maxHeight: .infinity)
    .background(Color(.systemBackground))
    .onAppear { store.send(.onAppear) }
  }
}

#Preview {
  WelcomeView(
    store: Store(initialState: WelcomeFeature.State()) {
      WelcomeFeature()
    }
  )
}
