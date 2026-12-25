import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

struct CatalogClientTests {
  private func id(_ number: Int) -> UUID {
    UUID(uuidString: String(format: "a1000000-0000-4000-8000-%012d", number))!
  }

  private func line(
    _ ingredient: Int,
    amount: Int? = nil,
    unit: LineUnit? = nil,
    preparation: String? = nil,
    optional: Bool = false
  ) -> RecipeIngredientLine {
    RecipeIngredientLine(
      ingredientId: id(ingredient), amount: amount, unit: unit, preparation: preparation,
      optional: optional
    )
  }

  @Test("valid-minimal: 2 recipes, 4+ ingredients resolved, every line shape and empty steps preserved")
  func validMinimal() throws {
    let result = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    #expect(result.recipes.count == 2)
    #expect(result.ingredients.count == 7)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.recipes.contains { $0.steps.isEmpty })
    let lines = result.recipes.flatMap(\.ingredients)
    #expect(lines.contains { $0.amount == nil && $0.unit == nil })
    #expect(lines.contains { $0.unit == .milliliters })
    #expect(lines.contains { $0.unit == .dash })
    #expect(lines.contains { $0.optional })
    // Every line resolves, and the same ingredient carries a different measure per recipe.
    let known = Set(result.ingredients.map(\.id))
    #expect(result.recipes.flatMap(\.ingredients).allSatisfy { known.contains($0.ingredientId) })
  }

  @Test("empty-catalog: empty state, not an error")
  func emptyCatalog() throws {
    let result = try FixtureLoader.client(fixture: "empty-catalog.json").load()
    #expect(result.recipes.isEmpty)
    #expect(result.ingredients.isEmpty)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
  }

  @Test("one-malformed-entry: 2 loaded, 1 skip at index 1 for ingredients")
  func oneMalformedEntry() throws {
    let result = try FixtureLoader.client(fixture: "one-malformed-entry.json").load()
    #expect(result.recipes.map(\.name) == ["Daiquiri", "Negroni"])
    #expect(result.ingredients.count == 7)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.skips.count == 1)
    let skip = try #require(result.skips.first)
    #expect(skip.index == 1)
    #expect(skip.recipeId == UUID(uuidString: "2c9e6679-7425-40de-944b-e07fc1f90ae7"))
    #expect(skip.field == ["ingredients"])
    #expect(!skip.reason.isEmpty)
  }

