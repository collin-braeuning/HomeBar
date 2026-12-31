import Foundation
import SwiftUI

/// What `drawings.json` holds (DRW-001 to DRW-008): every glass, or none and the `failure`.
struct Drawings: Sendable {
  /// Why the file could not be read, in the words the log uses (DRW-009).
  enum Failure: String, Error {
    case notFound = "not found"
    case notJSON = "not JSON"
    case unknownVersion = "unknown version"
    case badContents = "bad contents"
  }

  let failure: Failure?
  private let glasses: [Glass: GlassDrawing]

  /// The process's one read of the app's own file, made by whoever asks first.
  static let shared = Drawings.reading {
    guard let url = Bundle.main.url(forResource: "drawings", withExtension: "json") else {
      throw Failure.notFound
    }
    return try Data(contentsOf: url)
  }

  /// The glass and where each garnish goes on it. `nil` when the file could not be read.
  func glass(_ glass: Glass) -> GlassDrawing? { glasses[glass] }

  /// The glass's shapes in the order to draw them. Empty when the file could not be read.
  func shape(of glass: Glass) -> [DrawingElement] { glasses[glass]?.shapes ?? [] }

  /// One fault anywhere makes the whole file unreadable (DRW-009).
  static func reading(_ load: () throws -> Data) -> Drawings {
    guard let data = try? load() else { return Drawings(failure: .notFound, glasses: [:]) }
    do {
      return Drawings(failure: nil, glasses: try decode(data))
    } catch {
      return Drawings(failure: error, glasses: [:])
    }
  }

  private static func decode(_ data: Data) throws(Failure) -> [Glass: GlassDrawing] {
    guard let root = try? JSONSerialization.jsonObject(with: data, options: .fragmentsAllowed) else {
      throw .notJSON
    }
    guard root is [String: Any] else { throw .badContents }
    let decoder = JSONDecoder()
    guard let header = try? decoder.decode(Header.self, from: data), header.drawingsVersion == 3 else {
      throw .unknownVersion
    }
    guard let file = try? decoder.decode(File.self, from: data) else { throw .badContents }
    return try file.drawings()
  }
}

private struct Header: Decodable {
  let drawingsVersion: Int
}

private struct File: Decodable {
  struct IceEntry: Decodable {
    let above: [ShapeEntry]
    let inside: [ShapeEntry]
  }

  struct GlassEntry: Decodable {
    let shapes: [ShapeEntry]
    let ice: [String: IceEntry]
    let rim: GlassDrawing.Rim
    let places: [String: PlaceEntry]
    /// The garnish shapes worked out for this glass (DRW-008).
    let sized: [String: [ShapeEntry]]
    let behind: [String]
  }

  let colors: [String: ColorEntry]
  let fruits: [String: [String: ColorEntry]]
  let glasses: [String: GlassEntry]
  let shapes: [String: [ShapeEntry]]
  let garnishes: [String: RuleEntry]

  /// The names a fruit's colors go by in a peel's and a slice's shapes (DRW-004).
  private static let fruitParts: Set = ["peel", "rind", "flesh"]

  /// Every glass a look can name (CAT-062), with every garnish painted and ready to place on it.
  func drawings() throws(Drawings.Failure) -> [Glass: GlassDrawing] {
    guard Set(glasses.keys) == Set(Glass.allCases.map(\.rawValue)),
      Set(garnishes.keys) == Set(GarnishShape.allCases.map(\.rawValue)),
      Set(fruits.keys) == Set(Fruit.allCases.map(\.rawValue)),
      fruits.values.allSatisfy({ Set($0.keys) == Self.fruitParts }),
      shapes.values.allSatisfy({ !$0.isEmpty })
    else { throw .badContents }
    var rules: [GarnishShape: PlaceRule] = [:]
    for (name, entry) in garnishes {
      guard let shape = GarnishShape(rawValue: name) else { throw .badContents }
      rules[shape] = entry.rule
    }
    let colors = self.colors.mapValues(\.color)
    var drawings: [Glass: GlassDrawing] = [:]
    for (name, entry) in glasses {
      guard let glass = Glass(rawValue: name) else { throw .badContents }
      drawings[glass] = try drawing(of: entry, rules: rules, colors: colors)
    }
    return drawings
  }

