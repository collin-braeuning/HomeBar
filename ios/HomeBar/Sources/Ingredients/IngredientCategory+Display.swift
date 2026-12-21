extension IngredientCategory {
  /// Sentence-case label (copy.md, Row copy). Presentation only: the wire value and the
  /// decoded model stay lowercase.
  var displayName: String {
    switch self {
    case .spirit: "Spirit"
    case .liqueur: "Liqueur"
    case .mixer: "Mixer"
    case .juice: "Juice"
    case .syrup: "Syrup"
    case .bitters: "Bitters"
    case .garnish: "Garnish"
    case .other: "Other"
    }
  }
}

extension Ingredient {
  /// One label for the whole row (FR-026). Unowned until told otherwise.
  var accessibilityLabel: String { accessibilityLabel(owned: false) }

  /// `"<name>, <category>, owned"` or `"<name>, <category>, not owned"`: ownership is stated in
  /// both states (FR-026, copy.md, Row copy).
  func accessibilityLabel(owned: Bool) -> String {
    "\(name), \(category.displayName), " + (owned ? "owned" : "not owned")
  }
}
