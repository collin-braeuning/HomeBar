import Foundation
import Testing

@testable import HomeBar

/// The layout decision follows the reported fold (PAN-038 to PAN-043). Pixels are not
/// asserted here; merge gate 6 screenshots cover them.
struct IngredientGridPlanTests {
  @Test("an asymmetric fold splits where it is reported, not at the centre")
  func asymmetricFold() throws {
    let fold = CGRect(x: 500, y: 0, width: 40, height: 800)
    let plan = try #require(IngredientGridPlan.make(width: 1000, folds: [(fold, true)]))
    #expect(plan.leftWidth == 500)
    #expect(plan.rightWidth == 460)
    #expect(plan.gutter == 40)
    let off = CGRect(x: 280, y: 0, width: 24, height: 800)
    let other = try #require(IngredientGridPlan.make(width: 1000, folds: [(off, true)]))
    #expect(other.leftWidth == 280)
    #expect(other.rightWidth == 696)
    #expect(other.leftColumns == 1)
    #expect(other.rightColumns == 2)
  }

  @Test("an inactive, off-content or horizontal fold is ignored")
  func ignoredFolds() {
    let vertical = CGRect(x: 500, y: 0, width: 40, height: 800)
    #expect(IngredientGridPlan.make(width: 1000, folds: [(vertical, false)]) == nil)
    #expect(IngredientGridPlan.make(width: 400, folds: [(vertical, true)]) == nil)
    let horizontal = CGRect(x: 0, y: 400, width: 800, height: 40)
    #expect(IngredientGridPlan.make(width: 800, folds: [(horizontal, true)]) == nil)
    #expect(IngredientGridPlan.make(width: 800, folds: []) == nil)
  }

}

/// The shared fold fixture (PAN-043 in specs/areas/pantry.md). Android asserts the same
/// file, so a change to either platform's column rule fails on both sides.
struct FoldFixtureTests {
  private static func cases() throws -> [FoldCase] {
    try fixture().cases
  }

  private static func fixture() throws -> FoldFile {
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("fold-cases.json"))
    return try JSONDecoder().decode(FoldFile.self, from: data)
  }

  @Test("the widths and the spacing are the fixture's")
  func constants() throws {
    let file = try Self.fixture()
    #expect(IngredientGridPlan.minimumFoldSideWidth == file.minimumFoldSideWidth)
    #expect(IngredientGridPlan.minimumWidthForTwoColumns == file.minimumWidthForTwoColumns)
    #expect(IngredientGridPlan.minimumColumnWidthForThreeOrMore == file.minimumColumnWidthForThreeOrMore)
    #expect(IngredientGridPlan.columnSpacing == file.columnSpacing)
  }

  @Test("every case with no fold yields the shared column count")
  func noFoldCases() throws {
    let all = try Self.fixture().noFoldCases
    #expect(!all.isEmpty)
    for testCase in all {
      let made = IngredientGridPlan.columnCount(
        in: testCase.contentWidth, accessibilitySize: testCase.accessibilitySize
      )
      #expect(made == testCase.columns, "\(testCase.name)")
    }
  }

  @Test("every fold case yields the shared column counts and widths, and the widths sum to the content")
  func foldCases() throws {
    let all = try Self.cases()
    #expect(!all.isEmpty)
    for foldCase in all {
      let frame = CGRect(x: foldCase.fold.minX, y: 0, width: foldCase.fold.maxX - foldCase.fold.minX, height: 800)
      let plan = IngredientGridPlan.make(
        width: foldCase.contentWidth, folds: [(frame, true)],
        accessibilitySize: foldCase.accessibilitySize ?? false
      )
      guard let expected = foldCase.expected else {
        #expect(plan == nil, "\(foldCase.name)")
        continue
      }
      let made = try #require(plan, "\(foldCase.name)")
      #expect(made.leftColumns == expected.leftColumns, "\(foldCase.name)")
      #expect(made.rightColumns == expected.rightColumns, "\(foldCase.name)")
      #expect(made.leftWidth == expected.leftWidth, "\(foldCase.name)")
      #expect(made.rightWidth == expected.rightWidth, "\(foldCase.name)")
      #expect(made.gutter == expected.gutter, "\(foldCase.name)")
      // The review's overflow: columns plus the spacing between them must equal the content.
      let columns = made.columns
      let total = columns.map(\.width).reduce(0, +) + columns.dropLast().map(\.spacingAfter).reduce(0, +)
      #expect(
        abs(total - foldCase.contentWidth) < 0.001, "\(foldCase.name): \(total) != \(foldCase.contentWidth)"
      )
    }
  }

  @Test("an occlusion that is a horizontal island does not split columns")
  func horizontalOcclusionIgnored() {
    let island = CGRect(x: 400, y: 0, width: 120, height: 36)
    #expect(IngredientGridPlan.make(width: 1000, folds: [(island, true)]) == nil)
  }
}

private struct FoldFile: Decodable {
  var minimumFoldSideWidth: CGFloat
  var minimumWidthForTwoColumns: CGFloat
  var minimumColumnWidthForThreeOrMore: CGFloat
  var columnSpacing: CGFloat
  var cases: [FoldCase]
  var noFoldCases: [NoFoldCase]
}

private struct NoFoldCase: Decodable {
  var name: String
  var contentWidth: CGFloat
  var accessibilitySize: Bool
  var columns: Int
}

private struct FoldCase: Decodable {
  var name: String
  var contentWidth: CGFloat
  var fold: FoldSpan
  var accessibilitySize: Bool?
  var expected: FoldColumns?
}

private struct FoldSpan: Decodable {
  var minX: CGFloat
  var maxX: CGFloat
}

private struct FoldColumns: Decodable {
  var leftColumns: Int
  var rightColumns: Int
  var leftWidth: CGFloat
  var rightWidth: CGFloat
  var gutter: CGFloat
}
