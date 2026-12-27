import CoreGraphics
import Foundation
import Testing

@testable import HomeBar

/// REC-067 (specs/areas/recipes.md): a full-screen recipe message stays on one side of a hinge.
struct MessagePlacementTests {
  private struct Fixture: Decodable {
    let cases: [Case]
  }

  private struct Case: Decodable {
    let name: String
    let contentWidth: CGFloat
    let fold: FoldBounds
    let expected: Sides?
  }

  private struct FoldBounds: Decodable {
    let minX: CGFloat
    let maxX: CGFloat
  }

  private struct Sides: Decodable {
    let leftWidth: CGFloat
    let rightWidth: CGFloat
    let gutter: CGFloat
  }

  private func fold(
    _ minX: CGFloat, _ maxX: CGFloat, height: CGFloat = 2000, isActive: Bool = true
  ) -> (frame: CGRect, isActive: Bool) {
    (CGRect(x: minX, y: 0, width: maxX - minX, height: height), isActive)
  }

  @Test("every case of fold-cases.json: the wider side, leading when equal, else the full width")
  func fixtureCases() throws {
    let url = FixtureLoader.fixtureURL("fold-cases.json")
    let fixture = try JSONDecoder().decode(Fixture.self, from: Data(contentsOf: url))
    #expect(!fixture.cases.isEmpty)
    for testCase in fixture.cases {
      let placement = MessagePlacement.make(
        contentWidth: testCase.contentWidth,
        folds: [fold(testCase.fold.minX, testCase.fold.maxX)]
      )
      var expected = MessagePlacement(offset: 0, width: testCase.contentWidth)
      if let sides = testCase.expected {
        expected =
          sides.leftWidth >= sides.rightWidth
          ? MessagePlacement(offset: 0, width: sides.leftWidth)
          : MessagePlacement(offset: sides.leftWidth + sides.gutter, width: sides.rightWidth)
      }
      #expect(placement == expected, "\(testCase.name)")
    }
  }

  @Test("with no fold the message has the full width")
  func noFold() {
    #expect(
      MessagePlacement.make(contentWidth: 800, folds: [])
        == MessagePlacement(offset: 0, width: 800)
    )
  }

  @Test("a fold over the whole content leaves no width, never a negative one")
  func foldCoversContent() {
    let none = MessagePlacement(offset: 0, width: 0)
    #expect(MessagePlacement.make(contentWidth: 800, folds: [fold(-10, 850)]) == none)
    #expect(MessagePlacement.make(contentWidth: 800, folds: [fold(-50, 810)]) == none)
    #expect(MessagePlacement.make(contentWidth: 800, folds: [fold(0, 800)]) == none)
  }

  /// SHL-023: an inactive fold, and one wider than it is tall, split nothing.
  @Test("a fold that is not a boundary is ignored")
  func notABoundary() {
    let full = MessagePlacement(offset: 0, width: 800)
    #expect(MessagePlacement.make(contentWidth: 800, folds: [fold(200, 220, isActive: false)]) == full)
    #expect(MessagePlacement.make(contentWidth: 800, folds: [fold(200, 600, height: 20)]) == full)
    #expect(MessagePlacement.make(contentWidth: 800, folds: [fold(-20, 0)]) == full)
  }

  @Test("an ignored region does not hide a hinge reported after it")
  func secondRegion() {
    #expect(
      MessagePlacement.make(
        contentWidth: 800, folds: [fold(390, 410, isActive: false), fold(200, 220)]
      ) == MessagePlacement(offset: 220, width: 580)
    )
  }
}
