import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// Every garnish (FR-006) and every kind of ice (DRW-005) on every glass, on the 120 by 150 grid.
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
    // With the glass's own ice: the julep cup's cherry and mint sit on its mound.
    let glass = DrinkDrawing.elements(glass: pair.glass, ice: pair.glass.ownIce, garnish: nil).map(\.area.cgPath)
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
    #expect(
      DrinkDrawing.elements(glass: glass, ice: Ice.none, garnish: nil).count == Drawings.shared.shape(of: glass).count
    )
    let placed = try #require(Drawings.shared.glass(glass)).placed(.cherry)
    #expect(
      DrinkDrawing.elements(glass: glass, ice: Ice.none, garnish: .cherry).count
        == Drawings.shared.shape(of: glass).count + placed.behind.count + placed.front.count
    )
    #expect(CGRect(origin: .zero, size: DrinkDrawing.grid).contains(
      Drawings.shared.shape(of: glass).map(\.area.boundingRect).reduce(CGRect.null) { $0.union($1) }
    ))
  }

  struct IcePairing: Sendable, CustomTestStringConvertible {
    let glass: HomeBar.Glass
    let ice: Ice
    var testDescription: String { "\(glass.rawValue) with \(ice.rawValue) ice" }
  }

  static let icePairings = HomeBar.Glass.allCases.flatMap { glass in
    Ice.allCases.map { IcePairing(glass: glass, ice: $0) }
  }

  private static func ice(_ glass: HomeBar.Glass, _ ice: Ice) -> [DrawingElement] {
    DrinkDrawing.elements(glass: glass, ice: ice, garnish: nil).filter(isIce)
  }

  private static func isIce(_ element: DrawingElement) -> Bool {
    if case .ice = element.paint { true } else { false }
  }

  private static func bounds(_ elements: [DrawingElement]) -> CGRect {
    elements.map(\.area.cgPath.boundingBoxOfPath).reduce(CGRect.null) { $0.union($1) }
  }

  @Test("there are 44 pairs of glass and ice")
  func iceCount() {
    #expect(Self.icePairings.count == 44)
  }

  @Test("every glass draws every kind of ice inside the grid, and none draws none", arguments: icePairings)
  func icePairing(_ pair: IcePairing) {
    let drawn = DrinkDrawing.elements(glass: pair.glass, ice: pair.ice, garnish: nil)
    let added = drawn.count - Drawings.shared.shape(of: pair.glass).count
    #expect(pair.ice == Ice.none ? added == 0 : added > 0)
    let bounds = Self.bounds(drawn)
    #expect(CGRect(origin: .zero, size: DrinkDrawing.grid).contains(bounds), "\(bounds)")
  }

  @Test("the flute has its three bubbles whatever the ice", arguments: Ice.allCases)
  func bubbles(ice: Ice) {
    let bubbles = Self.ice(.flute, Ice.none)
    #expect(bubbles.count == 3)
    let drawn = Self.ice(.flute, ice).map(\.area.boundingRect)
    for bubble in bubbles {
      #expect(drawn.contains(bubble.area.boundingRect))
    }
  }

  @Test("a glass's own ice is what it drew before ice was a choice", arguments: HomeBar.Glass.allCases)
  func ownIce(glass: HomeBar.Glass) {
    let counts: [HomeBar.Glass: Int] = [.rocks: 2, .highball: 3, .mug: 2, .julep: 1, .flute: 3]
    #expect(Self.ice(glass, glass.ownIce).count == counts[glass] ?? 0)
  }

  @Test("the julep cup's mound is behind the cup, and cubes are on top of a drink")
  func iceOrder() throws {
    let julep = DrinkDrawing.elements(glass: .julep, ice: .crushed, garnish: nil)
    #expect(Self.isIce(try #require(julep.first)))
    let rocks = DrinkDrawing.elements(glass: .rocks, ice: .cubes, garnish: nil)
    #expect(Self.isIce(try #require(rocks.last)))
    let mound = Self.bounds(Self.ice(.julep, .crushed))
    let expected = CGRect(x: 22, y: 26, width: 76, height: 18)
    #expect(abs(mound.minX - expected.minX) < 0.5 && abs(mound.maxX - expected.maxX) < 0.5, "\(mound)")
    #expect(abs(mound.minY - expected.minY) < 0.5 && abs(mound.maxY - expected.maxY) < 0.5, "\(mound)")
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
