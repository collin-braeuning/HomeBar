import CoreGraphics
import Foundation
import Testing

@testable import HomeBar

/// `filter-sheet-cases.json`: the sheet's sides and columns (why: 015 research R6 and R7).
struct FilterSheetLayoutTests {
  struct Side: Decodable {
    // swiftlint:disable:next identifier_name
    var x: Double
    var width: Double
  }
  struct Case: Decodable, CustomTestStringConvertible {
    // swiftlint:disable:next nesting
    struct Expected: Decodable {
      var leading: Side
      var trailing: Side?
      var liquorColumns: Int
      var ingredientColumns: Int
    }
    var name: String
    var width: Double
    var hinge: Side?
    var accessibility: Bool
    var expected: Expected
    var testDescription: String { name }
  }
  struct File: Decodable {
    var cases: [Case]
  }

  static let cases: [Case] = {
    let url = FixtureLoader.fixturesDirectory.appendingPathComponent("filter-sheet-cases.json")
    return (try? JSONDecoder().decode(File.self, from: Data(contentsOf: url)).cases) ?? []
  }()

  @Test("the fixture holds cases")
  func holdsCases() {
    #expect(!Self.cases.isEmpty)
  }

  @Test("each case", arguments: cases)
  func layout(item: Case) {
    let layout = FilterSheetLayout.make(
      width: item.width,
      hinge: item.hinge.map { CGRect(x: $0.x, y: 0, width: $0.width, height: 900) },
      accessibilitySize: item.accessibility
    )
    func side(_ side: Side) -> FilterSheetLayout.Side { .init(x: side.x, width: side.width) }
    #expect(layout.leading == side(item.expected.leading))
    #expect(layout.trailing == item.expected.trailing.map(side))
    #expect(layout.liquorColumns == item.expected.liquorColumns)
    #expect(layout.ingredientColumns == item.expected.ingredientColumns)
  }
}
