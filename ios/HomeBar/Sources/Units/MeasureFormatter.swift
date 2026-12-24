/// The unit a recipe's volumes are shown in.
enum DisplayUnit: String, CaseIterable, Sendable {
  case milliliters = "ml"
  case ounces = "oz"
  case parts

  /// What every recipe shows until the person chooses.
  static let standard = DisplayUnit.ounces
}

/// The text of one line's measure, implementing `specs/008-recipe-options/contracts/units.md`.
///
/// Pure, and `Int` arithmetic only: no locale or number formatter, so both platforms and every
/// region produce the same string. Only `ml` lines convert; dashes and counts read the same in
/// every unit.
enum MeasureFormatter {
  /// The smallest volume in the recipe, optional lines included: what one part is. `nil` when
  /// there is no volume line.
  static func base(lines: [RecipeIngredientLine]) -> Int? {
    lines.compactMap { $0.unit == .milliliters ? $0.amount : nil }.min()
  }

  /// With no volume lines every unit renders identically, so there is nothing to choose.
  static func hasVolume(lines: [RecipeIngredientLine]) -> Bool {
    base(lines: lines) != nil
  }

  /// The measure as shown. `nil` when the line has no amount. `base` is used only for `parts`.
  static func text(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?) -> String? {
    guard let amount = line.amount else { return nil }
    switch line.unit {
    case nil: return String(amount)
    case .dash: return amount == 1 ? "1 dash" : "\(String(amount)) dashes"
    case .milliliters:
      switch unit {
      case .milliliters: return "\(String(amount)) ml"
      case .ounces: return ounces(quarterOunces(amount))
      case .parts: return parts(halfParts(amount, base: base))
      }
    }
  }

  /// The measure as assistive technology reads it: words, never `ml` or a fraction glyph.
  static func spoken(line: RecipeIngredientLine, unit: DisplayUnit, base: Int?) -> String? {
    guard let amount = line.amount, line.unit == .milliliters else {
      // Dashes and counts are spoken as shown.
      return text(line: line, unit: unit, base: base)
    }
    switch unit {
    case .milliliters: return amount == 1 ? "1 milliliter" : "\(String(amount)) milliliters"
    case .ounces: return spokenOunces(quarterOunces(amount))
    case .parts: return spokenParts(halfParts(amount, base: base))
    }
  }

  /// Round half up to the nearest quarter ounce (30 ml to the ounce), never below one quarter.
  private static func quarterOunces(_ amount: Int) -> Int {
    max(1, (amount * 8 + 30) / 60)
  }

  /// Round half up to the nearest half part.
  private static func halfParts(_ amount: Int, base: Int?) -> Int {
    guard let base else {
      preconditionFailure("a volume line in parts needs its recipe's base")
    }
    return (amount * 4 + base) / (2 * base)
  }

  private static func ounces(_ quarters: Int) -> String {
    let whole = quarters / 4
    let fraction = ["", "¼", "½", "¾"][quarters % 4]
    return "\(whole > 0 ? String(whole) : "")\(fraction) oz"
  }

  private static func spokenOunces(_ quarters: Int) -> String {
    let whole = quarters / 4
    let fraction = quarters % 4
    if whole == 0 {
      return ["a quarter of an ounce", "half an ounce", "three quarters of an ounce"][fraction - 1]
    }
    if fraction == 0 { return whole == 1 ? "1 ounce" : "\(String(whole)) ounces" }
    let words = ["a quarter", "a half", "three quarters"][fraction - 1]
    return "\(String(whole)) and \(words) ounces"
  }

  private static func parts(_ halves: Int) -> String {
    let fraction = halves % 2 == 1 ? "½" : ""
    return "\(String(halves / 2))\(fraction) \(halves == 2 ? "part" : "parts")"
  }

  private static func spokenParts(_ halves: Int) -> String {
    halves % 2 == 1 ? "\(String(halves / 2)) and a half parts" : parts(halves)
  }
}
