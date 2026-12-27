import CoreGraphics
import Testing

@testable import HomeBar

/// SHL-023 (specs/areas/app-shell.md): which reported region is a boundary.
struct HingeBoundaryTests {
  private func region(
    minX: CGFloat, width: CGFloat = 20, height: CGFloat = 800, isActive: Bool = true
  ) -> (frame: CGRect, isActive: Bool) {
    (CGRect(x: minX, y: 0, width: width, height: height), isActive)
  }

  @Test func anInactiveOrWideRegionIsNotABoundary() {
    let folds = [region(minX: 300, isActive: false), region(minX: 300, width: 40, height: 39)]
    #expect(HingeBoundary.first(in: folds, contentWidth: 600) == nil)
  }

  @Test func aSquareRegionIsABoundary() {
    let fold = region(minX: 300, width: 40, height: 40)
    #expect(HingeBoundary.first(in: [fold], contentWidth: 600) == fold.frame)
  }

  @Test(arguments: [-30, -20, 600, 610] as [CGFloat])
  func aRegionOutsideOrTouchingAnEdgeIsNotABoundary(minX: CGFloat) {
    #expect(HingeBoundary.first(in: [region(minX: minX)], contentWidth: 600) == nil)
  }

  @Test func theFirstBoundaryWins() {
    let folds = [region(minX: 700), region(minX: 200), region(minX: 400)]
    #expect(HingeBoundary.first(in: folds, contentWidth: 600) == folds[1].frame)
  }

  @Test func noRegionsMeanNoBoundary() {
    #expect(HingeBoundary.first(in: [], contentWidth: 600) == nil)
  }

  @Test func theInsetShiftsTheFrameBeforeTheCrossingCheck() {
    // Crosses 0..<600 as reported, but ends at the content's leading edge once shifted.
    let folds = [region(minX: -4), region(minX: 300)]
    #expect(
      HingeBoundary.first(in: folds, contentWidth: 600, inset: 16)
        == CGRect(x: 284, y: 0, width: 20, height: 800))
  }
}
