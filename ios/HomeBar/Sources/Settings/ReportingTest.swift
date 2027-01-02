/// The reporting test build: a release build with "Test crash" and "Test error" in Settings, to
/// check that crashes and reports arrive (SCI-064). `make ios-reporting-test` sets the flag on its
/// command line, and no committed file does.
enum ReportingTest {
  static var isOn: Bool {
    #if REPORTING_TEST
      true
    #else
      false
    #endif
  }

  /// Developer-only rows, not part of the app's copy. The same words as on Android.
  static let crash = "Test crash"
  static let error = "Test error"

  /// The crash's message and each error's `error` detail.
  static let name = "ReportingTest"
}
