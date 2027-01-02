import ComposableArchitecture
import Foundation

/// The Settings destination (SHL-059 to SHL-061). It reads nothing from the catalog, so it has no
/// loading, empty or error state.
@Reducer
struct SettingsFeature {
  /// The published privacy policy (SHL-060). The one place its address is.
  static let privacyPolicy = URL(string: "https://collin-braeuning.github.io/HomeBar/privacy")!

  @ObservableState
  struct State: Equatable {
    var version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""
  }

  enum Action: Equatable {
    case privacyPolicyTapped
  }

  @Dependency(\.openURL) var openURL

  var body: some ReducerOf<Self> {
    Reduce { _, action in
      switch action {
      // The device's browser loads the page, not the app.
      case .privacyPolicyTapped:
        .run { [openURL] _ in await openURL(Self.privacyPolicy) }
      }
    }
  }
}
