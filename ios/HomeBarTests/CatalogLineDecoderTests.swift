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
    #expect(result.recipes.first?.ingredients.first?.amount == 60)
  }

  @Test("the bounds, 1 and 10000, load", arguments: [1, 10_000])
  func bounds(amount: Int) throws {
    let result = try decode(#""amount": \#(amount)"#)
    #expect(result.recipes.first?.ingredients.first?.amount == amount)
  }

  @Test("null means none for amount, unit and optional")
  func nulls() throws {
    let result = try decode(#""amount": null, "unit": null, "optional": null"#)
    let line = try #require(result.recipes.first?.ingredients.first)
    #expect(line.amount == nil)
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
