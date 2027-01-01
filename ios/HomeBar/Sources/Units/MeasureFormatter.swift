/// The unit a recipe's volumes are shown in.
enum DisplayUnit: String, CaseIterable, Sendable {
  case milliliters = "ml"
  case ounces = "oz"
  case parts

  /// What every recipe shows until the person chooses.
  static let standard = DisplayUnit.ounces
}

/// The text of one line's measure, implementing specs/areas/units.md (UNT-001 to UNT-026,
/// unitContractVersion 5).
///
/// Pure, and `Int` arithmetic only: no locale or number formatter, so both platforms and every
/// region produce the same string. Only `ml` lines convert; everything else reads the same in
/// every unit. Conversion works on half millilitres, so that 22.5 ml is the integer 45.
///
/// The quantity multiplies the amount as shown, after rounding (UNT-009, UNT-010).
/// It never changes the base, and a line with no amount reads the same at every quantity.
enum MeasureFormatter {
  /// The smallest volume in the recipe, optional lines included: what one part is, in half
  /// millilitres. `nil` when there is no volume line.
  static func base(lines: [RecipeIngredientLine]) -> Int? {
    lines.compactMap { $0.unit?.converts == true ? $0.amountQuarters.map(halfMilliliters) : nil }
      .min()
  }

  /// With no volume lines every unit renders identically, so there is nothing to choose.
  static func hasVolume(lines: [RecipeIngredientLine]) -> Bool {
    base(lines: lines) != nil
  }

  /// With no amount there is nothing for a quantity to multiply.
  static func hasAmount(lines: [RecipeIngredientLine]) -> Bool {
    lines.contains { $0.amountQuarters != nil }
  }

  /// A line's choices as words: `A`, `A or B`, `A, B or C` (UNT-022).
  static func choiceText(_ names: [String]) -> String {
    guard names.count > 1, let last = names.last else { return names.first ?? "" }
    return "\(names.dropLast().joined(separator: ", ")) or \(last)"
  }

  /// `text`, the line's joined words, with its last word plural where UNT-023 asks: a count of
  /// more than one drink written as 1, or a count written above 1 that does not end in "s".
  static func pluralized(
    _ text: String, of line: RecipeIngredientLine, quantity: Int
  ) -> String {
    guard line.unit == nil, let quarters = line.amountQuarters else { return text }
    let applies = quarters > 4 ? !text.lowercased().hasSuffix("s") : quantity > 1
    return applies ? plural(text) : text
  }

  /// The plural of the last word of `word`, by UNT-024's three rules. `word` may be a
  /// whole line, because only its end is read and changed.
  static func plural(_ word: String) -> String {
    let lower = word.lowercased()
    if lower.hasSuffix("y"), let before = lower.dropLast().last,
      before.isASCII, before.isLetter, !"aeiou".contains(before) {
      return "\(word.dropLast())ies"
    }
    let takesEs = ["s", "x", "z", "ch", "sh"].contains { lower.hasSuffix($0) }
    return word + (takesEs ? "es" : "s")
  }

  /// The measure as shown, for `quantity` drinks. `nil` when the line has no measure. `base` is
  /// used only for `parts`.
  static func text(
    line: RecipeIngredientLine, unit: DisplayUnit, base: Int?, quantity: Int = 1
  ) -> String? {
    precondition(quantity >= 1, "a quantity is 1 or more")
    guard let lineUnit = line.unit else {
      return line.amountQuarters.map { String($0 * quantity / 4) }
    }
    if lineUnit.forbidsAmount { return wording(lineUnit) }
    guard let written = line.amountQuarters else { return nil }
    if lineUnit.converts {
      return volume(halfMilliliters(written), unit: unit, base: base, quantity: quantity)
    }
    let quarters = written * quantity
    if lineUnit == .grams { return "\(quarters / 4) g" }
    let name = lineUnit.rawValue
    let plural = lineUnit == .dash ? "dashes" : "\(name)s"
    if lineUnit.allowsFraction { return "\(fraction(quarters)) \(quarters > 4 ? plural : name)" }
    return counted(quarters / 4, name, plural)
  }

