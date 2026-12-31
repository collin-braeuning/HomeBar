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
    guard let header = try? decoder.decode(Header.self, from: data), header.drawingsVersion == 2 else {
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
    let places: [String: [CGFloat]]
    /// The garnish shapes worked out for this glass (DRW-008).
    let sized: [String: [ShapeEntry]]
    let behind: [String]
  }

  let colors: [String: ColorEntry]
  let glasses: [String: GlassEntry]
  let shapes: [String: [ShapeEntry]]
  let garnishes: [String: [PieceEntry]]

  /// Every glass a look can name (CAT-062), with every garnish painted and ready to place on it.
  func drawings() throws(Drawings.Failure) -> [Glass: GlassDrawing] {
    guard Set(glasses.keys) == Set(Glass.allCases.map(\.rawValue)),
      Set(garnishes.keys) == Set(Garnish.allCases.map(\.rawValue)),
      shapes.values.allSatisfy({ !$0.isEmpty }), garnishes.values.allSatisfy({ !$0.isEmpty })
    else { throw .badContents }
    let colors = self.colors.mapValues(\.color)
    var drawings: [Glass: GlassDrawing] = [:]
    for (name, entry) in glasses {
      guard let glass = Glass(rawValue: name) else { throw .badContents }
      drawings[glass] = try drawing(of: entry, colors: colors)
    }
    return drawings
  }

  private func drawing(of glass: GlassEntry, colors: [String: Color]) throws(Drawings.Failure) -> GlassDrawing {
    guard !glass.shapes.isEmpty, glass.sized.values.allSatisfy({ !$0.isEmpty }),
      glass.places.values.allSatisfy({ $0.count == 2 })
    else { throw .badContents }
    var placed: [Garnish: [GlassDrawing.Piece]] = [:]
    for (name, pieces) in garnishes {
      guard let garnish = Garnish(rawValue: name) else { throw .badContents }
      placed[garnish] = try self.pieces(pieces, on: glass, colors: colors)
    }
    var behind: Set<Garnish> = []
    for name in glass.behind {
      guard let garnish = Garnish(rawValue: name) else { throw .badContents }
      behind.insert(garnish)
    }
    return GlassDrawing(
      shapes: try painted(glass.shapes, colors), ice: try ice(glass.ice, colors: colors), rim: glass.rim,
      garnishes: placed, behind: behind
    )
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

  private func pieces(
    _ entries: [PieceEntry], on glass: GlassEntry, colors: [String: Color]
  ) throws(Drawings.Failure) -> [GlassDrawing.Piece] {
    var pieces: [GlassDrawing.Piece] = []
    for entry in entries {
      // A shape is the same on every glass or worked out for each, never both.
      let found = [shapes[entry.shape], glass.sized[entry.shape]].compactMap(\.self)
      guard found.count == 1, let place = glass.places[entry.placeName] else { throw .badContents }
      var named = colors
      for (part, name) in entry.colors {
        guard let color = colors[name] else { throw .badContents }
        named[part] = color
      }
      pieces.append(
        GlassDrawing.Piece(
          elements: try painted(found[0], named), place: CGPoint(x: place[0], y: place[1])
        )
      )
    }
    return pieces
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

/// A piece of a garnish: the shape it uses, the place it takes, and the colors it gives the shape.
private struct PieceEntry: Decodable {
  let shape: String
  let placeName: String
  let colors: [String: String]

  private enum Key: String, CodingKey {
    case shape, colors
    case placeName = "at"
  }

  init(from decoder: any Decoder) throws {
    let values = try decoder.container(keyedBy: Key.self)
    shape = try values.decode(String.self, forKey: .shape)
    placeName = try values.decode(String.self, forKey: .placeName)
    // Absent means none; null is a fault.
    colors = values.contains(.colors) ? try values.decode([String: String].self, forKey: .colors) : [:]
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