  private func drawing(
    of glass: GlassEntry, rules: [GarnishShape: PlaceRule], colors: [String: Color]
  ) throws(Drawings.Failure) -> GlassDrawing {
    guard !glass.shapes.isEmpty, glass.sized.values.allSatisfy({ !$0.isEmpty }) else { throw .badContents }
    let places = try places(glass.places, rules: rules)
    var behind: Set<GarnishShape> = []
    for name in glass.behind {
      guard let shape = GarnishShape(rawValue: name) else { throw .badContents }
      behind.insert(shape)
    }
    return GlassDrawing(
      shapes: try painted(glass.shapes, colors), ice: try ice(glass.ice, colors: colors), rim: glass.rim,
      elements: try elements(on: glass, colors: colors), rules: rules, edges: places.edges,
      spots: places.spots, rimPlace: places.rim, behind: behind
    )
  }

  /// Each garnish's shapes in its own colors, around its own point.
  private func elements(
    on glass: GlassEntry, colors: [String: Color]
  ) throws(Drawings.Failure) -> [Garnish: [DrawingElement]] {
    var elements: [Garnish: [DrawingElement]] = [:]
    for garnish in Garnish.all {
      let name = garnish.shape.rawValue
      // A shape is the same on every glass or worked out for each, never both.
      let found = [shapes[name], glass.sized[name]].compactMap(\.self)
      guard found.count == 1 else { throw .badContents }
      let own = garnish.fruit.flatMap { fruits[$0.rawValue] }?.mapValues(\.color) ?? [:]
      elements[garnish] = try painted(found[0], colors.merging(own) { $1 })
    }
    return elements
  }

  private struct Places {
    var edges: [GarnishShape: [CGPoint]] = [:]
    var spots: [GarnishShape: [Spot: CGPoint]] = [:]
    var rim = CGPoint.zero
  }

  /// A point for each place a shape tries, three for each shape at the edge, and the rim's (DRW-006).
  private func places(
    _ entries: [String: PlaceEntry], rules: [GarnishShape: PlaceRule]
  ) throws(Drawings.Failure) -> Places {
    let placed = GarnishShape.allCases.filter { rules[$0] != .onRim }
    guard Set(entries.keys) == Set(placed.map(\.rawValue) + ["rim"]), case .point(let rim) = entries["rim"]
    else { throw .badContents }
    var places = Places(rim: try point(rim))
    for shape in placed {
      switch (rules[shape], entries[shape.rawValue]) {
      case (.atEdge, .points(let points)) where points.count == Place.edgePoints:
        var edge: [CGPoint] = []
        for numbers in points { edge.append(try point(numbers)) }
        places.edges[shape] = edge
      case (.tries(let tries), .spots(let entries)) where Set(entries.keys) == Set(tries.map(\.rawValue)):
        var spots: [Spot: CGPoint] = [:]
        for spot in tries {
          spots[spot] = try point(entries[spot.rawValue] ?? [])
        }
        places.spots[shape] = spots
      default:
        throw .badContents
      }
    }
    return places
  }

  private func point(_ numbers: [CGFloat]) throws(Drawings.Failure) -> CGPoint {
    guard numbers.count == 2 else { throw .badContents }
    return CGPoint(x: numbers[0], y: numbers[1])
  }

  /// Every kind of ice but none, which draws nothing. A kind draws something behind the glass or in it.
  private func ice(
    _ entries: [String: IceEntry], colors: [String: Color]
  ) throws(Drawings.Failure) -> [Ice: GlassDrawing.IcePieces] {
    guard Set(entries.keys) == Set(Ice.allCases.filter { $0 != .none }.map(\.rawValue)) else {
      throw .badContents
    }
    var ice: [Ice: GlassDrawing.IcePieces] = [:]
    for (name, entry) in entries {
      guard let kind = Ice(rawValue: name), !entry.above.isEmpty || !entry.inside.isEmpty else {
        throw .badContents
      }
      ice[kind] = GlassDrawing.IcePieces(
        above: try painted(entry.above, colors), inside: try painted(entry.inside, colors)
      )
    }
    return ice
  }

  /// Each shape painted by its role, or in one of `colors` (DRW-004).
  private func painted(
    _ shapes: [ShapeEntry], _ colors: [String: Color]
  ) throws(Drawings.Failure) -> [DrawingElement] {
    var elements: [DrawingElement] = []
    for shape in shapes {
      let color = colors[shape.paint].map { DrawingElement.Paint.fixed($0) }
      guard let paint = ShapeEntry.roles[shape.paint] ?? color else { throw .badContents }
      var element = shape.element
      element.paint = paint
      elements.append(element)
    }
    return elements
  }
}

/// A garnish goes `at` the edge or the rim, or `tries` places along the rim (DRW-006).
private struct RuleEntry: Decodable {
  let rule: PlaceRule

  private struct Key: CodingKey {
    let stringValue: String
    var intValue: Int? { nil }
    init(stringValue: String) { self.stringValue = stringValue }
    init?(intValue: Int) { nil }
  }

