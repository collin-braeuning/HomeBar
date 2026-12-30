import SwiftUI

/// Reads the path data the drawings are written in, so that a shape is the design's own string.
/// It knows the commands those strings use (M, L, H, V, C, S, A and Z, in either case) and circular
/// arcs only.
enum SVGPath {
  /// The numbers each command takes, as Android's reader and `make verify-drawings` have them.
  private static let commands: [Character: Int] = [
    "M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "S": 4, "A": 7, "Z": 0
  ]

  /// Path data from `drawings.json`, or `nil` if it is not a path both apps can read (DRW-003).
  static func read(_ data: String) -> Path? {
    let token = #/[A-Za-z]|-?(?:[0-9]*\.[0-9]+|[0-9]+)/#
    guard data.replacing(token, with: "").allSatisfy({ $0 == " " || $0 == "," }) else { return nil }
    let tokens = data.matches(of: token).map(\.output)
    guard tokens.first?.uppercased() == "M" else { return nil }
    var index = 0
    while index < tokens.count {
      guard let takes = commands[Character(tokens[index].uppercased())] else { return nil }
      let numbers = tokens[(index + 1)...].prefix { $0.first?.isLetter == false }.map { Double($0) }
      guard takes == 0 ? numbers.isEmpty : !numbers.isEmpty && numbers.count.isMultiple(of: takes) else {
        return nil
      }
      // An arc is part of a circle: its two radii are the same.
      if takes == 7 {
        for arc in stride(from: 0, to: numbers.count, by: takes) where numbers[arc] != numbers[arc + 1] {
          return nil
        }
      }
      index += numbers.count + 1
    }
    return make(data)
  }

  static func make(_ data: String) -> Path {
    var reader = Reader(data)
    var path = Path()
    var command: Character = "M"
    var current = CGPoint.zero
    var start = CGPoint.zero
    // The last cubic's second control point, which `S` reflects.
    var control: CGPoint?

    while !reader.isAtEnd {
      if let next = reader.command() { command = next }
      let origin = command.isLowercase ? current : .zero
      func point() -> CGPoint {
        CGPoint(x: origin.x + reader.number(), y: origin.y + reader.number())
      }
      var second: CGPoint?
      switch Character(command.uppercased()) {
      case "M":
        current = point()
        start = current
        path.move(to: current)
        // Further pairs after a move are lines.
        command = command.isLowercase ? "l" : "L"
      case "L", "H", "V":
        switch Character(command.uppercased()) {
        case "H": current.x = origin.x + reader.number()
        case "V": current.y = origin.y + reader.number()
        default: current = point()
        }
        path.addLine(to: current)
      case "C", "S":
        let first = command.uppercased() == "C" ? point() : reflected(control, in: current)
        let other = point()
        let end = point()
        path.addCurve(to: end, control1: first, control2: other)
        second = other
        current = end
      case "A":
        let arc = Arc(reader: &reader)
        let end = point()
        arc.add(to: &path, from: current, end: end)
        current = end
      default:
        path.closeSubpath()
        current = start
      }
      control = second
    }
    return path
  }

  /// The first control point of an `S` curve, which mirrors the last curve's second one.
  private static func reflected(_ control: CGPoint?, in current: CGPoint) -> CGPoint {
    let last = control ?? current
    return CGPoint(x: 2 * current.x - last.x, y: 2 * current.y - last.y)
  }

  /// The arc of a circle from one point to another, as the SVG specification picks it.
  private struct Arc {
    let radius: CGFloat
    let large: Bool
    let sweep: Bool

    /// Reads what comes before the arc's end point. The second radius and the rotation are those of
    /// an ellipse, which no shape has.
    init(reader: inout Reader) {
      radius = reader.number()
      _ = reader.number()
      _ = reader.number()
      large = reader.number() != 0
      sweep = reader.number() != 0
    }

    func add(to path: inout Path, from: CGPoint, end: CGPoint) {
      let half = CGPoint(x: (end.x - from.x) / 2, y: (end.y - from.y) / 2)
      let distance = hypot(half.x, half.y)
      guard distance > 0 else { return }
      // A radius too small to span the chord is enlarged until it does.
      let span = max(radius, distance)
      let height = (span * span - distance * distance).squareRoot() * (large == sweep ? -1 : 1)
      let center = CGPoint(
        x: from.x + half.x - height * half.y / distance,
        y: from.y + half.y + height * half.x / distance
      )
      path.addArc(
        center: center, radius: span,
        startAngle: .radians(atan2(from.y - center.y, from.x - center.x)),
        endAngle: .radians(atan2(end.y - center.y, end.x - center.x)),
        // SwiftUI's flag is for a y axis that points up, so it reads the other way round here.
        clockwise: !sweep
      )
    }
  }

  private struct Reader {
    private var tokens: [Substring]
    private var index = 0

    init(_ data: String) {
      tokens = data.matches(of: #/[A-Za-z]|-?(?:\d*\.\d+|\d+)/#).map(\.output)
    }

    var isAtEnd: Bool { index >= tokens.count }

    mutating func command() -> Character? {
      guard !isAtEnd, let first = tokens[index].first, first.isLetter else { return nil }
      index += 1
      return first
    }

    mutating func number() -> CGFloat {
      guard !isAtEnd else { return 0 }
      defer { index += 1 }
      return CGFloat(Double(tokens[index]) ?? 0)
    }
  }
}
