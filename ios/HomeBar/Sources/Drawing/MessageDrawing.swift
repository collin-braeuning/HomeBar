import SwiftUI

/// The drawing above an empty, error or no-result message (REC-086, PAN-071): flat shapes on
/// circles, from the message screens in `design/states` of feature 021. Decoration, so assistive
/// technology skips it, and it keeps its size at every text size.
struct MessageDrawing: View {
  enum Kind: CaseIterable {
    case noRecipes, noIngredients, unreadable, noMatches, emptyBar, noFavorites, chooseDrink
  }

  let kind: Kind

  init(_ kind: Kind) {
    self.kind = kind
  }

  var body: some View {
    // The three drinks are drawn as drinks are anywhere else (CAT-066); the rest are flat
    // pictures in colors of their own.
    Group {
      if kind == .chooseDrink {
        ThreeDrinks()
      } else {
        pictureCanvas
      }
    }
    .accessibilityHidden(true)
  }

  private var pictureCanvas: some View {
    let picture = Self.picture(kind)
    return Canvas { context, _ in
      for part in picture.parts {
        var inner = context
        inner.translateBy(x: part.origin.x, y: part.origin.y)
        inner.scaleBy(x: part.scale, y: part.scale)
        for element in part.elements {
          draw(element, in: inner)
        }
      }
    }
    .frame(width: picture.size.width, height: picture.size.height)
  }

  private func draw(_ element: DrawingElement, in context: GraphicsContext) {
    guard case .fixed(let color) = element.paint else { return }
    if let width = element.strokeWidth {
      let style = StrokeStyle(
        lineWidth: width, lineCap: element.roundCaps ? .round : .butt,
        lineJoin: element.roundCaps ? .round : .miter
      )
      context.stroke(element.path, with: .color(color), style: style)
    } else {
      context.fill(element.path, with: .color(color))
    }
  }
}

extension MessageDrawing {
  /// Shapes drawn in their own grid, `scale` points to a unit, from `origin`.
  private struct Part {
    let elements: [DrawingElement]
    var origin = CGPoint.zero
    var scale: CGFloat = 1
  }

  private struct Picture {
    let size: CGSize
    let parts: [Part]
  }

  /// A circle's color in light and dark. A glass on it is painted as one on a drink's header is.
  private struct Disc {
    let light: UInt32
    let dark: UInt32

    var glass: Color { DrawingColors.glass(darkHeader: dark) }

    func part(left: CGFloat = 0, top: CGFloat = 0, side: CGFloat) -> Part {
      let color = Color(light: light, dark: dark)
      return Part(
        elements: [.circle(side / 2, side / 2, radius: side / 2, .fixed(color))],
        origin: CGPoint(x: left, y: top)
      )
    }
  }

  private static let pink = Disc(light: 0xFFD3DC, dark: 0x5E1B31)
  private static let green = Disc(light: 0xDCEB9E, dark: 0x3F4A12)
  private static let amber = Disc(light: 0xFFE0A0, dark: 0x614208)
  private static let yellow = Disc(light: 0xFBE48F, dark: 0x5A4A08)
  private static let red = Disc(light: 0xFFD0C0, dark: 0x6A2614)
  private static let plum = Disc(light: 0xDFD0DE, dark: 0x47334A)

  private static func color(_ light: UInt32, _ dark: UInt32? = nil) -> DrawingElement.Paint {
    .fixed(Color(light: light, dark: dark ?? light))
  }

  /// `elements` with each of a drink's paints replaced by a color. A liquid given no color is left
  /// out, which is how a glass is empty.
  private static func painted(
    _ elements: [DrawingElement],
    disc: Disc,
    liquid: UInt32? = nil,
    ice: UInt32? = nil,
    stem: UInt32? = nil
  ) -> [DrawingElement] {
    elements.compactMap { element in
      var element = element
      let paint: DrawingElement.Paint? =
        switch element.paint {
        case .liquid: liquid.map { color($0) }
        case .ice: ice.map { color($0) }
        case .stem: stem.map { color($0) }
        case .glass: .fixed(disc.glass)
        case .fixed: element.paint
        }
      guard let paint else { return nil }
      element.paint = paint
      return element
    }
  }

  /// One circle of `side` with `elements`, `width` points across its 120 grid, at `origin`.
  private static func single(
    _ disc: Disc,
    side: CGFloat,
    _ elements: [DrawingElement],
    at origin: CGPoint,
    width: CGFloat,
    grid: CGFloat = 120
  ) -> Picture {
    Picture(
      size: CGSize(width: side, height: side),
      parts: [disc.part(side: side), Part(elements: elements, origin: origin, scale: width / grid)]
    )
  }

  private static func picture(_ kind: Kind) -> Picture {
    switch kind {
    case .noRecipes:
      single(
        green, side: 152, painted(Drawings.shared.shape(of: .martini), disc: green, stem: 0x93AC45),
        at: CGPoint(x: 34.4, y: 24), width: 83.2
      )
    case .noIngredients:
      single(yellow, side: 152, bottle, at: CGPoint(x: 34.4, y: 24), width: 83.2)
    case .unreadable:
      unreadable
    case .noMatches:
      single(plum, side: 140, magnifier, at: CGPoint(x: 30, y: 30), width: 84, grid: 24)
    case .emptyBar:
      single(amber, side: 140, nearlyEmpty, at: CGPoint(x: 28.4, y: 18), width: 83.2)
    case .noFavorites:
      single(pink, side: 132, heart, at: CGPoint(x: 30, y: 36), width: 72, grid: 20)
    case .chooseDrink:
      // Drawn by `ThreeDrinks`.
      Picture(size: .zero, parts: [])
    }
  }

