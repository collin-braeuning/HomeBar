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
    "specs/001-recipe-catalog-browsing/contracts/fixtures", isDirectory: true)

  static let shippedCatalog: URL = repoRoot.appendingPathComponent(
    "ios/HomeBar/Resources/recipes.json")

  static func fixtureURL(_ name: String) -> URL {
    fixturesDirectory.appendingPathComponent(name)
  }

  /// A `CatalogClient` that decodes the named fixture file.
  static func client(fixture name: String) -> CatalogClient {
    let url = fixtureURL(name)
    return .decoding(loadCatalogData: { try Data(contentsOf: url) })
  }
}
