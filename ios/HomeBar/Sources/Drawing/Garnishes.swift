import SwiftUI

/// A place along the rim a garnish in front can try (DRW-006).
enum Spot: String, Decodable, Sendable {
  case right, left, middle
}

/// How a garnish shape finds its place, as the file says.
enum PlaceRule: Equatable, Sendable {
  case atEdge, onRim
  case tries([Spot])
}

/// Where one garnish of a list goes.
enum Place: Equatable, Sendable {
  /// The glass's edge point of this number, from 1.
  case edge(Int)
  case spot(Spot)
  /// The middle of the rim, which a salt or sugar rim covers.
  case rim

  /// How many points a glass's edge has: as many as a look has garnishes.
  static let edgePoints = 3

  /// What `garnish-cases.json` calls it (DRW-012).
  var wire: String {
    switch self {
    case .edge(let number): "edge \(number)"
    case .spot(let spot): spot.rawValue
    case .rim: "rim"
    }
  }

  /// Each garnish's place, in list order (DRW-006). The ones at the edge take its points in turn,
  /// and take the right place with them. Each of the others takes the first free place it tries, and
  /// one with none free is left out, which no list a look can have comes to.
  static func places(
    _ garnishes: [Garnish], rules: [GarnishShape: PlaceRule]
  ) -> [(garnish: Garnish, place: Place)] {
    var taken: Set<Spot> = []
    if garnishes.contains(where: { rules[$0.shape] == .atEdge }) { taken.insert(.right) }
    var edge = 0
    return garnishes.compactMap { garnish in
      let place: Place?
      switch rules[garnish.shape] {
      case .atEdge:
        edge += 1
        place = edge <= edgePoints ? .edge(edge) : nil
      case .onRim:
        place = .rim
      case .tries(let spots):
        let free = spots.first { !taken.contains($0) }
        if let free { taken.insert(free) }
        place = free.map(Place.spot)
      case nil:
        place = nil
      }
      return place.map { (garnish, $0) }
    }
  }
}

extension GlassDrawing {
  /// The garnishes, each moved to its place on this glass: what to draw behind the glass and what in
  /// front of it (DRW-007).
  func placed(_ garnishes: [Garnish]) -> (behind: [DrawingElement], front: [DrawingElement]) {
    var (behindGlass, front) = ([DrawingElement](), [DrawingElement]())
    for (garnish, place) in Place.places(garnishes, rules: rules) {
      guard let target = point(garnish.shape, place) else { continue }
      let moved = (elements[garnish] ?? []).map { $0.moved(to: target) }
      if behind.contains(garnish.shape) { behindGlass += moved } else { front += moved }
    }
    return (behindGlass, front)
  }
}

extension DrawingElement {
  fileprivate func moved(to place: CGPoint) -> DrawingElement {
    var element = self
    element.path = path.applying(CGAffineTransform(translationX: place.x, y: place.y))
    return element
  }
}
