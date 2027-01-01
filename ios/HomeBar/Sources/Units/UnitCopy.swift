/// Every user-facing string of the unit control, the quantity control and favorites, declared once.
/// Verbatim from the Copy section of specs/areas/recipes.md. Change a string there first. Measure
/// text is not here: it is computed by `MeasureFormatter`.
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
  enum Quantity {
    static let control = "Quantity"
    static let decrease = "Decrease quantity"
    static let increase = "Increase quantity"
    /// The quantity as spoken. ASCII digits, never a locale-aware formatter.
    static func value(_ quantity: Int) -> String {
      quantity == 1 ? "1 drink" : "\(String(quantity)) drinks"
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

    static let emptyTitle = "No favorites yet"
    static let emptyBody = "Tap the heart on a recipe to add it here."
  }
}

/// The recipe list's filters and their sheet (the Copy section of specs/areas/recipes.md).
extension Copy {
  enum Filters {
    static let button = "Filter"
    static let noneOn = "None on"
    static func on(_ count: Int) -> String { "\(count) on" }

    static func narrowing(visible: Int, total: Int) -> String {
      "Showing \(visible) of \(total) recipes"
    }

    static let noMatchesHeading = "No matches"
    static let noMatchesBody = "No recipes match the current search and filters. Try clearing one."
    static let noMatchesAnnouncement = "No matches. No recipes match the current search and filters."

    static let title = "Filters"
    static let cancel = "Cancel"
    static let clearAll = "Clear all"
    static let liquors = "Liquors"
    static let liquorsCombine = "· any of these"
    static let liquorsSpoken = "Liquors, any of these"
    static let ingredients = "Ingredients"
    static let ingredientsCombine = "· all of these"
    static let ingredientsSpoken = "Ingredients, all of these"
    static let searchPrompt = "Search ingredients"
    static let listSearchPrompt = "Search recipes"
    static func liquor(_ name: String) -> String { "\(name), liquor" }
    static func ingredient(_ name: String) -> String { "\(name), ingredient" }
    static let noIngredientsHeading = "No matches"
    static let noIngredientsBody = "No ingredients match the current search."

    static func show(_ count: Int) -> String {
      count == 1 ? "Show 1 drink" : "Show \(count) drinks"
    }
  }
}
