import Foundation
import Testing

@testable import HomeBar

/// Line values the shared fixtures cannot separate: how one line's keys combine, and which
/// numbers count as whole (`specs/008-recipe-options/contracts/catalog-format-v3.md`).
struct CatalogLineDecoderTests {
  private static let gin = "a1000000-0000-4000-8000-000000000001"

  /// A one-recipe catalog whose single line has `keys` beside its `ingredientId`.
  private func decode(_ keys: String) throws -> CatalogLoadResult {
    let json = """
      {"schemaVersion": 4,
       "ingredients": [{"id": "\(Self.gin)", "name": "Gin", "category": "spirit"}],
       "recipes": [{
         "id": "1b4e28ba-2fa1-11d2-883f-0016d3cca427", "name": "One", "descriptor": "One line",
         "source": {"name": "HomeBar"},
         "ingredients": [{"ingredientId": "\(Self.gin)", \(keys)}],
         "steps": [], "updatedAt": "2026-12-23T00:00:00Z", "deletedAt": null, "ownerId": null
       }]}
      """
    return try CatalogDecoder.decode(Data(json.utf8))
  }

  @Test(
    "a bad amount beside a valid unit reports only the amount",
    arguments: ["0", "-1", "2.5", "true", #""60""#, "10001"]
  )
  func badAmountWithUnit(amount: String) throws {
    let result = try decode(#""amount": \#(amount), "unit": "ml""#)
    #expect(result.skips.map(\.field) == [["ingredients[0].amount"]])
  }

  @Test("a whole number loads however it is written", arguments: ["60", "60.0"])
  func wholeAmount(amount: String) throws {
    let result = try decode(#""amount": \#(amount), "unit": "ml""#)
    #expect(result.skips.isEmpty)
    #expect(result.recipes.first?.ingredients.first?.amountQuarters == 240)
  }

  @Test("the bounds, 1 and 10000, load", arguments: [1, 10_000])
  func bounds(amount: Int) throws {
    let result = try decode(#""amount": \#(amount)"#)
    #expect(result.recipes.first?.ingredients.first?.amountQuarters == amount * 4)
  }

  @Test("null means none for amount, unit and optional")
  func nulls() throws {
    let result = try decode(#""amount": null, "unit": null, "optional": null"#)
    let line = try #require(result.recipes.first?.ingredients.first)
    #expect(line.amountQuarters == nil)
    #expect(line.unit == nil)
    #expect(!line.optional)
  }

  @Test(
    "only a JSON true makes a line optional, and nothing else is a fault",
    arguments: ["false", "0", "1", #""true""#, "[true]", "{}"]
  )
  func malformedOptional(value: String) throws {
    let result = try decode(#""optional": \#(value)"#)
    #expect(result.skips.isEmpty)
    #expect(result.recipes.first?.ingredients.map(\.optional) == [false])
  }

  @Test("a unit with a null amount is a unit with no amount")
  func unitWithNullAmount() throws {
    let result = try decode(#""amount": null, "unit": "dash""#)
    #expect(result.skips.map(\.field) == [["ingredients[0].unit"]])
  }

  @Test("a measure key is a fault even when null")
  func nullMeasure() throws {
    let result = try decode(#""measure": null"#)
    #expect(result.skips.map(\.field) == [["ingredients[0].measure"]])
  }
}

/// The contract's `source.url` table, row for row
/// (`specs/009-recipe-source/contracts/catalog-format-v4.md`).
struct CatalogSourceURLTests {
  /// A one-recipe catalog whose source carries `url`, written as JSON.
  private func decode(url: String) throws -> CatalogLoadResult {
    let json = """
      {"schemaVersion": 4,
       "ingredients": [{"id": "a1000000-0000-4000-8000-000000000001", "name": "Gin", "category": "spirit"}],
       "recipes": [{
         "id": "1b4e28ba-2fa1-11d2-883f-0016d3cca427", "name": "One", "descriptor": "One line",
         "source": {"name": "IBA", "url": \(url)},
         "ingredients": [{"ingredientId": "a1000000-0000-4000-8000-000000000001"}],
         "steps": [], "updatedAt": "2026-12-24T00:00:00Z", "deletedAt": null, "ownerId": null
       }]}
      """
    return try CatalogDecoder.decode(Data(json.utf8))
  }

  @Test(
    "an accepted web address loads as written",
    arguments: [
      "https://iba-world.com",
      "https://iba-world.com/cocktails/all-cocktails/?page=2#top",
      "https://example.com/caf%C3%A9"
    ]
  )
  func accepted(url: String) throws {
    let result = try decode(url: "\"\(url)\"")
    #expect(result.skips.isEmpty)
    #expect(result.recipes.first?.source?.url?.absoluteString == url)
  }

  @Test(
    "anything else skips the recipe at source.url",
    arguments: [
      #""http://iba-world.com""#,
      #""iba-world.com""#,
      #""https://""#,
      #""https://localhost/""#,
      #""https://iba-world.com/a b""#,
      #""https://example.com/%zz""#,
      #""https://iba-world.com/\n""#,
      #""javascript:alert(1)""#,
      #""""#,
      "3"
    ]
  )
  func refused(url: String) throws {
    let result = try decode(url: url)
    #expect(result.recipes.isEmpty)
    #expect(result.skips.map(\.field) == [["source.url"]])
  }

  @Test("a null url means none")
  func null() throws {
    let result = try decode(url: "null")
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