  @Test("line-fields-v3: two recipes load, the other three report their line faults")
  func lineFields() throws {
    let result = try FixtureLoader.client(fixture: "line-fields-v3.json").load()
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.recipes.map(\.name) == ["Every Shape", "Bad Optional"])
    #expect(
      result.recipes.first?.ingredients == [
        line(1, amount: 60, unit: .milliliters),
        line(2, amount: 2, unit: .dash),
        line(3, amount: 1, preparation: "cube"),
        line(4),
        line(5, preparation: "wheel", optional: true)
      ]
    )
    // Bad Optional: `"yes"` and `1` load as required.
    #expect(result.recipes.last?.ingredients == [line(1), line(5)])
    #expect(result.skips.map(\.index) == [2, 3, 4])
    #expect(
      result.skips.map(\.field) == [
        (0..<4).map { "ingredients[\($0)].amount" },
        ["ingredients[0].unit", "ingredients[1].unit"],
        ["ingredients[0].measure"]
      ]
    )
  }

  @Test("dangling-reference: second recipe skipped at ingredients[1].ingredientId")
  func danglingReference() throws {
    let result = try FixtureLoader.client(fixture: "dangling-reference.json").load()
    #expect(result.recipes.map(\.name) == ["Daiquiri"])
    #expect(result.ingredients.count == 7)
    #expect(result.ingredientSkips.isEmpty)
    let skip = try #require(result.skips.first)
    #expect(result.skips.count == 1)
    #expect(skip.index == 1)
    #expect(skip.recipeId == UUID(uuidString: "4c9e6679-7425-40de-944b-e07fc1f90ae7"))
    #expect(skip.field == ["ingredients[1].ingredientId"])
  }

  @Test("malformed-ingredient: one ingredient skipped, and its recipe cascades")
  func malformedIngredient() throws {
    let result = try FixtureLoader.client(fixture: "malformed-ingredient.json").load()
    #expect(result.ingredients.map(\.name) == ["Gin", "Sweet vermouth"])
    #expect(result.ingredientSkips.count == 1)
    let ingredientSkip = try #require(result.ingredientSkips.first)
    #expect(ingredientSkip.index == 1)
    #expect(ingredientSkip.ingredientId == id(6))
    #expect(ingredientSkip.field == ["category"])
    // Negroni names the skipped Campari; Gin and Vermouth does not.
    #expect(result.recipes.map(\.name) == ["Gin and Vermouth"])
    #expect(result.skips.count == 1)
    let recipeSkip = try #require(result.skips.first)
    #expect(recipeSkip.index == 0)
    #expect(recipeSkip.field == ["ingredients[1].ingredientId"])
  }

  @Test("unreferenced-ingredient: loads normally with no skips")
  func unreferencedIngredient() throws {
    let result = try FixtureLoader.client(fixture: "unreferenced-ingredient.json").load()
    #expect(result.recipes.count == 1)
    #expect(result.ingredients.count == 8)
    #expect(result.ingredients.contains { $0.name == "Orgeat" })
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
  }

  @Test("empty-ingredients: every recipe skipped, both lists empty, not an error")
  func emptyIngredients() throws {
    let result = try FixtureLoader.client(fixture: "empty-ingredients.json").load()
    #expect(result.recipes.isEmpty)
    #expect(result.ingredients.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.skips.count == 2)
    // Every line is unresolvable, and every line is reported: 4 lines, then 3.
    #expect(result.skips.map(\.field) == [
      (0..<4).map { "ingredients[\($0)].ingredientId" },
      (0..<3).map { "ingredients[\($0)].ingredientId" }
    ])
  }

  @Test("multiple-failures: every failing field reported, sorted by code point")
  func multipleFailures() throws {
    let result = try FixtureLoader.client(fixture: "multiple-failures.json").load()
    #expect(result.recipes.map(\.name) == ["Negroni"])
    #expect(result.skips.count == 2)
    let three = try #require(result.skips.first { $0.index == 1 })
    #expect(
      three.field == ["ingredients[0].ingredientId", "ingredients[1].amount", "steps[1]"]
    )
    let order = try #require(result.skips.first { $0.index == 2 })
    // `[10]` before `[2]` is the contract, not a bug.
    #expect(order.field == ["ingredients[10].amount", "ingredients[2].amount"])
  }

  @Test("absent-metadata-key: an absent key is a fault even where null is legal")
  func absentMetadataKey() throws {
    let result = try FixtureLoader.client(fixture: "absent-metadata-key.json").load()
    #expect(result.recipes.map(\.name) == ["Negroni"])
    #expect(result.skips.count == 2)
    let noDeleted = try #require(result.skips.first { $0.index == 1 })
    #expect(noDeleted.field == ["deletedAt"])
    let noMeta = try #require(result.skips.first { $0.index == 2 })
    #expect(noMeta.field == ["deletedAt", "ownerId"])
  }

  @Test("accumulation-edges: ingredient and recipe faults accumulate; malformed entries reserve nothing")
  func accumulationEdges() throws {
    let result = try FixtureLoader.client(fixture: "accumulation-edges.json").load()
    #expect(result.ingredients.count == 2)
    #expect(result.recipes.count == 1)
    #expect(result.ingredientSkips.map(\.field) == [["category", "name"], ["category", "id"], ["category"]])
    #expect(result.ingredientSkips.map(\.index) == [2, 3, 4])
    #expect(result.skips.map(\.field) == [
      ["ingredients", "name"], ["ingredients", "name"], ["ingredients", "name"], ["descriptor", "id"]
    ])
    #expect(result.skips.map(\.index) == [1, 2, 3, 4])
  }

  @Test("mixed-case-ids: ids compare case-insensitively; a case-only duplicate is skipped")
  func mixedCaseIds() throws {
    let result = try FixtureLoader.client(fixture: "mixed-case-ids.json").load()
    #expect(result.ingredients.count == 2)
    #expect(result.recipes.count == 1)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.map(\.field) == [["id"]])
    #expect(result.ingredientSkips.map(\.index) == [2])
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

  @Test("shipped catalog.json decodes to exactly 24 recipes and 76 ingredients, no skips")
  func shippedCatalogCount() throws {
    let url = FixtureLoader.shippedCatalog
    let client = CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: url) })
    let result = try client.load()
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.recipes.count == 24)
    #expect(result.ingredients.count == 76)
    let homeBar = RecipeSource(name: "HomeBar", edition: nil, collection: nil)
    #expect(result.recipes.allSatisfy { $0.source == homeBar })
  }

  @Test("live client finds catalog.json in the app bundle")
  func liveBundleCatalog() throws {
    let result = try CatalogClient.liveValue.load()
    #expect(result.recipes.count == 24)
    #expect(result.ingredients.count == 76)
  }

  @Test("an unknown category fails rather than coercing to other")
  func categoryIsStrict() {
    #expect(IngredientCategory(rawValue: "aperitivo") == nil)
    #expect(IngredientCategory.allCases.count == 8)
  }

  /// SC-001's structure (T109), not its one-second figure: reaching the list reads the app
  /// bundle and does nothing else. The first two checks are type-level and so cannot rot; the
  /// third scans source, which is weaker and is labelled as such.
  @Test("the ingredient list is reached from the bundle: no network, no prompt, no migration")
  func firstPaintPathIsLocal() throws {
    // Synchronous and non-async: the type itself cannot await a network round trip.
    let load: @Sendable () throws -> CatalogLoadResult = CatalogClient.liveValue.load
    _ = load

    // The shipped file decodes through the same client with only a file read supplied.
    let url = FixtureLoader.shippedCatalog
    let result = try CatalogClient.decoding(loadCatalogData: { try Data(contentsOf: url) }).load()
    #expect(!result.ingredients.isEmpty)

    // Source scan of the load path: bundle read, and none of the APIs that would add a network
    // call, a permission prompt or a store migration.
    let source = try String(
      contentsOf: FixtureLoader.repoRoot.appendingPathComponent(
        "ios/HomeBar/Sources/Catalog/CatalogClient.swift"
      ), encoding: .utf8
    )
    // Line decoding is part of the load path too.
    + String(
      contentsOf: FixtureLoader.repoRoot.appendingPathComponent(
        "ios/HomeBar/Sources/Catalog/CatalogLineDecoder.swift"
      ), encoding: .utf8
    )
    #expect(source.contains("Bundle.main.url(forResource: \"catalog\""))
    for forbidden in [
      "URLSession", "URLRequest", "NWConnection", "UNUserNotificationCenter",
      "requestAuthorization", "CLLocationManager", "AVCaptureDevice", "SwiftData",
      "ModelContainer", "migration"
    ] {
      #expect(!source.contains(forbidden), "catalog load path references \(forbidden)")
    }
  }
}

