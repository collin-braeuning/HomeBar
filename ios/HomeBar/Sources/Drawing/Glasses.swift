import SwiftUI

/// What `drawings.json` holds for one glass (DRW-005), with every garnish painted and ready to place.
struct GlassDrawing: Sendable {
  /// The glass's top edge, which every garnish reaches.
  struct Rim: Equatable, Decodable, Sendable {
    let left: CGFloat
    let right: CGFloat
    let top: CGFloat
  }

  /// One kind of ice on this glass: what is behind the glass, and what is on its drink.
  struct IcePieces: Sendable {
    let above: [DrawingElement]
    let inside: [DrawingElement]
  }

  /// The glass's own shapes, in the order to draw them.
  let shapes: [DrawingElement]
  /// Where each kind of ice goes on this glass (DRW-005). `Ice.none` has no entry.
  let ice: [Ice: IcePieces]
  let rim: Rim
  /// Each garnish's shapes in its own colors, around its own point.
  let elements: [Garnish: [DrawingElement]]
  /// How each garnish shape finds its place, the same on every glass (DRW-006).
  let rules: [GarnishShape: PlaceRule]
  /// The points on this glass for each shape that goes to the edge, first to last.
  let edges: [GarnishShape: [CGPoint]]
  /// The point on this glass of each place a shape in front can try.
  let spots: [GarnishShape: [Spot: CGPoint]]
  let rimPlace: CGPoint
  /// Whether the drink shows through it. Where it doesn't, celery stands behind the glass (DRW-011).
  let seeThrough: Bool

  /// Where `shape` is moved to for `place`, which `Place.places` gave it.
  func point(_ shape: GarnishShape, _ place: Place) -> CGPoint? {
    switch place {
    case .edge(let number): edges[shape]?[number - 1]
    case .spot(let spot): spots[shape]?[spot]
    case .rim: rimPlace
    }
  }
}
