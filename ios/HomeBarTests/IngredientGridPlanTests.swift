import Foundation
import Testing

@testable import HomeBar

/// The layout decision follows the reported fold (contracts/layout.md). Pixels are not
/// asserted here; merge gate 6 screenshots cover them.
struct IngredientGridPlanTests {
  @Test("an asymmetric fold splits where it is reported, not at the centre")
  func asymmetricFold() throws {
    let fold = CGRect(x: 500, y: 0, width: 40, height: 800)
    let plan = try #require(IngredientGridPlan.make(width: 1000, folds: [(fold, true)]))
    #expect(plan.leftWidth == 500)
    #expect(plan.rightWidth == 460)
    #expect(plan.gutter == 40)
    let off = CGRect(x: 300, y: 0, width: 24, height: 800)
    let other = try #require(IngredientGridPlan.make(width: 1000, folds: [(off, true)]))
    #expect(other.leftWidth == 300)
    #expect(other.rightWidth == 676)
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

  @Test("the adaptive grid's column count matches the contract's table",
        arguments: [(400, 1), (600, 2), (900, 3), (1200, 4), (1333, 4)])
  func adaptiveColumnTable(width: Int, columns: Int) {
    #expect(IngredientGridPlan.adaptiveColumns(in: CGFloat(width)) == columns)
  }

  @Test("a window narrower than one cell still gets one column; a fold side gets none")
  func floorOfOneOnlyForTheAdaptiveGrid() {
    #expect(IngredientGridPlan.adaptiveColumns(in: 200) == 1)
    #expect(IngredientGridPlan.foldSideColumns(in: 200) == 0)
    #expect(IngredientGridPlan.minimumColumnWidth == 280)
    #expect(IngredientGridPlan.spacing == 12)
  }
}

/// The shared fold fixture (contracts/layout.md, "The fold decision"). Android asserts the same
/// file, so a change to either platform's column rule fails on both sides.
struct FoldFixtureTests {
  private static func cases() throws -> [FoldCase] {
    struct File: Decodable { var cases: [FoldCase] }
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("fold-cases.json"))
    return try JSONDecoder().decode(File.self, from: data).cases
  }

  @Test("every fold case yields the shared column counts and widths, and the widths sum to the content")
  func foldCases() throws {
    let all = try Self.cases()
    #expect(!all.isEmpty)
    for foldCase in all {
      let frame = CGRect(x: foldCase.fold.minX, y: 0, width: foldCase.fold.maxX - foldCase.fold.minX, height: 800)
      let plan = IngredientGridPlan.make(width: foldCase.contentWidth, folds: [(frame, true)])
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

private struct FoldCase: Decodable {
  var name: String
  var contentWidth: CGFloat
  var fold: FoldSpan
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
