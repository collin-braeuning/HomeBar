import ComposableArchitecture

@Reducer
struct WelcomeFeature {
  @ObservableState
  struct State: Equatable {
    var greeting: String = ""
  }

  enum Action: Equatable {
    case onAppear
  }

  @Dependency(\.greeting) var greeting

  var body: some ReducerOf<Self> {
    Reduce { state, action in
      switch action {
      case .onAppear:
        state.greeting = greeting.welcome()
        return .none
      }
    }
  }
}
