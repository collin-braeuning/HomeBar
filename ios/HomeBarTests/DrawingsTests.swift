import Foundation
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// Reading `drawings.json` (DRW-002 to DRW-009).
struct DrawingsTests {
  private static let circle = #"{"circle": [60, 75, 20], "paint": "glass"}"#
  private static let dot = #"{"shape": "dot", "at": "side"}"#
  private static let band = #"{"shape": "band", "at": "side", "colors": {"fill": "sky"}}"#
  private static let cube = #"{"rect": [30, 50, 20, 20], "paint": "ice"}"#
  private static let ice = #"""
    {"cubes": {"above": [], "inside": [\#(cube)]}, "large": {"above": [], "inside": [\#(cube)]},
    "crushed": {"above": [\#(cube)], "inside": []}}
    """#
  /// What each glass has besides its shapes.
  private static let onAGlass = #"""
    "rim": {"left": 10, "right": 110, "top": 34}, "places": {"side": [60, 30]},
    "sized": {"band": [{"rect": [-10, 0, 20, 5], "paint": "fill", "stroke": 4, "round": true}]},
    "behind": ["lemon"], "ice": \#(ice)
    """#
  private static let names = HomeBar.Glass.allCases.map(\.rawValue)

  private static func read(_ text: String) -> Drawings {
    Drawings.reading { Data(text.utf8) }
  }

  /// A file whose every glass is one circle, but for the rocks glass, which has `shapes`. Every
  /// garnish is a gold dot, but for the lemon, a band worked out for the glass and drawn behind it.
  private static func file(
    _ shapes: String,
    version: String = "2",
    glasses: [String] = names
  ) -> String {
    let drawn = glasses.map { #""\#($0)": {"shapes": [\#($0 == "rocks" ? shapes : circle)], \#(onAGlass)}"# }
    let garnishes = Garnish.allCases.map { #""\#($0.rawValue)": [\#($0 == .lemon ? band : dot)]"# }
    return #"""
      {"drawingsVersion": \#(version),
      "colors": {"gold": "#FFD700", "sky": {"light": "#99CCFF", "dark": "#003366"}},
      "glasses": {\#(drawn.joined(separator: ","))},
      "shapes": {"dot": [{"circle": [1, 2, 3], "paint": "gold"}]},
      "garnishes": {\#(garnishes.joined(separator: ","))}}
      """#
  }

  /// The element's own color in light and dark, or `nil` if it is painted by a role.
  private static func colors(_ element: DrawingElement) -> [Int]? {
    guard case .fixed(let color) = element.paint else { return nil }
    return [UIUserInterfaceStyle.light, .dark].map { style in
      let resolved = UIColor(color).resolvedColor(with: UITraitCollection(userInterfaceStyle: style))
      var (red, green, blue) = (CGFloat(0), CGFloat(0), CGFloat(0))
      resolved.getRed(&red, green: &green, blue: &blue, alpha: nil)
      return [red, green, blue].reduce(0) { $0 << 8 | Int(($1 * 255).rounded()) }
    }
  }

  private static func isGlass(_ element: DrawingElement) -> Bool {
    if case .glass = element.paint { true } else { false }
  }

  private static func isIce(_ element: DrawingElement) -> Bool {
    if case .ice = element.paint { true } else { false }
  }

  private static func isLiquid(_ element: DrawingElement) -> Bool {
    if case .liquid = element.paint { true } else { false }
  }

  @Test("the shipped file reads and has all 11 glasses")
  func shipped() {
    #expect(Drawings.shared.failure == nil)
    #expect(HomeBar.Glass.allCases.count == 11)
    for glass in HomeBar.Glass.allCases {
      let shape = Drawings.shared.shape(of: glass)
      #expect(shape.contains(where: Self.isGlass) && shape.contains(where: Self.isLiquid), "\(glass)")
    }
  }

  @Test("every garnish of the shipped file has its shapes and a place", arguments: HomeBar.Glass.allCases)
  func shippedGarnishes(glass: HomeBar.Glass) throws {
    #expect(Garnish.allCases.count == 13)
    let garnishes = try #require(Drawings.shared.glass(glass)).garnishes
    #expect(Set(garnishes.keys) == Set(Garnish.allCases))
    for (garnish, pieces) in garnishes {
      #expect(pieces.count == (garnish == .orangeCherry ? 2 : 1), "\(garnish)")
      // Every garnish has colors of its own, whatever the drink.
      let elements = pieces.flatMap(\.elements)
      #expect(!elements.isEmpty && elements.allSatisfy { Self.colors($0) != nil }, "\(garnish)")
    }
  }

  @Test("a garnish has its colors, moves to its place and goes on its side of the glass")
  func garnish() throws {
    let rocks = try #require(Self.read(Self.file(Self.circle)).glass(.rocks))
    #expect(rocks.rim == GlassDrawing.Rim(left: 10, right: 110, top: 34))
    let lemon = rocks.placed(.lemon)
    try #require(lemon.behind.count == 1 && lemon.front.isEmpty)
    #expect(Self.colors(lemon.behind[0]) == [0x99CCFF, 0x003366])
    #expect(lemon.behind[0].strokeWidth == 4 && lemon.behind[0].roundCaps)
    #expect(lemon.behind[0].path.boundingRect == CGRect(x: 50, y: 30, width: 20, height: 5))
    let cherry = rocks.placed(.cherry)
    try #require(cherry.behind.isEmpty && cherry.front.count == 1)
    #expect(Self.colors(cherry.front[0]) == [0xFFD700, 0xFFD700])
  }

  /// A part of the good file, and what each fault puts in its place.
  private static let garnishFaults: [(String, String)] = [
    // A garnish that is missing, that CAT-062 doesn't have, or that has no pieces.
    (#""mint": [\#(dot)]"#, #""thyme": [\#(dot)]"#),
    (#""mint": [\#(dot)]"#, #""mint": [\#(dot)], "thyme": [\#(dot)]"#),
    (#""mint": [\#(dot)]"#, #""mint": []"#),
    // A shape or a place that a glass doesn't have, or a shape that is in both lists.
    (#""shape": "dot""#, #""shape": "star""#),
    (#""at": "side""#, #""at": "bottom""#),
    (#""sized": {"band""#, #""sized": {"ribbon""#),
    (#""sized": {"#, #""sized": {"dot": [\#(circle)], "#),
    (#""side": [60, 30]"#, #""side": [60]"#),
    // A color or a paint that doesn't exist, or isn't a color.
    (#""fill": "sky""#, #""fill": "sea""#),
    (#""colors": {"fill": "sky"}"#, #""colors": {}"#),
    (#", "colors": {"fill": "sky"}"#, ""),
    (#""colors": {"fill": "sky"}"#, #""colors": null"#),
    (##""gold": "#FFD700""##, #""gold": "FFD700""#),
    (##""gold": "#FFD700""##, ##""gold": "#FFD70""##),
    (##""gold": "#FFD700""##, ##""gold": "#+FD700""##),
    (##""gold": "#FFD700""##, #""gold": 7"#),
    (##", "dark": "#003366""##, ""),
    // A glass without one of its other parts.
    (#""top": 34"#, #""top": "34""#),
    (#""rim": {"#, #""brim": {"#),
    (#""behind": ["lemon"]"#, #""behind": ["thyme"]"#),
    (#""behind": ["lemon"]"#, #""beyond": ["lemon"]"#)
  ]

  @Test("any fault in a garnish or a color makes the whole file unreadable", arguments: garnishFaults)
  func badGarnish(_ part: String, _ fault: String) throws {
    let good = Self.file(Self.circle)
    let range = try #require(good.range(of: part))
    let drawings = Self.read(good.replacingCharacters(in: range, with: fault))
    #expect(drawings.failure == .badContents)
    #expect(HomeBar.Glass.allCases.allSatisfy { drawings.glass($0) == nil })
  }

  @Test("each kind of ice has its colors and goes behind the glass or on its drink")
  func ice() throws {
    let rocks = try #require(Self.read(Self.file(Self.circle)).glass(.rocks))
    #expect(Set(rocks.ice.keys) == Set(Ice.allCases).subtracting([Ice.none]))
    let cubes = try #require(rocks.ice[.cubes])
    try #require(cubes.above.isEmpty && cubes.inside.count == 1)
    #expect(Self.isIce(cubes.inside[0]))
    let crushed = try #require(rocks.ice[.crushed])
    try #require(crushed.above.count == 1 && crushed.inside.isEmpty)
    #expect(Self.isIce(crushed.above[0]))
  }

  @Test(
    "a glass without every kind of ice makes the whole file unreadable",
    arguments: [
      (#""ice": {"cubes""#, #""snow": {"cubes""#),
      (#""large": {"#, #""shaved": {"#),
      (#""large": {"#, #""none": {"above": [], "inside": [\#(cube)]}, "large": {"#),
      (#""above": [], "inside": [\#(cube)]"#, #""above": [], "inside": []"#),
      (#""above": [], "inside": [\#(cube)]"#, #""inside": [\#(cube)]"#)
    ]
  )
  func badIce(_ part: String, _ fault: String) throws {
    let good = Self.file(Self.circle)
    let range = try #require(good.range(of: part))
    let drawings = Self.read(good.replacingCharacters(in: range, with: fault))
    #expect(drawings.failure == .badContents)
    #expect(HomeBar.Glass.allCases.allSatisfy { drawings.glass($0) == nil })
  }

  @Test("a shape has what the file gives it")
  func shape() throws {
    let drawings = Self.read(
      Self.file(
        #"""
        {"path": "M0 0h10v20z", "paint": "glass", "stroke": 9, "round": true},
        {"rect": [10, 20, 30, 10], "corner": 0, "turn": 90, "paint": "ice"},
        {"rect": [10, 20, 30, 10], "turn": 90, "about": [10, 20], "paint": "stem"},
        {"circle": [50, 60, 5], "paint": "liquid"}
        """#
      )
    )
    #expect(drawings.failure == nil)
    let shapes = drawings.shape(of: .rocks)
    try #require(shapes.count == 4)
    #expect(Self.isGlass(shapes[0]) && shapes[0].strokeWidth == 9 && shapes[0].roundCaps)
    #expect(Self.isLiquid(shapes[3]) && shapes[3].strokeWidth == nil && !shapes[3].roundCaps)
    // The two turned ones go a quarter turn about their own center, then about their corner.
    let boxes = [
      CGRect(x: 0, y: 0, width: 10, height: 20), CGRect(x: 20, y: 10, width: 10, height: 30),
      CGRect(x: 0, y: 20, width: 10, height: 30), CGRect(x: 45, y: 55, width: 10, height: 10)
    ]
    for (shape, box) in zip(shapes, boxes) {
      let bounds = shape.path.boundingRect
      #expect(abs(bounds.minX - box.minX) < 0.01 && abs(bounds.maxX - box.maxX) < 0.01, "\(bounds)")
      #expect(abs(bounds.minY - box.minY) < 0.01 && abs(bounds.maxY - box.maxY) < 0.01, "\(bounds)")
    }
  }

  @Test("a file that is not there, not JSON or of another version says so")
  func unreadable() {
    #expect(Drawings.reading { throw CocoaError(.fileNoSuchFile) }.failure == .notFound)
    #expect(Self.read("{ not json").failure == .notJSON)
    #expect(Self.read(Self.file(Self.circle, version: "1")).failure == .unknownVersion)
    #expect(Self.read(Self.file(Self.circle, version: #""2""#)).failure == .unknownVersion)
    #expect(Self.read("{}").failure == .unknownVersion)
  }

  @Test("a file without exactly the 11 glasses is unreadable")
  func glasses() {
    #expect(Self.read(Self.file(Self.circle)).failure == nil)
    let files = [
      "[]",
      #"{"drawingsVersion": 2}"#,
      Self.file(Self.circle, glasses: Self.names.filter { $0 != "tiki" }),
      Self.file(Self.circle, glasses: Self.names + ["teacup"])
    ]
    for file in files { #expect(Self.read(file).failure == .badContents, "\(file)") }
  }

  @Test(
    "one bad shape makes the whole file unreadable",
    arguments: [
      "",
      "7",
      #"{"paint": "glass"}"#,
      #"{"circle": [1, 2, 3], "rect": [1, 2, 3, 4], "paint": "glass"}"#,
      #"{"circle": [1, 2], "paint": "glass"}"#,
      #"{"circle": [1, 2, "3"], "paint": "glass"}"#,
      #"{"rect": [1, 2, 3], "paint": "glass"}"#,
      #"{"rect": [1, 2, 3, 4], "turn": 5, "about": [1], "paint": "glass"}"#,
      #"{"rect": [1, 2, 3, 4], "corner": "5", "paint": "glass"}"#,
      #"{"circle": [1, 2, 3]}"#,
      #"{"circle": [1, 2, 3], "paint": "silver"}"#,
      #"{"circle": [1, 2, 3], "paint": "glass", "round": 1}"#,
      #"{"path": "", "paint": "glass"}"#,
      #"{"path": "L1 2", "paint": "glass"}"#,
      #"{"path": "M1 2L3", "paint": "glass"}"#,
      #"{"path": "M1 2Q3 4 5 6", "paint": "glass"}"#,
      #"{"path": "M1 2A3 4 0 0 1 5 6", "paint": "glass"}"#,
      #"{"path": "M1 2z3", "paint": "glass"}"#,
      #"{"path": "M1 2#", "paint": "glass"}"#
    ]
  )
  func badShape(_ shape: String) {
    let drawings = Self.read(Self.file(shape))
    #expect(drawings.failure == .badContents)
    #expect(HomeBar.Glass.allCases.allSatisfy { drawings.shape(of: $0).isEmpty })
  }

  @Test("with no drawings a drink has nothing to draw, its garnish included")
  func nothingToDraw() {
    let drawings = Self.read("")
    #expect(drawings.failure == .notJSON)
    for glass in HomeBar.Glass.allCases {
      #expect(DrinkDrawing.elements(glass: glass, ice: .cubes, garnish: .cherry, drawings: drawings).isEmpty)
    }
  }
}
