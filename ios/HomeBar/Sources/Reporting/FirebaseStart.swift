import FirebaseCore

/// Starts Firebase, and does nothing else, so that a later part can use it without crash reporting.
enum FirebaseStart {
  /// Says whether Firebase started. `configure()` ends the app when the config file is missing or
  /// can't be read, so the options are loaded first.
  static func start() -> Bool {
    guard let options = FirebaseOptions.defaultOptions() else { return false }
    FirebaseApp.configure(options: options)
    return true
  }
}
