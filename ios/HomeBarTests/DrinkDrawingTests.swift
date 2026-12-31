import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// Every garnish on every glass (FR-006), on the 120 by 150 grid.
struct DrinkDrawingTests {
  struct Pairing: Sendable, CustomTestStringConvertible {
    let glass: HomeBar.Glass
    let garnish: Garnish
    var testDescription: String { "\(glass.rawValue) with \(garnish.rawValue)" }
  }

  static let pairings = HomeBar.Glass.allCases.flatMap { glass in
    Garnish.allCases.map { Pairing(glass: glass, garnish: $0) }
  }

  @Test("there are 143 pairs")
  func count() {
    #expect(Self.pairings.count == 143)
  }

  @Test("the garnish touches the glass, reaches its rim and stays by the grid", arguments: pairings)
  func pairing(_ pair: Pairing) throws {
    let drawn = try #require(Drawings.shared.glass(pair.glass))
    let placed = drawn.placed(pair.garnish)
    let garnish = placed.behind + placed.front
    #expect(!garnish.isEmpty)
    let glass = drawn.shapes.map(\.area.cgPath)
    #expect(garnish.contains { element in glass.contains { element.area.cgPath.intersects($0) } })
    let bounds = garnish.map(\.area.cgPath.boundingBoxOfPath).reduce(CGRect.null) { $0.union($1) }
    #expect(bounds.minY <= drawn.rim.top)
    // Only the top gives way, by the headroom the drawing keeps for a leaf tip.
    let allowed = CGRect(
      x: 0, y: -DrinkDrawing.headroom,
      width: DrinkDrawing.grid.width, height: DrinkDrawing.grid.height + DrinkDrawing.headroom
    )
    #expect(allowed.contains(bounds), "\(bounds)")
  }

  @Test("a glass alone is its own shape, and a pair adds the garnish to it", arguments: HomeBar.Glass.allCases)
  func composition(glass: HomeBar.Glass) throws {
    #expect(DrinkDrawing.elements(glass: glass, garnish: nil).count == Drawings.shared.shape(of: glass).count)
    let placed = try #require(Drawings.shared.glass(glass)).placed(.cherry)
    #expect(
      DrinkDrawing.elements(glass: glass, garnish: .cherry).count
        == Drawings.shared.shape(of: glass).count + placed.behind.count + placed.front.count
    )
    #expect(CGRect(origin: .zero, size: DrinkDrawing.grid).contains(
      Drawings.shared.shape(of: glass).map(\.area.boundingRect).reduce(CGRect.null) { $0.union($1) }
    ))
  }

  @Test("the glass is opaque: white in light, and in dark white at 46% over the header (021 O27)")
  func glass() {
    #expect(DrawingColors.darkGlass(over: 0x000000) == 0x757575)
    #expect(DrawingColors.darkGlass(over: 0x402010) == 0x98877E)
    #expect(DrawingColors.darkGlass(over: 0xFFFFFF) == 0xFFFFFF)
    let color = UIColor(DrawingColors.glass(darkHeader: 0x402010))
    for (style, expected) in [(UIUserInterfaceStyle.light, 0xFFFFFF), (.dark, 0x98877E)] {
      let resolved = color.resolvedColor(with: UITraitCollection(userInterfaceStyle: style))
      var (red, green, blue, alpha) = (CGFloat(0), CGFloat(0), CGFloat(0), CGFloat(0))
      #expect(resolved.getRed(&red, green: &green, blue: &blue, alpha: &alpha))
      let channels = [red, green, blue].map { Int(($0 * 255).rounded()) }
      #expect(channels == [expected >> 16 & 0xFF, expected >> 8 & 0xFF, expected & 0xFF])
      #expect(alpha == 1)
    }
  }

  @Test("the reader follows the path commands the shapes use")
  func pathReader() {
    // Relative and absolute, implicit repeats and a smooth curve.
    let box = SVGPath.make("M10 20h30v10H20l-10 0z").boundingRect
    #expect(box == CGRect(x: 10, y: 20, width: 30, height: 10))
    // A quarter circle from (20, 0) to (0, 20), turning clockwise about the origin.
    let arc = SVGPath.make("M20 0a20 20 0 0 1-20 20").boundingRect
    #expect(abs(arc.minX) < 0.01 && abs(arc.maxX - 20) < 0.01 && abs(arc.maxY - 20) < 0.01)
    let curve = SVGPath.make("M0 0c0 10 10 10 10 0s10-10 10 0").boundingRect
    #expect(curve.minY < -7 && curve.maxY > 7)
  }
}
