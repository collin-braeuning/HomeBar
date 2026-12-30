import SwiftUI

/// What `drawings.json` holds for one glass (DRW-005), with every garnish ready to place on it.
struct GlassDrawing: Sendable {
  /// The glass's top edge, which every garnish reaches.
  struct Rim: Equatable, Decodable, Sendable {
    let left: CGFloat
    let right: CGFloat
    let top: CGFloat
  }

  /// One shape of a garnish in its colors, drawn around its own point, and the point it goes to.
  struct Piece: Sendable {
    let elements: [DrawingElement]
    let place: CGPoint
  }

  /// The glass's own shapes, in the order to draw them.
  let shapes: [DrawingElement]
  let rim: Rim
  /// Each garnish's pieces, in the order to draw them (DRW-006).
  let garnishes: [Garnish: [Piece]]
  /// The garnishes drawn before the glass, so their lower part is hidden (DRW-007).
  let behind: Set<Garnish>
}
