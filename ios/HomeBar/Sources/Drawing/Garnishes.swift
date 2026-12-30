import SwiftUI

extension GlassDrawing {
  /// A garnish's pieces, each moved to its place on this glass (DRW-006): what to draw behind the
  /// glass and what in front of it (DRW-007).
  func placed(_ garnish: Garnish) -> (behind: [DrawingElement], front: [DrawingElement]) {
    let elements = (garnishes[garnish] ?? []).flatMap { piece in
      piece.elements.map { $0.moved(to: piece.place) }
    }
    return behind.contains(garnish) ? (elements, []) : ([], elements)
  }
}

extension DrawingElement {
  fileprivate func moved(to place: CGPoint) -> DrawingElement {
    var element = self
    element.path = path.applying(CGAffineTransform(translationX: place.x, y: place.y))
    return element
  }
}