  private static var bottle: [DrawingElement] {
    [
      .rect(46, 4, 28, 14, color(0xD69A1E), corner: 4),
      .fill("M48 20h24v26l16 20v70a8 8 0 0 1-8 8H40a8 8 0 0 1-8-8V66l16-20z", .fixed(yellow.glass)),
      .rect(32, 82, 56, 36, color(0xF2CC72))
    ]
  }

  /// A rocks glass with a crack, and the warning mark over the circle's corner (SHL-057).
  private static var unreadable: Picture {
    let crack = DrawingElement.stroke(
      "M64 34L52 60l20 12-18 24 14 10-8 34", color(0xE8412C), width: 5, round: true
    )
    let triangle = "M12 2.200L23 21.500H1z"
    let mark: [DrawingElement] = [
      .fill(triangle, .fixed(Palette.warningMark)),
      .stroke(triangle, .fixed(Palette.warningMark), width: 2, round: true),
      .stroke("M12 9v6M12 17.600v1.600", .fixed(Palette.onInk), width: 2.2, round: true)
    ]
    var picture = single(
      red, side: 152, rocks(on: red, with: crack),
      at: CGPoint(x: 34.4, y: 20), width: 83.2
    ).parts
    picture.append(Part(elements: mark, origin: CGPoint(x: 106, y: 4), scale: 44 / 24))
    return Picture(size: CGSize(width: 152, height: 152), parts: picture)
  }

  private static var magnifier: [DrawingElement] {
    let rim = color(0x5B3F58, 0xDDB0E2)
    let lens = "M3.400 10a6.600 6.600 0 1 0 13.200 0a6.600 6.600 0 1 0-13.200 0z"
    return [
      .fill(lens, .fixed(plum.glass)),
      .stroke(lens, rim, width: 2.6),
      .stroke("M15 15l5.600 5.600", rim, width: 3.2, round: true)
    ]
  }

  /// A rocks glass with a little left in the bottom.
  private static var nearlyEmpty: [DrawingElement] {
    rocks(
      on: amber,
      with: .fill("M18.6 118h82.8l-1 12a3 3 0 0 1-3 2.700H22.600a3 3 0 0 1-3-2.700z", color(0xF3B466))
    )
  }

  /// An empty rocks glass and what this picture adds to it, which is left out with the glass when the
  /// drawings could not be read (DRW-009).
  private static func rocks(on disc: Disc, with addition: DrawingElement) -> [DrawingElement] {
    let glass = painted(Drawings.shared.shape(of: .rocks).filter(\.isGlass), disc: disc)
    return glass.isEmpty ? [] : glass + [addition]
  }

  private static var heart: [DrawingElement] {
    [
      .fill(
        "M10 17.2C10 17.2 1.2 11.9 1.2 6.1 1.2 3.2 3.3 1 6 1c1.8 0 3.2 1 4 2.4"
          + "C10.8 2 12.2 1 14 1c2.7 0 4.8 2.2 4.8 5.1 0 5.8-8.8 11.1-8.8 11.1z",
        color(0xA32A50, 0xFF8FAB)
      )
    ]
  }
}

/// Three drinks on discs of their header color, the middle one raised and each drawn over the one
/// before (REC-086).
private struct ThreeDrinks: View {
  private struct Drink {
    let look: Look
    /// Its disc, and where that sits.
    let side: CGFloat
    let origin: CGPoint
    /// Its drawing's width and place.
    let width: CGFloat
    let drawingOrigin: CGPoint
  }

  private static let drinks = [
    Drink(
      look: Look(glass: .cocktail, garnish: [.peel(.orange)], color: 0xD2304A),
      side: 116, origin: CGPoint(x: 0, y: 34),
      width: 66.816, drawingOrigin: CGPoint(x: 24.592, y: 50.24)
    ),
    Drink(
      look: Look(glass: .martini, garnish: [.peel(.lemon)], color: 0xEEF3C4),
      side: 136, origin: CGPoint(x: 82, y: 0),
      width: 78.336, drawingOrigin: CGPoint(x: 110.832, y: 19.04)
    ),
    Drink(
      look: Look(glass: .rocks, garnish: [.slice(.orange), Garnish(.cherry)], color: 0xD9780F),
      side: 116, origin: CGPoint(x: 184, y: 34),
      width: 66.816, drawingOrigin: CGPoint(x: 208.592, y: 50.24)
    )
  ]

  var body: some View {
    ZStack(alignment: .topLeading) {
      ForEach(Self.drinks, id: \.look.color) { drink in
        Circle()
          .fill(drink.look.shades.color(\.header))
          .frame(width: drink.side, height: drink.side)
          .offset(x: drink.origin.x, y: drink.origin.y)
        DrinkDrawing(look: drink.look)
          .frame(width: drink.width)
          .offset(x: drink.drawingOrigin.x, y: drink.drawingOrigin.y)
      }
    }
    .frame(width: 300, height: 154, alignment: .topLeading)
  }
}

extension DrawingElement {
  fileprivate var isGlass: Bool {
    if case .glass = paint { true } else { false }
  }
}

private struct MessageDrawingPreview: View {
  var body: some View {
    ScrollView {
      VStack(spacing: 24) {
        ForEach(MessageDrawing.Kind.allCases, id: \.self) { MessageDrawing($0) }
      }
      .frame(maxWidth: .infinity)
      .padding()
    }
    .background(Palette.page)
  }
}

#Preview("Messages, light") { MessageDrawingPreview().preferredColorScheme(.light) }
#Preview("Messages, dark") { MessageDrawingPreview().preferredColorScheme(.dark) }
