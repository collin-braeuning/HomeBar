extension IngredientCategory {
  /// Sentence-case label (PAN-004). Presentation only: the wire value and the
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
  /// One label for the whole row (PAN-008). Unowned until told otherwise.
  var accessibilityLabel: String { accessibilityLabel(owned: false) }

  /// `"<name>, <category>, owned"` or `"<name>, <category>, not owned"`: ownership is stated in
  /// both states (PAN-008).
  func accessibilityLabel(owned: Bool) -> String {
    "\(name), \(category.displayName), " + (owned ? "owned" : "not owned")
  }
}
