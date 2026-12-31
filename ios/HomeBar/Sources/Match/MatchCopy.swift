import Foundation

/// Every user-facing string of the match tiers, declared once. Verbatim from the Copy section of
/// specs/areas/recipes.md; `scripts/verify-copy.py` checks this file against it. Change a string
/// there first.
extension Copy {
  enum Match {
    static let readyHeader = "Ready to make"
    static let oneAwayHeader = "One ingredient away"
    static let twoAwayHeader = "Two ingredients away"
    static let notYetHeader = "Not yet"

    static func header(for group: MatchGroup) -> String {
      switch group {
      case .ready: readyHeader
      case .oneAway: oneAwayHeader
      case .twoAway: twoAwayHeader
      case .notYet: notYetHeader
      }
    }

    static func needs(_ nearMiss: NearMiss) -> String {
      switch nearMiss {
      case .one(let name): "Needs \(name)"
      case .two(let first, let second): "Needs \(first) and \(second)"
      }
    }

    static let lineOwned = "In your bar"
    static let lineNotOwned = "Not in your bar"
    static func brandSuggested(_ name: String) -> String {
      "\(name) suggested"
    }
    static let optionalLine = "Optional"
    static let optionalLineShown = "(Optional)"

    static let statusReady = "You can make this"
    static let statusOneAway = "You need one more ingredient"
    static let statusTwoAway = "You need two more ingredients"
    static let statusNotYet = "You need three or more ingredients"

    static func status(for group: MatchGroup) -> String {
      switch group {
      case .ready: statusReady
      case .oneAway: statusOneAway
      case .twoAway: statusTwoAway
      case .notYet: statusNotYet
      }
    }

    static let emptyPantryNote =
      "Mark what you own on the Ingredients screen to see what you can make."

    static let pantryUnreadable = "Couldn't read your bar, so drinks aren't grouped right now."
    static let pantryUnreadableAnnouncement =
      "Error. Couldn't read your bar, so drinks aren't grouped right now."
    static let pantryStale = "Couldn't refresh your bar, so these groups may be out of date."
    static let pantryStaleAnnouncement =
      "Error. Couldn't refresh your bar, so these groups may be out of date."

    static let nextBottleHeader = "Worth buying next"
    static func finishes(_ count: Int) -> String {
      count == 1 ? "Finishes 1 drink" : "Finishes \(count) drinks"
    }
  }
}

/// What a near-miss row is missing, by display name. Only one or two missing ingredients are
/// ever named, each by its first choice (REC-019); every other
/// row has no `NearMiss`. `Copy.Match.needs` turns it into words.
enum NearMiss: Equatable, Sendable {
  case one(String)
  case two(String, String)
}

extension MatchOutcome {
  /// The group and result a recipe landed in, if any.
  func group(of recipeId: UUID) -> (group: MatchGroup, result: MatchResult)? {
    for group in MatchGroup.allCases {
      if let result = results(in: group).first(where: { $0.recipeId == recipeId }) {
        return (group, result)
      }
    }
    return nil
  }
}
