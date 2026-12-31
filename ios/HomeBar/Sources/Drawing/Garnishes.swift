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
  /// One garnish of a list at its place, and its side of the glass.
  struct Piece: Sendable {
    let garnish: Garnish
    let place: Place
    let behind: Bool
  }

  /// The garnishes in front, from back to front by shape, whatever the list's order: the larger go
  /// behind the smaller, so that none hides another whole (DRW-011).
  private static let frontOrder: [GarnishShape] = [.saltRim, .sugarRim, .mint, .celery, .peel, .berry, .cherry]

  /// Each garnish at its place and on its side, in the order to draw them (DRW-011). What goes at the
  /// edge is behind the glass, the last in the list first, so that each slice is behind the one before
  /// it. So is celery on a glass that can't be seen through, over them. The rest are in front.
  func pieces(_ garnishes: [Garnish]) -> [Piece] {
    var (edge, celery, front) = ([Piece](), [Piece](), [(rank: Int, piece: Piece)]())
    for (garnish, place) in Place.places(garnishes, rules: rules) {
      if case .edge = place {
        edge.insert(Piece(garnish: garnish, place: place, behind: true), at: 0)
      } else if garnish.shape == .celery && !seeThrough {
        celery.append(Piece(garnish: garnish, place: place, behind: true))
      } else {
        let rank = Self.frontOrder.firstIndex(of: garnish.shape) ?? 0
        front.append((rank, Piece(garnish: garnish, place: place, behind: false)))
      }
    }
    // By the list's order within a shape, as two peels keep it.
    let sorted = front.enumerated().sorted { ($0.element.rank, $0.offset) < ($1.element.rank, $1.offset) }
    return edge + celery + sorted.map(\.element.piece)
  }

  /// The garnishes, each moved to its place on this glass (DRW-006): what to draw behind the glass
  /// and what in front of it.
  func placed(_ garnishes: [Garnish]) -> (behind: [DrawingElement], front: [DrawingElement]) {
    var (behind, front) = ([DrawingElement](), [DrawingElement]())
    for piece in pieces(garnishes) {
      guard let target = point(piece.garnish.shape, piece.place) else { continue }
      let moved = (elements[piece.garnish] ?? []).map { $0.moved(to: target) }
      if piece.behind { behind += moved } else { front += moved }
    }
    return (behind, front)
  }
}

extension DrawingElement {
  fileprivate func moved(to place: CGPoint) -> DrawingElement {
    var element = self
    element.path = path.applying(CGAffineTransform(translationX: place.x, y: place.y))
    return element
  }
}
