import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// Runs every case of the shared unit fixture (UNT-027 in specs/areas/units.md),
/// one test per case id, so `scripts/verify-unit-coverage.py` and the test report both show it.
/// The fixture is read from `specs/` directly; there is no copy to drift.
struct MeasureFormatterTests {
  /// Add a case's id here when the fixture gains one; `everyCaseIsRun` fails until then.
  private static let caseIds = [
    "ml-matches-v2-strings",
    "daiquiri-oz",
    "daiquiri-parts",
    "oz-minimum-quarter",
    "oz-whole-and-fraction",
    "single-volume-line",
    "no-volume-lines",
    "optional-volume-line-counts-for-base",
    "equal-parts-oz",
    "equal-parts-parts",
    "parts-large-top-up-whole",
    "parts-large-top-up-half",
    "non-volume-lines-unchanged-ml",
    "non-volume-lines-unchanged-oz",
    "non-volume-lines-unchanged-parts",
    "oz-half-and-whole",
    "ml-half-22-5-ml",
    "ml-half-22-5-oz",
    "ml-half-22-5-parts",
    "ml-half-7-5-ml",
    "ml-half-7-5-oz",
    "ml-half-7-5-parts",
    "ml-half-52-5-base-22-5-ml",
    "ml-half-52-5-base-22-5-oz",
    "ml-half-52-5-base-22-5-parts",
    "ml-half-12-5-ml",
    "ml-half-12-5-oz",
    "ml-half-12-5-parts",
    "ml-half-only",
    "drop-one",
    "drop-six",
    "barspoon-half",
    "barspoon-quarter",
    "barspoon-three-quarters",
    "barspoon-one-and-a-half",
    "teaspoon-two",
    "tablespoon-one",
    "shot-one",
    "splash",
    "pinch",
    "top",
    "iba-non-volume-unchanged-oz",
    "iba-non-volume-unchanged-parts",
    "quantity-volumes-oz-2",
    "quantity-shown-quarter-times-4",
    "quantity-oz-minimum-times-4",
    "quantity-volumes-parts-2",
    "quantity-half-part-times-3",
    "quantity-single-line-parts-2",
    "quantity-ml-times-3",
    "quantity-dash-and-count-2",
    "quantity-no-amounts",
    "quantity-plural-preparation",
    "quantity-plural-name",
    "quantity-plural-y-and-es",
    "quantity-no-plural-at-1",
    "quantity-no-plural-when-written-plural",
    "quantity-half-ml-times-2",
    "quantity-half-ml-times-3",
    "quantity-spoon-half-times-3",
    "quantity-spoon-quarters-times-4",
    "quantity-drop-and-shot-2",
    "quantity-words-unchanged",
    "count-above-1-plural-name",
    "count-above-1-plural-name-times-2",
    "count-above-1-plural-preparation",
    "count-above-1-plural-preparation-times-2",
    "count-above-1-ends-in-s",
    "count-of-1-ends-in-s",
    "grams-170",
    "grams-170-times-3",
    "gram-one",
    "gram-one-times-3",
    "grams-outside-base"
  ]

