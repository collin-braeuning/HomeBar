import Foundation
import SwiftUI
import Testing

@testable import HomeBar

/// Reading `drawings.json` (DRW-002 to DRW-005, DRW-009).
struct DrawingsTests {
  private static let circle = #"{"circle": [60, 75, 20], "paint": "glass"}"#
  private static let names = HomeBar.Glass.allCases.map(\.rawValue)

  private static func read(_ text: String) -> Drawings {
    Drawings.reading { Data(text.utf8) }
  }

  /// A file whose every glass is one circle, but for the rocks glass, which has `shapes`.
  private static func file(
    _ shapes: String,
    version: String = "1",
    glasses: [String] = names
  ) -> String {
    let drawn = glasses.map { #""\#($0)": {"shapes": [\#($0 == "rocks" ? shapes : circle)]}"# }
    return #"{"drawingsVersion": \#(version), "glasses": {\#(drawn.joined(separator: ","))}}"#
  }

  private static func isGlass(_ element: DrawingElement) -> Bool {
    if case .glass = element.paint { true } else { false }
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
    #expect(Self.read(Self.file(Self.circle, version: "2")).failure == .unknownVersion)
    #expect(Self.read(Self.file(Self.circle, version: #""1""#)).failure == .unknownVersion)
    #expect(Self.read("{}").failure == .unknownVersion)
  }

  @Test("a file without exactly the 11 glasses is unreadable")
  func glasses() {
    #expect(Self.read(Self.file(Self.circle)).failure == nil)
    let files = [
      "[]",
      #"{"drawingsVersion": 1}"#,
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
      #"{"circle": [1, 2, 3], "paint": "gold"}"#,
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
      #expect(DrinkDrawing.elements(glass: glass, garnish: .cherry, drawings: drawings).isEmpty)
    }
  }
}
