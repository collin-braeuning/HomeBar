import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// SHL-056: text has at least 4.5 to 1 against what is behind it, and marks that carry meaning at
/// least 3 to 1, in light and dark.
@MainActor
@Suite("Contrast")
struct ContrastTests {
  struct Pair: Sendable, CustomTestStringConvertible {
    let testDescription: String
    let front: Color
    let back: Color
    let minimum: Double

    init(_ name: String, _ front: Color, on back: Color, _ minimum: Double) {
      testDescription = name
      self.front = front
      self.back = back
      self.minimum = minimum
    }
  }

  nonisolated static let pairs = [
    Pair("ink on page", Palette.ink, on: Palette.page, 4.5),
    Pair("ink on panel", Palette.ink, on: Palette.panel, 4.5),
    Pair("quietInk on page", Palette.quietInk, on: Palette.page, 4.5),
    Pair("quietInk on panel", Palette.quietInk, on: Palette.panel, 4.5),
    Pair("quietInk on field", Palette.quietInk, on: Palette.field, 4.5),
    Pair("onInk on ink", Palette.onInk, on: Palette.ink, 4.5),
    Pair("warning text on warning fill", Palette.warningText, on: Palette.warningFill, 4.5),
    Pair("warning mark on warning fill", Palette.warningMark, on: Palette.warningFill, 3),
    Pair("warning mark on page", Palette.warningMark, on: Palette.page, 4.5)
  ]

  /// Every color a shipped ingredient has, with one ingredient that has it, and the default.
  static func ingredientColors() throws -> [(name: String, color: UInt32)] {
    let listed = try ShippedCatalogTests.shipped().ingredients.filter { !$0.alwaysOwned }
    return listed.map { ($0.name, $0.color) } + [("default", Look.default.color)]
  }

  /// The liquors' colors, whose tiles take the same shades (CAT-076).
  static func liquorColors() throws -> [(name: String, color: UInt32)] {
    try ShippedCatalogTests.shipped().liquors.map { ("\($0.name) liquor", $0.color) }
  }

  /// PAN-076's table for one ingredient's color.
  static func ingredientPairs(_ name: String, _ color: UInt32) -> [Pair] {
    let shades = Shades.of(color)
    let icon = IngredientIconColors(color)
    let owned = shades.color(\.header)
    let notOwned = shades.color(\.card)
    let suggestion = shades.color(\.card)
    return [
      Pair("\(name): ink on owned", Palette.ink, on: owned, 4.5),
      Pair("\(name): ink on not owned", Palette.ink, on: notOwned, 4.5),
      Pair("\(name): category on owned", Palette.categoryText, on: owned, 4.5),
      Pair("\(name): category on not owned", Palette.categoryText, on: notOwned, 4.5),
      Pair("\(name): ring on not owned", Palette.ring, on: notOwned, 3),
      Pair("\(name): check on owned", Palette.ink, on: owned, 3),
      Pair("\(name): suggestion's name", Palette.ink, on: suggestion, 4.5),
      Pair("\(name): what it finishes", Palette.controlInk, on: suggestion, 4.5),
      Pair("\(name): picture on its shape", Color(hex: icon.picture), on: Color(hex: color), 3),
      Pair("\(name): picture with no shape", IngredientIconColors.bare(color), on: suggestion, 3)
    ]
  }

  @Test(
    "every shipped ingredient and the default meet PAN-076's minimums",
    arguments: [UIUserInterfaceStyle.light, .dark]
  )
  func ingredientsMeetMinimums(style: UIUserInterfaceStyle) throws {
    let colors = try Self.ingredientColors()
    #expect(colors.count == 135)
    let liquors = try Self.liquorColors()
    #expect(liquors.count == 10)
    for pair in (colors + liquors).flatMap({ Self.ingredientPairs($0.name, $0.color) }) {
      let ratio = Self.contrast(Self.resolve(pair.front, style), Self.resolve(pair.back, style))
      #expect(ratio >= pair.minimum, "\(pair.testDescription) \(ratio)")
    }
  }

  @Test(
    "a suggested brand, in quietInk, reads on every drink's owned and not-owned rows (REC-089)",
    arguments: [UIUserInterfaceStyle.light, .dark]
  )
  func brandOnRows(style: UIUserInterfaceStyle) throws {
    let branded = try ShippedCatalogTests.shipped().recipes.filter { recipe in
      recipe.ingredients.contains { $0.brand != nil }
    }
    #expect(!branded.isEmpty)
    for recipe in branded {
      let shades = recipe.look.shades
      for row in [shades.color(\.header), shades.color(\.card)] {
        let ratio = Self.contrast(Self.resolve(Palette.quietInk, style), Self.resolve(row, style))
        #expect(ratio >= 4.5, "\(recipe.name): \(ratio)")
      }
    }
  }

  @Test(
    "the picture on the color stands out (PAN-076)",
    // A pale color, a dark one and the default, each with its picture.
    arguments: [(0xFFFFFF, 0x17171B), (0x000000, 0xFFFFFF), (0xABABB0, 0x17171B)] as [(UInt32, UInt32)]
  )
  func picture(color: UInt32, expected: UInt32) {
    #expect(IngredientIconColors(color).picture == expected)
  }

  @Test("the contrast function gives the known ratios")
  func knownRatios() {
    let black = UIColor.black
    let white = UIColor.white
    #expect(abs(Self.contrast(black, white) - 21) < 0.001)
    #expect(abs(Self.contrast(white, black) - 21) < 0.001)
    #expect(abs(Self.contrast(white, white) - 1) < 0.001)
    // #777777 on white, a published near miss of 4.5.
    let grey = UIColor(white: 0x77 / 255.0, alpha: 1)
    #expect(abs(Self.contrast(grey, white) - 4.48) < 0.005)
  }

  @Test("light and dark resolve to different colors")
  func appearancesDiffer() {
    #expect(Self.contrast(Self.resolve(Palette.page, .light), .white) < 1.001)
    #expect(Self.contrast(Self.resolve(Palette.page, .dark), .black) < 1.001)
  }

  @Test("every pair meets its minimum", arguments: pairs, [UIUserInterfaceStyle.light, .dark])
  func pairMeetsMinimum(pair: Pair, style: UIUserInterfaceStyle) {
    let ratio = Self.contrast(Self.resolve(pair.front, style), Self.resolve(pair.back, style))
    #expect(ratio >= pair.minimum, "\(ratio)")
  }

  static func resolve(_ color: Color, _ style: UIUserInterfaceStyle) -> UIColor {
    UIColor(color).resolvedColor(with: UITraitCollection(userInterfaceStyle: style))
  }

  /// WCAG's contrast ratio of two opaque colors.
  static func contrast(_ first: UIColor, _ second: UIColor) -> Double {
    let lighter = max(luminance(first), luminance(second))
    let darker = min(luminance(first), luminance(second))
    return (lighter + 0.05) / (darker + 0.05)
  }

  private static func luminance(_ color: UIColor) -> Double {
    var red: CGFloat = 0, green: CGFloat = 0, blue: CGFloat = 0, alpha: CGFloat = 0
    color.getRed(&red, green: &green, blue: &blue, alpha: &alpha)
    func linear(_ value: CGFloat) -> Double {
      let value = Double(value)
      return value <= 0.04045 ? value / 12.92 : pow((value + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * linear(red) + 0.7152 * linear(green) + 0.0722 * linear(blue)
  }
}
