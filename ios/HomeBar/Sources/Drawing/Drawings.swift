import Foundation
import SwiftUI

/// What `drawings.json` holds (DRW-001 to DRW-005): every glass, or none and the `failure`.
struct Drawings: Sendable {
  /// Why the file could not be read, in the words the log uses (DRW-009).
  enum Failure: String, Error {
    case notFound = "not found"
    case notJSON = "not JSON"
    case unknownVersion = "unknown version"
    case badContents = "bad contents"
  }

  let failure: Failure?
  private let glasses: [Glass: [DrawingElement]]

  /// The process's one read of the app's own file, made by whoever asks first.
  static let shared = Drawings.reading {
    guard let url = Bundle.main.url(forResource: "drawings", withExtension: "json") else {
      throw Failure.notFound
    }
    return try Data(contentsOf: url)
  }

  /// The glass's shapes in the order to draw them. Empty when the file could not be read.
  func shape(of glass: Glass) -> [DrawingElement] { glasses[glass] ?? [] }

  /// One fault anywhere makes the whole file unreadable (DRW-009).
  static func reading(_ load: () throws -> Data) -> Drawings {
    guard let data = try? load() else { return Drawings(failure: .notFound, glasses: [:]) }
    do {
      return Drawings(failure: nil, glasses: try decode(data))
    } catch {
      return Drawings(failure: error, glasses: [:])
    }
  }

  private static func decode(_ data: Data) throws(Failure) -> [Glass: [DrawingElement]] {
    guard let root = try? JSONSerialization.jsonObject(with: data, options: .fragmentsAllowed) else {
      throw .notJSON
    }
    guard root is [String: Any] else { throw .badContents }
    let decoder = JSONDecoder()
    guard let header = try? decoder.decode(Header.self, from: data), header.drawingsVersion == 1 else {
      throw .unknownVersion
    }
    guard let file = try? decoder.decode(File.self, from: data) else { throw .badContents }
    // Exactly the glasses a look can name (CAT-062).
    guard Set(file.glasses.keys) == Set(Glass.allCases.map(\.rawValue)) else { throw .badContents }
    var glasses: [Glass: [DrawingElement]] = [:]
    for glass in Glass.allCases {
      guard let shapes = file.glasses[glass.rawValue]?.shapes, !shapes.isEmpty else { throw .badContents }
      glasses[glass] = shapes.map(\.element)
    }
    return glasses
  }
}

private struct Header: Decodable {
  let drawingsVersion: Int
}

private struct File: Decodable {
  struct Entry: Decodable {
    let shapes: [ShapeEntry]
  }

  let glasses: [String: Entry]
}

/// One shape of the file (DRW-003), painted by its role (DRW-004).
private struct ShapeEntry: Decodable {
  let element: DrawingElement

  private enum Key: String, CodingKey {
    case path, rect, circle, paint, corner, turn, about, stroke, round
  }

  private static let roles: [String: DrawingElement.Paint] = [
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

    guard let paint = Self.roles[try values.decode(String.self, forKey: .paint)] else {
      throw Drawings.Failure.badContents
    }

    var element: DrawingElement
    switch [Key.path, .rect, .circle].filter(values.contains) {
    case [.path]:
      guard let path = SVGPath.read(try values.decode(String.self, forKey: .path)) else {
        throw Drawings.Failure.badContents
      }
      element = DrawingElement(path: path, paint: paint)
    case [.rect]:
      let box = try numbers(.rect, 4)
      let about = values.contains(.about)
        ? try numbers(.about, 2)
        : [box[0] + box[2] / 2, box[1] + box[3] / 2]
      element = .rect(
        box[0], box[1], box[2], box[3], paint,
        corner: try value(CGFloat.self, .corner) ?? 0,
        turn: try value(CGFloat.self, .turn) ?? 0,
        about: CGPoint(x: about[0], y: about[1])
      )
    case [.circle]:
      let circle = try numbers(.circle, 3)
      element = .circle(circle[0], circle[1], radius: circle[2], paint)
    default:
      throw Drawings.Failure.badContents
    }
    element.strokeWidth = try value(CGFloat.self, .stroke)
    element.roundCaps = try value(Bool.self, .round) ?? false
    self.element = element
  }
}
