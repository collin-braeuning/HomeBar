/// Every user-facing string of the unit control, declared once. Verbatim from
/// `specs/008-recipe-options/contracts/copy.md`. Change a string there first. Measure text is not
/// here: it is computed by `MeasureFormatter`.
extension Copy {
  enum Units {
    static let control = "Units"
    static let millilitersLabel = "ml"
    static let ouncesLabel = "oz"
    static let partsLabel = "parts"
    static let millilitersSpoken = "Milliliters"
    static let ouncesSpoken = "Ounces"
    static let partsSpoken = "Parts"

    static func label(for unit: DisplayUnit) -> String {
      switch unit {
      case .milliliters: millilitersLabel
      case .ounces: ouncesLabel
      case .parts: partsLabel
      }
    }

    static func spoken(for unit: DisplayUnit) -> String {
      switch unit {
      case .milliliters: millilitersSpoken
      case .ounces: ouncesSpoken
      case .parts: partsSpoken
      }
    }
  }
}
