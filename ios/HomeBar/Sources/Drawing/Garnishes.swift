import SwiftUI

/// The 13 garnishes (CAT-062), one shape each, placed by the glass. Lemon, lime and orange share a
/// slice and a curl.
extension Garnish {
  /// What to draw behind the glass and what in front of it.
  func elements(on glass: GlassPlacement) -> (behind: [DrawingElement], front: [DrawingElement]) {
    switch self {
    case .orangeCherry:
      // The slice and the cherry, each going where the glass's `orange-cherry` entry says.
      let both =
        Self.slice(on: glass, rind: DrawingColors.orange, flesh: DrawingColors.orangeFlesh)
        + Self.cherry(at: glass.cherryBesideSlice)
      return glass.behindGlass.contains(self) ? (both, []) : ([], both)
    default:
      let shape = shape(on: glass)
      return glass.behindGlass.contains(lemonOfItsKind) ? (shape, []) : ([], shape)
    }
  }

  private var lemonOfItsKind: Garnish {
    switch self {
    case .lime, .orange: .lemon
    case .orangePeel: .lemonPeel
    default: self
    }
  }

  private func shape(on glass: GlassPlacement) -> [DrawingElement] {
    switch self {
    case .lemon, .lime, .orange, .lemonPeel, .orangePeel: citrus(on: glass)
    case .saltRim: Self.saltBand(on: glass)
    case .sugarRim: Self.sugarBand(on: glass)
    case .cherry: Self.cherry(at: glass.cherry)
    case .pineapple: Self.pineappleWedge(at: glass.pineapple)
    case .berry: Self.berries(at: glass.berry)
    case .mint: Self.mintLeaves(at: glass.mint)
    case .celery: Self.celeryStalk(at: glass.celery, degrees: glass.celeryDegrees)
    // Both of its parts are drawn above.
    case .orangeCherry: []
    }
  }

  private func citrus(on glass: GlassPlacement) -> [DrawingElement] {
    switch self {
    case .lemon: Self.slice(on: glass, rind: DrawingColors.lemon, flesh: DrawingColors.lemonFlesh)
    case .lime: Self.slice(on: glass, rind: DrawingColors.lime, flesh: DrawingColors.limeFlesh)
    case .orange: Self.slice(on: glass, rind: DrawingColors.orange, flesh: DrawingColors.orangeFlesh)
    case .lemonPeel: Self.curl(on: glass, DrawingColors.lemon)
    default: Self.curl(on: glass, DrawingColors.orangePeel)
    }
  }

  private static func slice(on glass: GlassPlacement, rind: Color, flesh: Color) -> [DrawingElement] {
    let center = glass.slice
    let radius = glass.sliceRadius
    let reach = radius * 0.8
    let segments = [0.0, 45, 90, 135].map { degrees in
      let across = cos(degrees * .pi / 180) * reach
      let down = sin(degrees * .pi / 180) * reach
      var line = Path()
      line.move(to: CGPoint(x: center.x - across, y: center.y - down))
      line.addLine(to: CGPoint(x: center.x + across, y: center.y + down))
      return DrawingElement(path: line, paint: .fixed(rind), strokeWidth: 2.4)
    }
    return [
      .circle(center.x, center.y, radius: radius, .fixed(rind)),
      .circle(center.x, center.y, radius: reach, .fixed(flesh))
    ] + segments
  }

  private static func curl(on glass: GlassPlacement, _ color: Color) -> [DrawingElement] {
    let place = CGAffineTransform(translationX: glass.peel.x, y: glass.peel.y)
      .scaledBy(x: glass.peelScale, y: glass.peelScale)
    let path = SVGPath.make("M-16 20C-26 4-18-16 0-16s24 20 12 26-20-8-10-14").applying(place)
    return [DrawingElement(path: path, paint: .fixed(color), strokeWidth: 7 * glass.peelScale, roundCaps: true)]
  }

  /// A shape written around its own first point, moved to that point on the glass.
  private static func moved(
    _ data: String, to point: CGPoint, _ color: Color, width: CGFloat? = nil, round: Bool = false
  ) -> DrawingElement {
    let path = SVGPath.make(data).applying(CGAffineTransform(translationX: point.x, y: point.y))
    return DrawingElement(path: path, paint: .fixed(color), strokeWidth: width, roundCaps: round)
  }

  private static func cherry(at point: CGPoint) -> [DrawingElement] {
    [
      moved("M0 0C-2-13 4-22 15-25", to: point, DrawingColors.cherryStem, width: 3.5, round: true),
      .circle(point.x, point.y, radius: 11, .fixed(DrawingColors.cherry))
    ]
  }

