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
    "optional-volume-line-counts-for-base"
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

  @Test("every fixture case is run, at the contract's version 1")
  func everyCaseIsRun() throws {
    let fixture = try Self.fixture()
    #expect(fixture.unitContractVersion == 1)
    #expect(fixture.cases.map(\.id).sorted() == Self.caseIds.sorted())
  }

  // No shipped line or fixture case reaches these two spoken rows of the contract.
  @Test("one milliliter is singular, and a half ounce is spoken in words")
  func singularForms() {
    func spoken(_ amount: Int, _ unit: DisplayUnit) -> String? {
      let line = RecipeIngredientLine(
        ingredientId: UUID(), amount: amount, unit: .milliliters, preparation: nil, optional: false
      )
      return MeasureFormatter.spoken(line: line, unit: unit, base: amount)
    }
    #expect(spoken(1, .milliliters) == "1 milliliter")
    #expect(spoken(15, .ounces) == "half an ounce")
    #expect(spoken(30, .ounces) == "1 ounce")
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
      RecipeIngredientLine(
        ingredientId: ingredient.id, amount: amount, unit: unit, preparation: preparation,
        optional: false
      )
      .displayText(in: all, unit: .milliliters, base: amount)
    }
    #expect(text(bourbon, 60, .milliliters, nil) == "60 ml Bourbon")
    #expect(text(orange, nil, nil, "peel") == "Orange peel")
    #expect(text(sugar, 1, nil, "cube") == "1 Sugar cube")
    #expect(text(mint, 8, nil, "leaves") == "8 Mint leaves")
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
    let amount: Int?
    let unit: String?

    /// Only `amount` and `unit` affect a measure, so the rest of the line is filled in.
    func recipeLine() throws -> RecipeIngredientLine {
      RecipeIngredientLine(
        ingredientId: UUID(), amount: amount,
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