  @Test("fixture case", arguments: caseIds)
  func fixtureCase(id: String) throws {
    let testCase = try #require(try Self.fixture().cases.first { $0.id == id })
    let unit = try #require(DisplayUnit(rawValue: testCase.unit))
    let lines = try testCase.lines.map { try $0.recipeLine() }
    let base = MeasureFormatter.base(lines: lines)
    let quantity = testCase.quantity ?? 1

    #expect(MeasureFormatter.hasVolume(lines: lines) == testCase.expected.hasVolume)
    #expect(MeasureFormatter.hasAmount(lines: lines) == testCase.expected.hasAmount)
    #expect(
      lines.map { MeasureFormatter.text(line: $0, unit: unit, base: base, quantity: quantity) }
        == testCase.expected.lines.map(\.text)
    )
    #expect(
      lines.map { MeasureFormatter.spoken(line: $0, unit: unit, base: base, quantity: quantity) }
        == testCase.expected.lines.map(\.spoken)
    )

    // Whole-line text, for the cases that name their ingredients.
    for (index, expected) in testCase.expected.lines.enumerated() {
      guard expected.line != nil || expected.lineSpoken != nil else { continue }
      let line = lines[index]
      let name = try #require(testCase.lines[index].name)
      let ingredients: IdentifiedArrayOf<Ingredient> = [
        Ingredient(id: line.ingredientId, name: name, category: .garnish)
      ]
      #expect(
        line.displayText(in: ingredients, unit: unit, base: base, quantity: quantity)
          == expected.line
      )
      #expect(
        line.spokenText(in: ingredients, unit: unit, base: base, quantity: quantity)
          == expected.lineSpoken
      )
    }
  }

  @Test("every fixture case is run, at the contract's version 5")
  func everyCaseIsRun() throws {
    let fixture = try Self.fixture()
    #expect(fixture.unitContractVersion == 5)
    #expect(fixture.cases.map(\.id).sorted() == Self.caseIds.sorted())
  }

  @Test("lines render [measure] [name] [preparation], each omitted when absent")
  func lineDisplay() {
    let bourbon = Ingredient(id: UUID(), name: "Bourbon", category: .spirit)
    let orange = Ingredient(id: UUID(), name: "Orange", category: .garnish)
    let sugar = Ingredient(id: UUID(), name: "Sugar", category: .syrup)
    let mint = Ingredient(id: UUID(), name: "Mint", category: .garnish)
    let all: IdentifiedArrayOf<Ingredient> = [bourbon, orange, sugar, mint]
    func text(
      _ ingredient: Ingredient, _ amount: Int?, _ unit: LineUnit?, _ preparation: String?
    ) -> String {
      let line = RecipeIngredientLine(
        ingredientId: ingredient.id, amountQuarters: amount.map { $0 * 4 }, unit: unit,
        preparation: preparation, optional: false
      )
      let base = MeasureFormatter.base(lines: [line])
      return line.displayText(in: all, unit: .milliliters, base: base)
    }
    #expect(text(bourbon, 60, .milliliters, nil) == "60 ml Bourbon")
    #expect(text(orange, nil, nil, "peel") == "Orange peel")
    #expect(text(sugar, 1, nil, "cube") == "1 Sugar cube")
    #expect(text(mint, 8, nil, "leaves") == "8 Mint leaves")
    #expect(text(bourbon, 2, .dash, nil) == "2 dashes Bourbon")
    #expect(text(sugar, nil, .pinch, nil) == "A pinch of Sugar")
    #expect(text(bourbon, nil, .top, nil) == "Top with Bourbon")
  }

  @Test("every shipped line's number at 4 drinks is four times its number at 1")
  func shippedCatalogScales() throws {
    let catalog = try CatalogClient.decoding(loadCatalogData: {
      try Data(contentsOf: FixtureLoader.shippedCatalog)
    }).load()
    let ingredients = IdentifiedArray(uniqueElements: catalog.ingredients)
    var scaled = 0
    var unscaled = 0

    for recipe in catalog.recipes {
      let base = MeasureFormatter.base(lines: recipe.ingredients)
      for line in recipe.ingredients {
        for unit in DisplayUnit.allCases {
          let context: Comment = "\(recipe.name), \(unit.rawValue)"
          if line.amountQuarters == nil {
            let one = line.displayText(in: ingredients, unit: unit, base: base)
            let oneSpoken = line.spokenText(in: ingredients, unit: unit, base: base)
            let four = line.displayText(in: ingredients, unit: unit, base: base, quantity: 4)
            let fourSpoken = line.spokenText(in: ingredients, unit: unit, base: base, quantity: 4)
            #expect(four == one, context)
            #expect(fourSpoken == oneSpoken, context)
            unscaled += 1
          } else {
            let one = MeasureFormatter.text(line: line, unit: unit, base: base)
            let four = MeasureFormatter.text(line: line, unit: unit, base: base, quantity: 4)
            let single = try #require(one.flatMap(Self.quarters(in:)), context)
            let quadruple = try #require(four.flatMap(Self.quarters(in:)), context)
            #expect(quadruple == 4 * single, context)
            scaled += 1
          }
        }
      }
    }

    // Neither half of the check may pass by finding nothing to look at.
    #expect(scaled > 0)
    #expect(unscaled > 0)
  }

  // MARK: - Harness

  /// The number a measure starts with, in quarters: `2 dashes` is 8, `22.5 ml` 90, `¾ oz` 3.
  private static func quarters(in measure: String) -> Int? {
    let digits = measure.prefix { $0.isASCII && $0.isNumber }
    let rest = measure.dropFirst(digits.count)
    let glyphs: [Character: Int] = ["¼": 1, "½": 2, "¾": 3]
    let fraction = rest.hasPrefix(".5") ? 2 : rest.first.flatMap { glyphs[$0] }
    if digits.isEmpty { return fraction }
    return Int(digits).map { $0 * 4 + (fraction ?? 0) }
  }

  private struct Fixture: Decodable {
    let unitContractVersion: Int
    let cases: [Case]
  }

  private struct Case: Decodable {
    let id: String
    let lines: [Line]
    let unit: String
    let quantity: Int?
    let expected: Expected
  }

  private struct Line: Decodable {
    let amount: Double?
    let unit: String?
    let name: String?
    let preparation: String?

    /// Only `amount` and `unit` affect a measure; `name` and `preparation` are for line text.
    func recipeLine() throws -> RecipeIngredientLine {
      RecipeIngredientLine(
        ingredientId: UUID(), amountQuarters: try amount.map { try #require(Int(exactly: $0 * 4)) },
        unit: try unit.map { try #require(LineUnit(rawValue: $0)) },
        preparation: preparation, optional: false
      )
    }
  }

  private struct Expected: Decodable {
    let hasVolume: Bool
    let hasAmount: Bool
    let lines: [Rendered]
  }

  private struct Rendered: Decodable {
    let text: String?
    let spoken: String?
    let line: String?
    let lineSpoken: String?
  }

  private static func fixture() throws -> Fixture {
    let url = FixtureLoader.fixturesDirectory.appendingPathComponent("units/unit-cases.json")
    return try JSONDecoder().decode(Fixture.self, from: Data(contentsOf: url))
  }
}

/// Text for a line with choices and for a near miss, from the shared `units/choice-names.json`.
struct ChoiceTextTests {
  @Test("a line's choices are joined as the shared cases say (UNT-022)")
  func choiceJoins() throws {
    let cases = try Self.choiceNames().joins
    #expect(!cases.isEmpty)
    for testCase in cases {
      #expect(MeasureFormatter.choiceText(testCase.names) == testCase.text, "\(testCase.id)")
    }
  }

  @Test("a line with choices reads as the shared cases say (UNT-023)")
  func choiceLines() throws {
    let cases = try Self.choiceNames().lines
    #expect(!cases.isEmpty)
    for testCase in cases {
      let ingredients = testCase.names.map { Ingredient(id: UUID(), name: $0, category: .spirit) }
      let line = RecipeIngredientLine(
        ingredientId: ingredients[0].id, amountQuarters: testCase.amount.map { $0 * 4 },
        unit: try testCase.unit.map { try #require(LineUnit(rawValue: $0)) },
        preparation: testCase.preparation, optional: false,
        alternatives: ingredients.dropFirst().map { LineChoice(ingredientId: $0.id) }
      )
      let all = IdentifiedArray(uniqueElements: ingredients)
      let context: Comment = "\(testCase.id)"
      #expect(
        line.displayText(in: all, unit: .ounces, base: nil, quantity: testCase.quantity) == testCase.text,
        context
      )
      #expect(
        line.spokenText(in: all, unit: .ounces, base: nil, quantity: testCase.quantity) == testCase.spoken,
        context
      )
      // A card names the first choice alone (REC-018).
      let card = line.asOnCard
      #expect(
        card.displayText(in: all, unit: .ounces, base: nil, quantity: testCase.quantity) == testCase.card,
        context
      )
      #expect(
        card.spokenText(in: all, unit: .ounces, base: nil, quantity: testCase.quantity) == testCase.cardSpoken,
        context
      )
    }
  }

  @Test("the near-miss text matches the shared cases (REC-019)")
  func nearMisses() throws {
    let cases = try Self.choiceNames().nearMisses
    #expect(!cases.isEmpty)
    for testCase in cases {
      let names = testCase.missing.map { $0[0] }
      let nearMiss: NearMiss = names.count == 1 ? .one(names[0]) : .two(names[0], names[1])
      #expect(Copy.Match.needs(nearMiss) == testCase.text, "\(testCase.id)")
    }
  }

  private static func choiceNames() throws -> ChoiceNames {
    let url = FixtureLoader.fixturesDirectory.appendingPathComponent("units/choice-names.json")
    return try JSONDecoder().decode(ChoiceNames.self, from: Data(contentsOf: url))
  }
}

private struct ChoiceNames: Decodable {
  let joins: [ChoiceJoin]
  let lines: [ChoiceLine]
  let nearMisses: [ChoiceNearMiss]
}

private struct ChoiceJoin: Decodable {
  let id: String
  let names: [String]
  let text: String
}

private struct ChoiceLine: Decodable {
  let id: String
  let amount: Int?
  let unit: String?
  let names: [String]
  let preparation: String?
  let quantity: Int
  let text: String
  let spoken: String
  let card: String
  let cardSpoken: String
}

private struct ChoiceNearMiss: Decodable {
  let id: String
  let missing: [[String]]
  let text: String
}
