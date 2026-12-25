import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// Runs every case of the shared unit fixture (`specs/008-recipe-options/contracts/units.md`),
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
    "iba-non-volume-unchanged-parts"
  ]

  @Test("fixture case", arguments: caseIds)
  func fixtureCase(id: String) throws {
    let testCase = try #require(try Self.fixture().cases.first { $0.id == id })
    let unit = try #require(DisplayUnit(rawValue: testCase.unit))
    let lines = try testCase.lines.map { try $0.recipeLine() }
    let base = MeasureFormatter.base(lines: lines)

    #expect(MeasureFormatter.hasVolume(lines: lines) == testCase.expected.hasVolume)
    #expect(
      lines.map { MeasureFormatter.text(line: $0, unit: unit, base: base) }
        == testCase.expected.lines.map(\.text)
    )
    #expect(
      lines.map { MeasureFormatter.spoken(line: $0, unit: unit, base: base) }
        == testCase.expected.lines.map(\.spoken)
    )
  }

  @Test("every fixture case is run, at the contract's version 2")
  func everyCaseIsRun() throws {
    let fixture = try Self.fixture()
    #expect(fixture.unitContractVersion == 2)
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

  // MARK: - Harness

  private struct Fixture: Decodable {
    let unitContractVersion: Int
    let cases: [Case]
  }

  private struct Case: Decodable {
    let id: String
    let lines: [Line]
    let unit: String
    let expected: Expected
  }

  private struct Line: Decodable {
    let amount: Double?
    let unit: String?

    /// Only `amount` and `unit` affect a measure, so the rest of the line is filled in.
    func recipeLine() throws -> RecipeIngredientLine {
      RecipeIngredientLine(
        ingredientId: UUID(), amountQuarters: try amount.map { try #require(Int(exactly: $0 * 4)) },
        unit: try unit.map { try #require(LineUnit(rawValue: $0)) },
        preparation: nil, optional: false
      )
    }
  }

  private struct Expected: Decodable {
    let hasVolume: Bool
    let lines: [Rendered]
  }

  private struct Rendered: Decodable {
    let text: String?
    let spoken: String?
  }

  private static func fixture() throws -> Fixture {
    let url = FixtureLoader.fixturesDirectory.appendingPathComponent("units/unit-cases.json")
    return try JSONDecoder().decode(Fixture.self, from: Data(contentsOf: url))
  }
}
