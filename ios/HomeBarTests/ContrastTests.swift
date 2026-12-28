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
  ] + ingredientPairs

  nonisolated static let ingredientPairs = IngredientCategory.allCases.flatMap { category in
    let colors = IngredientColors.of(category)
    let name = category.rawValue
    return [
      Pair("ink on \(name) owned", Palette.ink, on: colors.owned, 4.5),
      Pair("ink on \(name) not owned", Palette.ink, on: colors.notOwned, 4.5),
      Pair("categoryText on \(name) owned", Palette.categoryText, on: colors.owned, 4.5),
      Pair("categoryText on \(name) not owned", Palette.categoryText, on: colors.notOwned, 4.5),
      Pair("ring on \(name) not owned", Palette.ring, on: colors.notOwned, 3),
      Pair("categoryIcon on \(name) icon", Palette.categoryIcon, on: colors.icon, 3),
      Pair("ink on \(name) suggestion", Palette.ink, on: colors.suggestion, 4.5),
      Pair("controlInk on \(name) suggestion", Palette.controlInk, on: colors.suggestion, 4.5)
    ]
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
