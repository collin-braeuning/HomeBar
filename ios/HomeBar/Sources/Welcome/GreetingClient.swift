import Dependencies
import Foundation

/// Supplies the app's welcome copy.
///
/// The greeting is trivial today, but it exists as a dependency so the walking
/// skeleton proves the thing that matters: every reducer input is injectable and
/// overridable from a test. See Constitution Principle II.
struct GreetingClient: Sendable {
  var welcome: @Sendable () -> String
}

extension GreetingClient: DependencyKey {
  static let liveValue = GreetingClient(
    welcome: { String(localized: "Welcome to Home Bar") }
  )
}

extension DependencyValues {
  var greeting: GreetingClient {
    get { self[GreetingClient.self] }
    set { self[GreetingClient.self] = newValue }
  }
}
