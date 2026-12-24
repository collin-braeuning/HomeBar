import Dependencies
import Foundation

@testable import HomeBar

/// Reads the canonical contract fixtures straight from `specs/`, resolved from this
/// file's own location, so there is no third copy to drift. `Bundle.main` inside a test
/// bundle is not the app bundle, so tests never rely on it for fixtures.
enum FixtureLoader {
  /// `<repo>/ios/HomeBarTests/FixtureLoader.swift` -> `<repo>`
  static let repoRoot: URL = URL(fileURLWithPath: #filePath)
    .deletingLastPathComponent()  // HomeBarTests
    .deletingLastPathComponent()  // ios
    .deletingLastPathComponent()  // repo root

  static let fixturesDirectory: URL = repoRoot.appendingPathComponent(
    "specs/contracts/fixtures", isDirectory: true
  )

  static let shippedCatalog: URL = repoRoot.appendingPathComponent(
    "ios/HomeBar/Resources/catalog.json"
  )

  static func fixtureURL(_ name: String) -> URL {
    fixturesDirectory.appendingPathComponent(name)
  }

  /// A `CatalogClient` that decodes the named fixture file.
  static func client(fixture name: String) -> CatalogClient {
    let url = fixtureURL(name)
    return .decoding(loadCatalogData: { try Data(contentsOf: url) })
  }

  /// A fresh shared load over the named fixture, reporting to `diagnostics`.
  static func sharedCatalog(fixture name: String, diagnostics: DiagnosticsClient) -> SharedCatalog {
    .loadingOnce(client: client(fixture: name), diagnostics: diagnostics)
  }

  /// A `client(fixture:)` that counts its reads.
  static func countingClient(fixture name: String, reads: LockIsolated<Int>) -> CatalogClient {
    let client = client(fixture: name)
    return CatalogClient(load: {
      reads.withValue { $0 += 1 }
      return try client.load()
    })
  }

  /// For tests that assert nothing about what is reported.
  static let silentDiagnostics = DiagnosticsClient(
    recordSkip: { _ in }, recordIngredientSkip: { _ in }, recordFailure: { _ in },
    recordOrphanedPantry: { _ in }
  )
}