  private static func pineappleWedge(at point: CGPoint) -> [DrawingElement] {
    [
      moved("M0 0l-10-16 11 7 5-15 5 15 11-7-10 16z", to: point, DrawingColors.leaf),
      moved("M-12 28l8-28h20l8 28z", to: point, DrawingColors.pineapple),
      moved("M-4 6l18 22M16 6l-18 22", to: point, DrawingColors.pineappleStripe, width: 2.4)
    ]
  }

  private static func berries(at point: CGPoint) -> [DrawingElement] {
    let stick = moved("M0 0L58-25", to: point, DrawingColors.berryStick, width: 3, round: true)
    let berries = [(13.0, -5.5), (29.0, -12.5), (45.0, -19.5)].map { across, down in
      DrawingElement.circle(point.x + across, point.y + down, radius: 8.5, .fixed(DrawingColors.berry))
    }
    return [stick] + berries
  }

  private static func mintLeaves(at point: CGPoint) -> [DrawingElement] {
    [
      moved("M0 0c-22-4-25-24-14-35 12 6 17 20 14 35z", to: point, DrawingColors.mint),
      moved("M0 0c-3-18 6-31 22-34 5 16-6 32-22 34z", to: point, DrawingColors.mintLight)
    ]
  }

  /// The stalk leans from the glass's point and reaches 30 to the right of it, so its length
  /// follows from the angle.
  private static func celeryStalk(at point: CGPoint, degrees: CGFloat) -> [DrawingElement] {
    let length = 30 / sin(degrees * .pi / 180)
    let place = CGAffineTransform(translationX: point.x, y: point.y).rotated(by: degrees * .pi / 180)
    var stalk = Path()
    stalk.addLines([
      CGPoint(x: -6, y: 0), CGPoint(x: -5, y: -length), CGPoint(x: 5, y: -length), CGPoint(x: 6, y: 0)
    ])
    stalk.closeSubpath()
    var veins = Path()
    for across in [-1.7, 2] {
      veins.move(to: CGPoint(x: across, y: -2))
      veins.addLine(to: CGPoint(x: across, y: 2 - length))
    }
    let leaf = SVGPath.make(
      "M0 0c-13 0-17-9-13-15 8 0 14 5 15 12 0-10 2-16 7-18 5 5 5 12 1 18 4-6 9-8 14-6 0 7-6 10-14 9z"
    ).applying(CGAffineTransform(translationX: -4, y: 3 - length))
    return [
      DrawingElement(path: stalk.applying(place), paint: .fixed(DrawingColors.celery)),
      DrawingElement(
        path: veins.applying(place), paint: .fixed(DrawingColors.celeryVein), strokeWidth: 1.8, roundCaps: true
      ),
      DrawingElement(path: leaf.applying(place), paint: .fixed(DrawingColors.leaf))
    ]
  }

  /// A band as wide as the rim, with coarse grains standing out of it.
  private static func saltBand(on glass: GlassPlacement) -> [DrawingElement] {
    let width = glass.rimRight - glass.rimLeft
    let top = glass.rimTop
    let count = Int((width / 9).rounded(.toNearestOrEven))
    let step = (width + 6) / CGFloat(count)
    var elements = [
      DrawingElement.rect(glass.rimLeft - 4, top - 3, width + 8, 9, .fixed(DrawingColors.salt), corner: 2)
    ]
    for index in 0..<count {
      let across = glass.rimLeft - 3 + (CGFloat(index) + 0.5) * step
      let grain = CGPoint(x: across, y: top + [-2.5, 0.5, -3.5, -0.5][index % 4])
      elements.append(
        .rect(
          across - 3, grain.y - 3, 6, 6, .fixed(DrawingColors.salt),
          turn: [18, 40, -12, 30][index % 4], about: grain
        )
      )
      elements.append(
        .rect(
          across - 1.5, top + [0, 3, 1, -1][index % 4], 3, 3, .fixed(DrawingColors.saltShade),
          turn: [20, 45, 10, 35][index % 4], about: CGPoint(x: across, y: top + 1.5)
        )
      )
    }
    return elements
  }

  /// A band as wide as the rim, dotted with grains in two rows.
  private static func sugarBand(on glass: GlassPlacement) -> [DrawingElement] {
    let width = glass.rimRight - glass.rimLeft
    let top = glass.rimTop
    let count = max(5, Int((width / 8).rounded(.toNearestOrEven)))
    let step = (width - 2) / CGFloat(count)
    let band = DrawingElement.rect(
      glass.rimLeft - 4, top - 5, width + 8, 13, .fixed(DrawingColors.sugar), corner: 6.5
    )
    let dots = (0..<count).map { index in
      DrawingElement.circle(
        glass.rimLeft + 1 + (CGFloat(index) + 0.5) * step, index % 2 == 0 ? top - 1 : top + 3.5,
        radius: 1.4, .fixed(DrawingColors.sugarGrain)
      )
    }
    return [band] + dots
  }
}
