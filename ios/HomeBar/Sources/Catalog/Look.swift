import Foundation

/// What a recipe says about how its drink is drawn (CAT-061).
struct Look: Equatable, Sendable {
  var glass: Glass
  var garnish: Garnish?
  /// The drink's color as `0xRRGGBB`; each app works the shades out from it.
  var color: UInt32

  /// What a recipe with no `look` shows (CAT-064).
  static let `default` = Look(glass: .cocktail, garnish: nil, color: 0xABABB0)
}

/// The glasses a drink can be drawn in (CAT-062). Raw values are the wire names.
enum Glass: String, CaseIterable, Sendable {
  case cocktail, martini, rocks, highball, flute, wine, goblet, mug, julep, hurricane, tiki
}

/// The garnishes that show from the side of a glass (CAT-062). Raw values are the wire names.
enum Garnish: String, CaseIterable, Sendable {
  case lemonPeel = "lemon-peel"
  case orangePeel = "orange-peel"
  case lemon, lime, orange, cherry
  case orangeCherry = "orange-cherry"
  case pineapple, berry, mint, celery
  case saltRim = "salt-rim"
  case sugarRim = "sugar-rim"
}

extension CatalogDecoder {
  /// An absent `look` is the default one and no fault (CAT-064). `nil` is returned for a faulty one,
  /// which `failures` then records: one that is not an object alone (CAT-020), otherwise every
  /// bad key inside it (CAT-063). An unknown key is ignored (CAT-004).
  static func decodeLook(_ dict: [String: Any], failures: inout [Failure]) -> Look? {
    guard let value = dict["look"] else { return .default }
    guard let look = value as? [String: Any] else {
      failures.append(Failure(field: "look", reason: "must be an object"))
      return nil
    }
    let glass = (look["glass"] as? String).flatMap(Glass.init(rawValue:))
    if glass == nil {
      failures.append(Failure(field: "look.glass", reason: "must be one of the listed glasses"))
    }
    // Absent means none; present, even as null, it must be listed.
    let garnish = (look["garnish"] as? String).flatMap(Garnish.init(rawValue:))
    let badGarnish = look["garnish"] != nil && garnish == nil
    if badGarnish {
      failures.append(Failure(field: "look.garnish", reason: "must be one of the listed garnishes"))
    }
    let color = (look["color"] as? String).flatMap(rgb)
    if color == nil {
      failures.append(Failure(field: "look.color", reason: "must be # and six hex digits"))
    }
    guard let glass, let color, !badGarnish else { return nil }
    return Look(glass: glass, garnish: garnish, color: color)
  }

  private static func rgb(_ string: String) -> UInt32? {
    // By Unicode scalar, so the ASCII class means the same here as on Android.
    let pattern = #/#[0-9A-Fa-f]{6}/#.matchingSemantics(.unicodeScalar)
    guard string.wholeMatch(of: pattern) != nil else { return nil }
    return UInt32(string.dropFirst(), radix: 16)
  }
}
