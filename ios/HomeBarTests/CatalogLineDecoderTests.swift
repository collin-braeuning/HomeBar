import Foundation
import Testing

@testable import HomeBar

/// Line values the shared fixtures cannot separate: how one line's keys combine, and which
/// numbers an amount accepts (CAT-036 to CAT-039 in specs/areas/catalog-format.md).
struct CatalogLineDecoderTests {
  private static let gin = "a1000000-0000-4000-8000-000000000001"

  /// A one-recipe catalog whose single line has `keys` beside its `ingredientId`.
  private func decode(_ keys: String) throws -> CatalogLoadResult {
    let json = """
      {"schemaVersion": 10,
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
    arguments: ["0", "-1", "2.25", "22.4", "true", #""60""#, "10000.25", "10001"]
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

  @Test(
    "each unit takes the fractions the contract gives it, held as quarters",
    arguments: [
      ("22.5", "ml", 90), ("22.50", "ml", 90), ("0.5", "ml", 2), ("2.5", "ml", 10),
      ("0.25", "barspoon", 1), ("1.5", "teaspoon", 6), ("0.75", "tablespoon", 3)
    ]
  )
  func fractions(amount: String, unit: String, quarters: Int) throws {
    let result = try decode(#""amount": \#(amount), "unit": "\#(unit)""#)
    #expect(result.skips.isEmpty)
    #expect(result.recipes.first?.ingredients.first?.amountQuarters == quarters)
  }

  @Test("a unit that needs an amount is a fault without one", arguments: requiringAmount)
  func unitWithNoAmount(unit: LineUnit) throws {
    let result = try decode(#""unit": "\#(unit.rawValue)""#)
    #expect(result.skips.map(\.field) == [["ingredients[0].unit"]])
  }

  @Test(
    "a splash, pinch or top-up loads without an amount and is a fault with one",
    arguments: forbiddingAmount
  )
  func unitWithoutAmount(unit: LineUnit) throws {
    let bare = try decode(#""unit": "\#(unit.rawValue)""#)
    #expect(bare.recipes.first?.ingredients.map(\.unit) == [unit])
    let measured = try decode(#""amount": 1, "unit": "\#(unit.rawValue)""#)
    #expect(measured.skips.map(\.field) == [["ingredients[0].amount"]])
  }

  @Test(
    "a fraction is a fault on a count, dash, drop or shot",
    arguments: [
      #""amount": 1.5"#, #""amount": 1.5, "unit": "dash""#,
      #""amount": 2.5, "unit": "drop""#, #""amount": 1.25, "unit": "shot""#
    ]
  )
  func fractionNotAllowed(keys: String) throws {
    let result = try decode(keys)
    #expect(result.skips.map(\.field) == [["ingredients[0].amount"]])
  }

  @Test(
    "a line with several faults reports each key once",
    arguments: [
      (#""amount": 2.5, "unit": "oz""#, ["unit"]),
      (#""unit": "oz""#, ["unit"]),
      (#""amount": 0.3, "unit": "oz""#, ["amount", "unit"]),
      (#""amount": 2, "unit": 3"#, ["unit"]),
      (#""amount": 0, "unit": "teaspoon""#, ["amount"]),
      (#""amount": 0.3, "unit": "splash""#, ["amount"])
    ]
  )
  func severalFaults(keys: String, faulted: [String]) throws {
    let result = try decode(keys)
    #expect(result.skips.map(\.field) == [faulted.map { "ingredients[0].\($0)" }])
  }

  @Test("line-fields-iba.json: every new shape loads, and the other seven report their faults")
  func lineFieldsIBA() throws {
    let result = try FixtureLoader.client(fixture: "line-fields-iba.json").load()
    #expect(result.ingredientSkips.isEmpty)
    #expect(result.recipes.map(\.name) == ["Every Shape"])
    let lines = result.recipes.flatMap(\.ingredients)
    #expect(lines.map(\.amountQuarters) == [90, 4, 2, 8, 4, 4, nil, nil, nil])
    #expect(
      lines.map(\.unit) == [
        .milliliters, .drop, .barspoon, .teaspoon, .tablespoon, .shot, .splash, .pinch, .top
      ]
    )
    #expect(result.skips.map(\.index) == Array(1...7))
    #expect(
      result.skips.map(\.field) == [
        ["ingredients[0].amount"], ["ingredients[0].amount"], ["ingredients[0].amount"],
        ["ingredients[0].amount"], ["ingredients[0].unit"], ["ingredients[0].unit"],
        ["ingredients[0].amount", "ingredients[0].unit"]
      ]
    )
  }

  @Test("line-choices.json: alternatives, brands and grams load in order (CAT-072, CAT-073)")
  func lineChoices() throws {
    let result = try FixtureLoader.client(fixture: "line-choices.json").load()
    #expect(result.recipes.map(\.name) == ["Every Choice"])
    let lines = result.recipes.flatMap(\.ingredients)
    let ids = try (1...6).map {
      try #require(UUID(uuidString: "a1000000-0000-4000-8000-00000000000\($0)"))
    }
    func choice(_ number: Int, _ brand: String? = nil) -> LineChoice {
      LineChoice(ingredientId: ids[number - 1], brand: brand)
    }
    #expect(
      lines.map(\.choices) == [
        [choice(3, " Example "), choice(2, "Goslings")],
        [choice(1), choice(2), choice(4)],
        [choice(1), choice(4), choice(3)],
        [choice(1)], [choice(1)], [choice(1)], [choice(6)], [choice(5)],
        [choice(1), choice(4), choice(2)]
      ]
    )
    #expect(lines[6...7].map(\.amountQuarters) == [680, 4])
    #expect(lines[6...7].map(\.unit) == [.grams, .grams])
  }

  @Test("line-choices.json: every bad alternative, brand and gram is named (CAT-022)")
  func lineChoiceFaults() throws {
    let result = try FixtureLoader.client(fixture: "line-choices.json").load()
    func alternative(_ line: Int, _ number: Int, _ key: String = "") -> String {
      "ingredients[\(line)].alternatives[\(number)]\(key)"
    }
    #expect(result.skips.map(\.index) == Array(1...7))
    #expect(
      result.skips.map(\.field) == [
        ["ingredients[0].alternatives", "ingredients[1].alternatives"],
        [alternative(0, 0), alternative(0, 1)],
        [0, 1].flatMap { line in [0, 1].map { alternative(line, $0, ".ingredientId") } },
        [alternative(0, 0, ".ingredientId"), alternative(1, 1, ".ingredientId")],
        [
          "ingredients[0].brand", "ingredients[1].brand",
          alternative(2, 0, ".brand"), alternative(2, 1, ".ingredientId")
        ],
        ["ingredients[0].unit", "ingredients[1].amount"],
        [alternative(0, 0, ".ingredientId")]
      ]
    )
  }

  @Test("line-choices.json: each line cut short is reported, and a skipped recipe's none (CAT-075)")
  func droppedAlternatives() throws {
    let result = try FixtureLoader.client(fixture: "line-choices.json").load()
    let id = try #require(result.recipes.first).id
    #expect(
      result.droppedAlternatives == [2, 8].map {
        DroppedAlternatives(index: 0, recipeId: id, field: "ingredients[\($0)].alternatives", count: 3)
      }
    )
  }

  private static let requiringAmount = LineUnit.allCases.filter(\.requiresAmount)
  private static let forbiddingAmount = LineUnit.allCases.filter(\.forbidsAmount)

  @Test("the units split as the contract's table has them")
  func unitTable() {
    #expect(Self.forbiddingAmount == [.splash, .pinch, .top])
    #expect(Self.requiringAmount.count == 8)
    #expect(
      LineUnit.allCases.filter(\.allowsFraction) == [
        .milliliters, .barspoon, .teaspoon, .tablespoon
      ]
    )
    #expect(LineUnit.allCases.filter(\.converts) == [.milliliters])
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

/// CAT-044's `source.url` table (specs/areas/catalog-format.md), row for row.
struct CatalogSourceURLTests {
  /// A one-recipe catalog whose source carries `url`, written as JSON.
  private func decode(url: String) throws -> CatalogLoadResult {
    let json = """
      {"schemaVersion": 10,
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
  /// The four rows of the source line table in specs/areas/recipes.md, Copy (REC-056).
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