  /// The measure as assistive technology reads it: words, never `ml` or a fraction glyph.
  static func spoken(
    line: RecipeIngredientLine, unit: DisplayUnit, base: Int?, quantity: Int = 1
  ) -> String? {
    precondition(quantity >= 1, "a quantity is 1 or more")
    if line.unit == .grams {
      return line.amountQuarters.map { counted($0 * quantity / 4, "gram", "grams") }
    }
    guard let lineUnit = line.unit, let quarters = line.amountQuarters,
      lineUnit.converts || lineUnit.allowsFraction
    else {
      // Counts, small counts, splashes, pinches and top-ups are spoken as shown.
      return text(line: line, unit: unit, base: base, quantity: quantity)
    }
    guard lineUnit.converts else {
      return spokenQuarters(quarters * quantity, of: lineUnit.rawValue, article: "a")
    }
    let half = halfMilliliters(quarters)
    switch unit {
    case .milliliters: return spokenMilliliters(half * quantity)
    case .ounces:
      return spokenQuarters(quarterOunces(half) * quantity, of: "ounce", article: "an")
    case .parts: return spokenParts(halfParts(half, base: base) * quantity)
    }
  }

  /// The words of a unit that takes no amount.
  private static func wording(_ unit: LineUnit) -> String? {
    switch unit {
    case .splash: "A splash of"
    case .pinch: "A pinch of"
    case .top: "Top with"
    case .milliliters, .dash, .drop, .barspoon, .teaspoon, .tablespoon, .shot, .grams: nil
    }
  }

  private static func volume(
    _ half: Int, unit: DisplayUnit, base: Int?, quantity: Int
  ) -> String {
    switch unit {
    case .milliliters: milliliters(half * quantity)
    case .ounces: "\(fraction(quarterOunces(half) * quantity)) oz"
    case .parts: parts(halfParts(half, base: base) * quantity)
    }
  }

  private static func milliliters(_ half: Int) -> String {
    "\(String(half / 2))\(half % 2 == 1 ? ".5" : "") ml"
  }

  /// A volume's amount is a multiple of 0.5, so its quarters are always even.
  private static func halfMilliliters(_ quarters: Int) -> Int {
    quarters / 2
  }

  /// Round half up to the nearest quarter ounce (30 ml to the ounce), never below one quarter.
  private static func quarterOunces(_ half: Int) -> Int {
    max(1, (half * 4 + 30) / 60)
  }

  /// Round half up to the nearest half part. `base` is in half millilitres, as `half` is.
  private static func halfParts(_ half: Int, base: Int?) -> Int {
    guard let base else {
      preconditionFailure("a volume line in parts needs its recipe's base")
    }
    return (half * 4 + base) / (2 * base)
  }

  private static func counted(_ count: Int, _ one: String, _ many: String) -> String {
    "\(String(count)) \(count == 1 ? one : many)"
  }

  /// Quarters as a number with a fraction glyph: `½`, `2`, `1¾`.
  private static func fraction(_ quarters: Int) -> String {
    let whole = quarters / 4
    let glyph = ["", "¼", "½", "¾"][quarters % 4]
    return "\(whole > 0 ? String(whole) : "")\(glyph)"
  }

  /// Quarters of an ounce or of a spoon, in words.
  private static func spokenQuarters(_ quarters: Int, of name: String, article: String) -> String {
    let whole = quarters / 4
    let rest = quarters % 4
    if whole == 0 {
      let words = ["a quarter of", "half", "three quarters of"][rest - 1]
      return "\(words) \(article) \(name)"
    }
    if rest == 0 { return counted(whole, name, "\(name)s") }
    let words = ["a quarter", "a half", "three quarters"][rest - 1]
    return "\(String(whole)) and \(words) \(name)s"
  }

  private static func spokenMilliliters(_ half: Int) -> String {
    if half % 2 == 0 { return counted(half / 2, "milliliter", "milliliters") }
    return half == 1 ? "half a milliliter" : "\(String(half / 2)) and a half milliliters"
  }

  private static func parts(_ halves: Int) -> String {
    let fraction = halves % 2 == 1 ? "½" : ""
    return "\(String(halves / 2))\(fraction) \(halves == 2 ? "part" : "parts")"
  }

  private static func spokenParts(_ halves: Int) -> String {
    halves % 2 == 1 ? "\(String(halves / 2)) and a half parts" : parts(halves)
  }
}
