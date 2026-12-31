import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// `garnish-cases.json`: where each garnish of a list goes (DRW-012).
struct GarnishCase: Decodable, Sendable, CustomTestStringConvertible {
  struct Item: Decodable, Sendable {
    let shape: String
    let fruit: String?

    func value() throws -> Garnish {
      Garnish(
        try #require(GarnishShape(rawValue: shape)),
        try fruit.map { try #require(Fruit(rawValue: $0)) }
      )
    }
  }

  struct Piece: Decodable, Sendable {
    let garnish: Item
    let place: String
    let layer: String
  }

  let glass: String
  let garnish: [Item]
  let pieces: [Piece]

  var testDescription: String {
    let list = garnish.map { [$0.fruit, $0.shape].compactMap(\.self).joined(separator: " ") }
    return "\(glass): " + list.joined(separator: ", ")
  }

  private struct File: Decodable {
    let cases: [GarnishCase]
  }

  static func all() throws -> [GarnishCase] {
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("garnish-cases.json"))
    return try JSONDecoder().decode(File.self, from: data).cases
  }
}

/// Every garnish (FR-007) and every kind of ice (DRW-005) on every glass, on the 120 by 150 grid.
struct DrinkDrawingTests {
  @Test("a glass alone is its own shape, and each garnish adds to it", arguments: HomeBar.Glass.allCases)
  func composition(glass: HomeBar.Glass) {
    func count(_ garnish: [Garnish]) -> Int {
      DrinkDrawing.elements(glass: glass, ice: Ice.none, garnish: garnish).count
    }
    let shape = Drawings.shared.shape(of: glass)
    #expect(count([]) == shape.count)
    let (cherry, orange) = (Garnish(.cherry), Garnish.slice(.orange))
    #expect(count([orange, cherry]) == count([cherry]) + count([orange]) - shape.count)
    #expect(CGRect(origin: .zero, size: DrinkDrawing.grid).contains(
      shape.map(\.area.boundingRect).reduce(CGRect.null) { $0.union($1) }
    ))
  }

  @Test("there are 109 garnish cases")
  func caseCount() throws {
    #expect(try GarnishCase.all().count == 109)
  }

  @Test("each case of garnish-cases has its places and sides, in drawing order", arguments: try GarnishCase.all())
  func garnishCase(_ one: GarnishCase) throws {
    let glass = try #require(HomeBar.Glass.allCases.first { $0.rawValue == one.glass })
    let list = try one.garnish.map { try $0.value() }
    let drawn = try #require(Drawings.shared.glass(glass))
    let pieces = drawn.pieces(list)
    #expect(pieces.map(\.garnish) == (try one.pieces.map { try $0.garnish.value() }))
    #expect(pieces.map(\.place.wire) == one.pieces.map(\.place))
    #expect(pieces.map { $0.behind ? "behind" : "front" } == one.pieces.map(\.layer))
    // Each piece is its shapes moved to the glass's point for its place, on its side.
    var (behind, front) = ([CGPoint](), [CGPoint]())
    for piece in pieces {
      let point = try #require(drawn.point(piece.garnish.shape, piece.place))
      let corners = try #require(drawn.elements[piece.garnish]).map { element in
        let origin = element.path.boundingRect.origin
        return CGPoint(x: origin.x + point.x, y: origin.y + point.y)
      }
      if piece.behind { behind += corners } else { front += corners }
    }
    let elements = drawn.placed(list)
    for (expected, got) in [(behind, elements.behind), (front, elements.front)] {
      try #require(expected.count == got.count)
      for (corner, element) in zip(expected, got) {
        let origin = element.path.boundingRect.origin
        #expect(abs(origin.x - corner.x) < 0.01 && abs(origin.y - corner.y) < 0.01)
      }
    }
  }

  @Test("every fruit of a shape goes where its lemon does, in colors of its own", arguments: HomeBar.Glass.allCases)
  func fruits(glass: HomeBar.Glass) throws {
    let drawn = try #require(Drawings.shared.glass(glass))
    for shape in GarnishShape.allCases where shape.takesFruit {
      let all = Fruit.allCases.map { drawn.placed([Garnish(shape, $0)]) }
      #expect(Set(all.map { [$0.behind.count, $0.front.count] }).count == 1)
      let paints = all.map { placed in
        (placed.behind + placed.front).map { element -> String in
          guard case .fixed(let color) = element.paint else { return "role" }
          return String(describing: color.resolve(in: EnvironmentValues()))
        }
      }
      #expect(Set(paints).count == 4, "\(shape)")
    }
  }

  @Test("a cherry and mint in front of a see-through glass sit in its drink, where shipped drinks put them (DRW-011)")
  func inTheDrink() throws {
    let (cherry, mint) = (Garnish(.cherry), Garnish(.mint))
    let shipped = try ShippedCatalogTests.shipped()
    func used(_ garnish: Garnish) throws -> Set<String> {
      Set(try shipped.recipes.flatMap { recipe in
        try #require(Drawings.shared.glass(recipe.look.glass))
          .pieces(recipe.look.garnish)
          .filter { $0.garnish == garnish && !$0.behind }
          .map(\.place.wire)
      })
    }
    func dry(_ garnish: Garnish) throws -> [String] {
      let places = try used(garnish)
      try #require(places.isSuperset(of: ["right", "left"]), "\(garnish.shape) \(places)")
      return try HomeBar.Glass.allCases.flatMap { glass -> [String] in
        let drawn = try #require(Drawings.shared.glass(glass))
        guard drawn.seeThrough else { return [] }
        let drink = Mask(drawn.shapes.filter { if case .liquid = $0.paint { true } else { false } })
        return try [Spot.right, .left, .middle].filter { places.contains($0.rawValue) }.compactMap { spot in
          let point = try #require(drawn.point(garnish.shape, .spot(spot)))
          // The cherry's fruit without its stem, and all of the mint.
          let body = try #require(drawn.elements[garnish])
            .filter { garnish == mint || $0.strokeWidth == nil }
            .map { element in
              var moved = element
              moved.path = element.path.applying(CGAffineTransform(translationX: point.x, y: point.y))
              return moved
            }
          return Mask(body).touches(drink) ? nil : "\(glass.rawValue) \(spot.rawValue)"
        }
      }
    }
    // The flute is too narrow for its left place to reach the drink. No shipped drink puts a cherry there.
    #expect(try dry(cherry) == ["flute left"])
    #expect(try dry(mint) == [])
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
    DrinkDrawing.elements(glass: glass, ice: ice, garnish: []).filter(isIce)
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
    let drawn = DrinkDrawing.elements(glass: pair.glass, ice: pair.ice, garnish: [])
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
    let julep = DrinkDrawing.elements(glass: .julep, ice: .crushed, garnish: [])
    #expect(Self.isIce(try #require(julep.first)))
    let rocks = DrinkDrawing.elements(glass: .rocks, ice: .cubes, garnish: [])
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
