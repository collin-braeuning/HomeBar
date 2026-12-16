import Foundation
import Testing

@testable import HomeBar

struct CatalogClientTests {
  @Test("valid-minimal: 2 loaded, no skips, null measure and empty steps preserved")
  func validMinimal() throws {
    let result = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    #expect(result.recipes.count == 2)
    #expect(result.skips.isEmpty)
    #expect(result.recipes.contains { $0.steps.isEmpty })
    #expect(result.recipes.flatMap(\.ingredients).contains { $0.measure == nil })
  }

  @Test("empty-catalog: empty state, not an error")
  func emptyCatalog() throws {
    let result = try FixtureLoader.client(fixture: "empty-catalog.json").load()
    #expect(result.recipes.isEmpty)
    #expect(result.skips.isEmpty)
  }

  @Test("one-malformed-entry: 2 loaded, 1 skip at index 1 for ingredients")
  func oneMalformedEntry() throws {
    let result = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    #expect(result.recipes.map(\.name) == ["Daiquiri", "Negroni"])
    #expect(result.skips.count == 1)
    let skip = try #require(result.skips.first)
    #expect(skip.index == 1)
    #expect(skip.recipeId == UUID(uuidString: "2c9e6679-7425-40de-944b-e07fc1f90ae7"))
    #expect(skip.field == "ingredients")
    #expect(!skip.reason.isEmpty)
  }

  @Test("unknown-schema-version: refused outright")
  func unknownSchemaVersion() {
    #expect(throws: CatalogError.unsupportedSchemaVersion(99)) {
      try FixtureLoader.client(fixture: "unknown-schema-version.json").load()
    }
  }

  @Test("not-json: error, never the empty state")
  func notJSON() {
    #expect(throws: CatalogError.notJSON) {
      try FixtureLoader.client(fixture: "not-json.json").load()
    }
  }

  @Test("missing file is a catalog-level error")
  func missingFile() {
    #expect(throws: CatalogError.unreadable) {
      try FixtureLoader.client(fixture: "does-not-exist.json").load()
    }
  }

  @Test("shipped recipes.json decodes to exactly 24 recipes with no skips")
  func shippedCatalogCount() throws {
    let url = FixtureLoader.shippedCatalog
    let client = CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: url) })
    let result = try client.load()
    #expect(result.skips.isEmpty)
    #expect(result.recipes.count == 24)
  }

  @Test("live client finds recipes.json in the app bundle")
  func liveBundleCatalog() throws {
    let result = try CatalogClient.liveValue.load()
    #expect(result.recipes.count == 24)
  }
}