// MARK: - Versions and sources

extension CatalogClientTests {
  @Test("v1-document: well-formed version 1 is refused, not read")
  func v1Document() {
    #expect(throws: CatalogError.unsupportedSchemaVersion(1)) {
      try FixtureLoader.client(fixture: "v1-document.json").load()
    }
  }

  @Test("v2-document: well-formed version 2 is refused, not read")
  func v2Document() {
    #expect(throws: CatalogError.unsupportedSchemaVersion(2)) {
      try FixtureLoader.client(fixture: "v2-document.json").load()
    }
  }

  @Test("v3-document: well-formed version 3 is refused, not read")
  func v3Document() {
    #expect(throws: CatalogError.unsupportedSchemaVersion(3)) {
      try FixtureLoader.client(fixture: "v3-document.json").load()
    }
  }

  @Test("source-fields: three recipes load, one with no source, the other four report their faults")
  func sourceFields() throws {
    let result = try FixtureLoader.client(fixture: "source-fields.json").load()
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.recipes.map(\.name) == ["All Fields", "Null Edition", "No Source"])
    #expect(
      result.recipes.map(\.source) == [
        RecipeSource(name: "IBA Official Cocktails", edition: "2023", collection: "The Unforgettables"),
        RecipeSource(name: "HomeBar", edition: nil, collection: nil),
        nil
      ]
    )
    #expect(result.skips.map(\.index) == [3, 4, 5, 6])
    #expect(
      result.skips.map(\.field) == [
        ["source"], ["source.name"], ["source.collection", "source.edition"], ["name"]
      ]
    )
  }

  /// A one-recipe catalog whose recipe carries `source` as written.
  private func decode(source: String) throws -> CatalogLoadResult {
    let json = """
      {"schemaVersion": 4,
       "ingredients": [{"id": "\(id(1))", "name": "Gin", "category": "spirit"}],
       "recipes": [{
         "id": "1b4e28ba-2fa1-11d2-883f-0016d3cca427", "name": "One", "descriptor": "One line",
         "source": \(source), "ingredients": [{"ingredientId": "\(id(1))"}],
         "steps": [], "updatedAt": "2026-12-24T00:00:00Z", "deletedAt": null, "ownerId": null
       }]}
      """
    return try CatalogDecoder.decode(Data(json.utf8))
  }

  @Test(
    "a malformed source skips the recipe at the exact path",
    arguments: [
      ("[]", "source"),
      ("3", "source"),
      ("{}", "source.name"),
      (#"{"name": null}"#, "source.name"),
      (#"{"name": 3}"#, "source.name"),
      (#"{"name": "IBA", "edition": 2023}"#, "source.edition"),
      (#"{"name": "IBA", "collection": " "}"#, "source.collection")
    ]
  )
  func malformedSource(source: String, field: String) throws {
    let result = try decode(source: source)
    #expect(result.recipes.isEmpty)
    #expect(result.skips.map(\.field) == [[field]])
  }

  @Test("a null source means none")
  func nullSource() throws {
    let result = try decode(source: "null")
    #expect(result.skips.isEmpty)
    #expect(result.recipes.map(\.name) == ["One"])
    #expect(result.recipes.first?.source == nil)
  }

  @Test("a null collection means none")
  func nullCollection() throws {
    let result = try decode(source: #"{"name": "IBA", "collection": null}"#)
    #expect(result.skips.isEmpty)
    #expect(result.recipes.map(\.source) == [RecipeSource(name: "IBA", edition: nil, collection: nil)])
  }
}

@Suite("RecipeSource")
struct RecipeSourceTests {
  /// The four rows of `specs/009-recipe-source/contracts/copy.md`.
  @Test(
    "the source line, visible and spoken",
    arguments: [
      (
        RecipeSource(name: "HomeBar", edition: nil, collection: nil),
        "Source: HomeBar", "Source, HomeBar"
      ),
      (
        RecipeSource(name: "IBA Official Cocktails", edition: "2023", collection: nil),
        "Source: IBA Official Cocktails (2023)", "Source, IBA Official Cocktails, 2023"
      ),
      (
        RecipeSource(name: "IBA Official Cocktails", edition: nil, collection: "New Era Drinks"),
        "Source: IBA Official Cocktails · New Era Drinks",
        "Source, IBA Official Cocktails, New Era Drinks"
      ),
      (
        RecipeSource(
          name: "IBA Official Cocktails", edition: "2023", collection: "The Unforgettables"
        ),
        "Source: IBA Official Cocktails (2023) · The Unforgettables",
        "Source, IBA Official Cocktails, 2023, The Unforgettables"
      )
    ]
  )
  func line(source: RecipeSource, visible: String, spoken: String) {
    #expect(source.displayText == visible)
    #expect(source.spokenText == spoken)
  }
}
