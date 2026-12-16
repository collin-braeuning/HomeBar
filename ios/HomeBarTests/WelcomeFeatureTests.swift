import ComposableArchitecture
import Testing

@testable import HomeBar

@MainActor
struct WelcomeFeatureTests {
  @Test("onAppear pulls the greeting from the injected client")
  func onAppearLoadsGreeting() async {
    let store = TestStore(initialState: WelcomeFeature.State()) {
      WelcomeFeature()
    } withDependencies: {
      $0.greeting.welcome = { "Welcome to Home Bar" }
    }

    await store.send(.onAppear) {
      $0.greeting = "Welcome to Home Bar"
    }
  }

  @Test("greeting starts empty so the view never renders stale copy")
  func initialStateIsEmpty() {
    #expect(WelcomeFeature.State().greeting.isEmpty)
  }
}
