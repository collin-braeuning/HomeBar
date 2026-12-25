import CoreGraphics
import Foundation
import Testing

@testable import HomeBar

/// 014 FR-010 to FR-016: every case of the shared layout fixture
/// (`specs/014-recipe-quantity/contracts/detail-layout.md`), and that every split fills the content.
struct RecipeDetailLayoutTests {
  private struct Fixture: Decodable {
    let breakpoint: CGFloat
    let gap: CGFloat
    let minSide: CGFloat
    let padding: CGFloat
    let cases: [Case]
  }

  private struct Case: Decodable {
    let name: String
    let areaWidth: CGFloat
    let fold: FoldBounds?
    let hasSteps: Bool
    let expected: Expected
  }

  private struct FoldBounds: Decodable {
    let minX: CGFloat
    let maxX: CGFloat
  }

  private struct Expected: Decodable {
    let layout: String
    let leading: CGFloat?
    let gutter: CGFloat?
    let trailing: CGFloat?
    let atHinge: Bool?
  }

  private func fixture() throws -> Fixture {
    let url = FixtureLoader.fixtureURL("detail-layout-cases.json")
    return try JSONDecoder().decode(Fixture.self, from: Data(contentsOf: url))
  }

  @Test("the constants are the fixture's")
  func constants() throws {
    let fixture = try fixture()
    #expect(RecipeDetailLayout.breakpoint == fixture.breakpoint)
    #expect(RecipeDetailLayout.gap == fixture.gap)
    #expect(RecipeDetailLayout.minSide == fixture.minSide)
    #expect(RecipeDetailLayout.padding == fixture.padding)
  }

  @Test("every case of detail-layout-cases.json, and every split fills the content")
  func fixtureCases() throws {
    let fixture = try fixture()
    #expect(!fixture.cases.isEmpty)
    for testCase in fixture.cases {
      // The fixture's folds are in content space; the view reports them in the area's.
      var folds: [(frame: CGRect, isActive: Bool)] = []
      if let fold = testCase.fold {
        let frame = CGRect(
          x: fold.minX + fixture.padding, y: 0, width: fold.maxX - fold.minX, height: 2000
        )
        folds = [(frame, true)]
      }
      let layout = RecipeDetailLayout.make(
        areaWidth: testCase.areaWidth, folds: folds, hasSteps: testCase.hasSteps
      )
      let context: Comment = "\(testCase.name)"
      let expected = testCase.expected
      switch expected.layout {
      case "single":
        #expect(layout == .single, context)
      case "split":
        let leading = try #require(expected.leading, context)
        let gutter = try #require(expected.gutter, context)
        let trailing = try #require(expected.trailing, context)
        let atHinge = try #require(expected.atHinge as Bool?, context)
        let split = RecipeDetailLayout.split(
          leading: leading, gutter: gutter, trailing: trailing, atHinge: atHinge
        )
        #expect(layout == split, context)
      default:
        Issue.record("unknown layout '\(expected.layout)' in \(testCase.name)")
      }
      if case .split(let leading, let gutter, let trailing, _) = layout {
        #expect(leading + gutter + trailing == testCase.areaWidth - 2 * fixture.padding, context)
      }
    }
  }

  @Test("an inactive fold, or one wider than tall, is not split at")
  func ignoredRegions() {
    let crease = CGRect(x: 396, y: 0, width: 20, height: 2000)
    let island = CGRect(x: 396, y: 0, width: 120, height: 30)
    let layout = RecipeDetailLayout.make(
      areaWidth: 800, folds: [(crease, false), (island, true)], hasSteps: true
    )
    #expect(layout == .split(leading: 372, gutter: 24, trailing: 372, atHinge: false))
  }
}
