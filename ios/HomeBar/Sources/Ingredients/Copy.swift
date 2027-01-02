/// Every user-facing string of the ingredient screens, declared once. Verbatim from the Copy
/// section of specs/areas/pantry.md (the destinations: app-shell.md; the source label:
/// recipes.md); `scripts/verify-copy.py` checks this file against them. Change a string there first.
enum Copy {
  enum Destination {
    static let recipes = "Recipes"
    static let ingredients = "Ingredients"
    static let settings = "Settings"
  }

  /// From specs/areas/app-shell.md.
  enum Settings {
    // One literal, so that `verify-copy` can find it.
    // swiftlint:disable:next line_length
    static let whatIsSent = "When HomeBar crashes or something goes wrong, it sends a report so it can be fixed. Your ingredients and favorites are never in it."
    static let privacyPolicy = "Privacy policy"

    static func version(_ version: String) -> String { "Version \(version)" }
  }

  enum EmptyCatalog {
    static let heading = "No ingredients yet"
    static let body =
      "The ingredient list is empty. Ingredients will appear here once the catalog includes some."
    static let announcement = "No ingredients yet. The ingredient list is empty."
  }

  enum Unreadable {
    static let heading = "Couldn't load ingredients"
    static let body =
      "Something went wrong reading the ingredient catalog. Try closing and reopening the app."
    static let announcement =
      "Error. Couldn't load ingredients. Something went wrong reading the catalog."
  }

  enum NoMatches {
    static let heading = "No matches"
    static let body = "No ingredients match the current search and filters. Try clearing one."
    static let announcement = "No matches. No ingredients match the current search and filters."
  }

  enum EmptyPantry {
    static let heading = "Your bar is empty"
    static let body = "Mark ingredients you own and they'll appear here."
    static let announcement = "Your bar is empty. Mark ingredients you own and they'll appear here."
  }

  enum Controls {
    static let searchPrompt = "Search ingredients"
    static let categories = "Filter by category"
    static let ownedOnly = "Owned only"
    static let clearFilters = "Clear filters"
  }

  enum RowAction {
    static let markOwned = "Mark as owned"
    static let markNotOwned = "Mark as not owned"
  }

  /// The recipe pane with nothing selected (two panes only).
  enum Prompt {
    static let heading = "Choose a drink"
    static let body = "Pick a recipe from the list to see how to make it."
    static let announcement = "Choose a drink. Pick a recipe from the list to see how to make it."
  }

  /// The label of recipe detail's source line (REC-056), from the Copy section of
  /// specs/areas/recipes.md.
  enum Source {
    static let label = "Source"
  }

  /// `Showing <n> of <total> ingredients`, made whenever a criterion is active (PAN-031, PAN-033).
  static func narrowing(visible: Int, total: Int) -> String {
    "Showing \(visible) of \(total) ingredients"
  }

  /// The one mapping from a nothing-visible state to its copy (PAN-016, PAN-017). The view reads
  /// this and the tests assert it, so neither can serve one message where the other belongs.
  static func nothingVisible(
    _ emptiness: IngredientsFeature.State.Emptiness
  ) -> NothingVisibleMessage {
    switch emptiness {
    case .barIsEmpty:
      NothingVisibleMessage(
        heading: EmptyPantry.heading, body: EmptyPantry.body, announcement: EmptyPantry.announcement
      )
    case .noMatches:
      NothingVisibleMessage(
        heading: NoMatches.heading, body: NoMatches.body, announcement: NoMatches.announcement
      )
    }
  }
}

struct NothingVisibleMessage: Equatable {
  let heading: String
  let body: String
  let announcement: String
}