  init(from decoder: any Decoder) throws {
    let values = try decoder.container(keyedBy: Key.self)
    guard values.allKeys.count == 1, let key = values.allKeys.first else { throw Drawings.Failure.badContents }
    switch key.stringValue {
    case "at":
      switch try values.decode(String.self, forKey: key) {
      case "edge": rule = .atEdge
      case "rim": rule = .onRim
      default: throw Drawings.Failure.badContents
      }
    case "tries":
      let spots = try values.decode([Spot].self, forKey: key)
      guard !spots.isEmpty, Set(spots).count == spots.count else { throw Drawings.Failure.badContents }
      rule = .tries(spots)
    default:
      throw Drawings.Failure.badContents
    }
  }
}

/// What a glass says for one shape, or for the rim: a point, the edge's points or a point to a spot.
private enum PlaceEntry: Decodable {
  case point([CGFloat])
  case points([[CGFloat]])
  case spots([String: [CGFloat]])

  init(from decoder: any Decoder) throws {
    let value = try decoder.singleValueContainer()
    if let point = try? value.decode([CGFloat].self) {
      self = .point(point)
    } else if let points = try? value.decode([[CGFloat]].self) {
      self = .points(points)
    } else {
      self = .spots(try value.decode([String: [CGFloat]].self))
    }
  }
}

/// One color, or one for light and one for dark.
private struct ColorEntry: Decodable {
  let color: Color

  private enum Key: String, CodingKey {
    case light, dark
  }

  init(from decoder: any Decoder) throws {
    if let both = try? decoder.container(keyedBy: Key.self) {
      color = Color(
        light: try Self.rgb(both.decode(String.self, forKey: .light)),
        dark: try Self.rgb(both.decode(String.self, forKey: .dark))
      )
    } else {
      let one = try Self.rgb(decoder.singleValueContainer().decode(String.self))
      color = Color(light: one, dark: one)
    }
  }

  private static func rgb(_ string: String) throws -> UInt32 {
    // By Unicode scalar, so the ASCII class means the same here as on Android.
    let pattern = #/#[0-9A-Fa-f]{6}/#.matchingSemantics(.unicodeScalar)
    guard string.wholeMatch(of: pattern) != nil, let rgb = UInt32(string.dropFirst(), radix: 16) else {
      throw Drawings.Failure.badContents
    }
    return rgb
  }
}

/// One shape of the file (DRW-003) and the name of its paint. The element is painted once a garnish's
/// colors are known, and is glass until then.
private struct ShapeEntry: Decodable {
  let element: DrawingElement
  let paint: String

  private enum Key: String, CodingKey {
    case path, rect, circle, paint, corner, turn, about, stroke, round
  }

  static let roles: [String: DrawingElement.Paint] = [
    "glass": .glass, "liquid": .liquid, "ice": .ice, "stem": .stem
  ]

  init(from decoder: any Decoder) throws {
    let values = try decoder.container(keyedBy: Key.self)
    /// `nil` when the key is absent; a value of another kind, even null, is a fault.
    func value<Value: Decodable>(_ type: Value.Type, _ key: Key) throws -> Value? {
      values.contains(key) ? try values.decode(type, forKey: key) : nil
    }
    func numbers(_ key: Key, _ count: Int) throws -> [CGFloat] {
      let numbers = try values.decode([CGFloat].self, forKey: key)
      guard numbers.count == count else { throw Drawings.Failure.badContents }
      return numbers
    }

    paint = try values.decode(String.self, forKey: .paint)

    var element: DrawingElement
    switch [Key.path, .rect, .circle].filter(values.contains) {
    case [.path]:
      guard let path = SVGPath.read(try values.decode(String.self, forKey: .path)) else {
        throw Drawings.Failure.badContents
      }
      element = DrawingElement(path: path, paint: .glass)
    case [.rect]:
      let box = try numbers(.rect, 4)
      let about = values.contains(.about)
        ? try numbers(.about, 2)
        : [box[0] + box[2] / 2, box[1] + box[3] / 2]
      element = .rect(
        box[0], box[1], box[2], box[3], .glass,
        corner: try value(CGFloat.self, .corner) ?? 0,
        turn: try value(CGFloat.self, .turn) ?? 0,
        about: CGPoint(x: about[0], y: about[1])
      )
    case [.circle]:
      let circle = try numbers(.circle, 3)
      element = .circle(circle[0], circle[1], radius: circle[2], .glass)
    default:
      throw Drawings.Failure.badContents
    }
    element.strokeWidth = try value(CGFloat.self, .stroke)
    element.roundCaps = try value(Bool.self, .round) ?? false
    self.element = element
  }
}
