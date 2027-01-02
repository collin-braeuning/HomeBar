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
    /// True only in the reporting test build, which has two more rows.
    var reportingTest = ReportingTest.isOn
    /// Which store "Test error" reports next.
    var isPantryErrorNext = true
  }

  enum Action: Equatable {
    case privacyPolicyTapped
    case testCrashTapped
    case testErrorTapped
  }

  @Dependency(\.openURL) var openURL
  @Dependency(\.diagnostics) var diagnostics

  var body: some ReducerOf<Self> {
    Reduce { state, action in
      switch action {
      // The device's browser loads the page, not the app.
      case .privacyPolicyTapped:
        return .run { [openURL] _ in await openURL(Self.privacyPolicy) }

      case .testCrashTapped:
        guard state.reportingTest else { return .none }
        fatalError(ReportingTest.name)

      // The two store failures in turn, each a report of its own name.
      case .testErrorTapped:
        guard state.reportingTest else { return .none }
        if state.isPantryErrorNext {
          diagnostics.recordPantryFailure(.write, ReportingTest.name)
        } else {
          diagnostics.recordPreferencesFailure(.write, ReportingTest.name)
        }
        state.isPantryErrorNext.toggle()
        return .none
      }
    }
  }
}
