import SwiftUI

/// One filled or stroked shape of a drink's drawing, on the 120 by 150 grid.
struct DrawingElement: Sendable {
  enum Paint: Sendable {
    /// The look's own color, and the two shades the drawing takes from it (CAT-066).
    case liquid, ice, stem
    case glass
    case fixed(Color)
  }

  var path: Path
  var paint: Paint
  /// `nil` fills the path.
  var strokeWidth: CGFloat?
  var roundCaps = false

  /// What the element covers, the width of its stroke included.
  var area: Path {
    guard let strokeWidth else { return path }
    return path.strokedPath(StrokeStyle(lineWidth: strokeWidth, lineCap: roundCaps ? .round : .butt))
  }

  static func fill(_ data: String, _ paint: Paint) -> DrawingElement {
    DrawingElement(path: SVGPath.make(data), paint: paint)
  }

  static func stroke(_ data: String, _ paint: Paint, width: CGFloat, round: Bool = false) -> DrawingElement {
    DrawingElement(path: SVGPath.make(data), paint: paint, strokeWidth: width, roundCaps: round)
  }

  static func circle(_ across: CGFloat, _ down: CGFloat, radius: CGFloat, _ paint: Paint) -> DrawingElement {
    let box = CGRect(x: across - radius, y: down - radius, width: radius * 2, height: radius * 2)
    return DrawingElement(path: Path(ellipseIn: box), paint: paint)
  }

  static func rect(
    _ across: CGFloat,
    _ down: CGFloat,
    _ width: CGFloat,
    _ height: CGFloat,
    _ paint: Paint,
    corner: CGFloat = 0,
    turn: CGFloat = 0,
    about: CGPoint = .zero
  ) -> DrawingElement {
    let box = CGRect(x: across, y: down, width: width, height: height)
    var path = corner > 0 ? Path(roundedRect: box, cornerRadius: corner, style: .circular) : Path(box)
    if turn != 0 {
      path = path.applying(
        CGAffineTransform(translationX: about.x, y: about.y)
          .rotated(by: turn * .pi / 180)
          .translatedBy(x: -about.x, y: -about.y)
      )
    }
    return DrawingElement(path: path, paint: paint)
  }
}

/// Where each kind of garnish sits on one glass.
struct GlassPlacement: Sendable {
  /// The glass's top edge, which a salt or sugar rim covers.
  let rimLeft: CGFloat
  let rimRight: CGFloat
  let rimTop: CGFloat
  /// The center of a lemon, lime or orange slice.
  let slice: CGPoint
  let sliceRadius: CGFloat
  let peel: CGPoint
  let peelScale: CGFloat
  let cherry: CGPoint
  let pineapple: CGPoint
  let berry: CGPoint
  let mint: CGPoint
  let cherryBesideSlice: CGPoint
  let celery: CGPoint
  let celeryDegrees: CGFloat
  /// Garnishes drawn before the glass, so their lower part is hidden. A peel or slice of either
  /// other fruit follows its lemon.
  let behindGlass: Set<Garnish>
}
