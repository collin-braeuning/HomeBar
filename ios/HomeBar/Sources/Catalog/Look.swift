import Foundation

/// What a recipe says about how its drink is drawn (CAT-061).
struct Look: Equatable, Sendable {
  var glass: Glass
  /// Up to three, in the list's order (CAT-070).
  var garnish: [Garnish]
  /// The drink's color as `0xRRGGBB`; each app works the shades out from it.
  var color: UInt32
  var ice: Ice

  /// `ice` left out means the glass's own (CAT-069).
  init(glass: Glass, garnish: [Garnish], color: UInt32, ice: Ice? = nil) {
    self.glass = glass
    self.garnish = garnish
    self.color = color
    self.ice = ice ?? glass.ownIce
  }

  /// What a recipe with no `look` shows (CAT-064).
  static let `default` = Look(glass: .cocktail, garnish: [], color: 0xABABB0)
}

/// The glasses a drink can be drawn in (CAT-062). Raw values are the wire names.
enum Glass: String, CaseIterable, Sendable {
  case cocktail, martini, rocks, highball, flute, wine, goblet, mug, julep, hurricane, tiki
}

/// The ice a drink is drawn with (CAT-069). Raw values are the wire names.
enum Ice: String, CaseIterable, Sendable {
  case none, cubes, large, crushed
}

extension Glass {
  /// What a look that doesn't say its ice shows (CAT-069).
  var ownIce: Ice {
    switch self {
    case .rocks, .highball, .mug: .cubes
    case .julep: .crushed
    case .cocktail, .martini, .flute, .wine, .goblet, .hurricane, .tiki: .none
    }
  }
}

/// The shapes a garnish can have: the ones that show from the side of a glass (CAT-062). Raw values
/// are the wire names.
enum GarnishShape: String, CaseIterable, Sendable {
  case peel, slice, cherry, pineapple, berry, mint, celery
  case saltRim = "salt-rim"
  case sugarRim = "sugar-rim"
  case passionFruit = "passion-fruit"

  var takesFruit: Bool { self == .peel || self == .slice }
}

/// The fruits a peel or a slice can be of (CAT-062). The drawings file has each one's colors.
enum Fruit: String, CaseIterable, Sendable {
  case lemon, lime, orange, grapefruit
}

/// One garnish of a look: a shape, with a fruit where the shape takes one and none where it doesn't.
struct Garnish: Hashable, Sendable {
  var shape: GarnishShape
  var fruit: Fruit?

  init(_ shape: GarnishShape, _ fruit: Fruit? = nil) {
    self.shape = shape
    self.fruit = fruit
  }

  static func peel(_ fruit: Fruit) -> Garnish { Garnish(.peel, fruit) }
  static func slice(_ fruit: Fruit) -> Garnish { Garnish(.slice, fruit) }

  /// Every garnish a look can name: each shape, once for each fruit where it takes one.
  static let all: [Garnish] = GarnishShape.allCases.flatMap { shape in
    shape.takesFruit ? Fruit.allCases.map { Garnish(shape, $0) } : [Garnish(shape)]
  }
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
    // Absent means the glass's own; present, even as null, it must be listed (CAT-069).
    let ice = (look["ice"] as? String).flatMap(Ice.init(rawValue:))
    let badIce = look["ice"] != nil && ice == nil
    if badIce {
      failures.append(Failure(field: "look.ice", reason: "must be one of the listed kinds of ice"))
    }
    // Absent means none; present, even as null, it must be a list.
    let found = failures.count
    let garnish = look["garnish"].map { decodeGarnishes($0, failures: &failures) } ?? []
    let badGarnish = failures.count > found
    let color = (look["color"] as? String).flatMap(rgb)
    if color == nil {
      failures.append(Failure(field: "look.color", reason: "must be # and six hex digits"))
    }
    guard let glass, let color, !badGarnish, !badIce else { return nil }
    return Look(glass: glass, garnish: garnish, color: color, ice: ice)
  }

  /// A look's list of garnishes (CAT-063, CAT-070). Every bad item is reported, and the ones with a
  /// fault are left out, which only matters to the recipe that is skipped for them.
  private static func decodeGarnishes(_ value: Any, failures: inout [Failure]) -> [Garnish] {
    guard let items = value as? [Any], items.count <= 3 else {
      failures.append(Failure(field: "look.garnish", reason: "must be a list of up to 3"))
      return []
    }
    var found: [Garnish] = []
    for (index, item) in items.enumerated() {
      let path = "look.garnish[\(index)]"
      guard let garnish = decodeGarnish(item, path: path, failures: &failures) else { continue }
      let isRim = { (garnish: Garnish) in garnish.shape == .saltRim || garnish.shape == .sugarRim }
      if found.contains(garnish) {
        failures.append(Failure(field: path, reason: "the same as an earlier one"))
      } else if isRim(garnish) && found.contains(where: isRim) {
        failures.append(Failure(field: path, reason: "a second rim"))
      } else {
        found.append(garnish)
      }
    }
    return found
  }

  private static func decodeGarnish(_ value: Any, path: String, failures: inout [Failure]) -> Garnish? {
    guard let item = value as? [String: Any] else {
      failures.append(Failure(field: path, reason: "must be an object"))
      return nil
    }
    guard let shape = (item["shape"] as? String).flatMap(GarnishShape.init(rawValue:)) else {
      failures.append(Failure(field: "\(path).shape", reason: "must be one of the listed garnishes"))
      return nil
    }
    let fruit = (item["fruit"] as? String).flatMap(Fruit.init(rawValue:))
    guard shape.takesFruit ? fruit != nil : item["fruit"] == nil else {
      let reason = shape.takesFruit ? "must be one of the listed fruits" : "a \(shape.rawValue) has no fruit"
      failures.append(Failure(field: "\(path).fruit", reason: reason))
      return nil
    }
    return Garnish(shape, fruit)
  }

  /// `#` and six hex digits as `0xRRGGBB` (CAT-061, CAT-071), and `nil` for anything else.
  static func rgb(_ string: String) -> UInt32? {
    // By Unicode scalar, so the ASCII class means the same here as on Android.
    let pattern = #/#[0-9A-Fa-f]{6}/#.matchingSemantics(.unicodeScalar)
    guard string.wholeMatch(of: pattern) != nil else { return nil }
    return UInt32(string.dropFirst(), radix: 16)
  }
}
