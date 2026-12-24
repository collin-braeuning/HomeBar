/// Every user-facing string of the unit control and of favorites, declared once. Verbatim from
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

extension Copy {
  enum Favorites {
    static let add = "Add to favorites"
    static let remove = "Remove from favorites"
    static func add(_ name: String) -> String { "Add \(name) to favorites" }
    static func remove(_ name: String) -> String { "Remove \(name) from favorites" }

    static let filter = "Favorites"
    static let filterOn = "Showing favorites only"
    static let filterOff = "Showing all recipes"

    static let emptyTitle = "No favorites yet"
    static let emptyBody = "Tap the heart on a recipe to add it here."
  }
}
