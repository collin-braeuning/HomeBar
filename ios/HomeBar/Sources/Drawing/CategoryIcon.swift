import SwiftUI

/// A category's picture on a rounded square in its ingredient's color (PAN-076). The shapes are those of
/// `design/screens/ios-ingredients.html` and the states beside it, in a 24 by 24 box, and match
/// Android's `drawing/CategoryIcon.kt`. Decoration: assistive technology skips it (PAN-066).
struct CategoryIcon: View {
  let category: IngredientCategory
  /// The ingredient's color (CAT-071).
  let color: UInt32
  let side: CGFloat
  /// With no square, the picture fills `side` on the color behind it, which cut layers take
  /// (REC-076).
  var bareOn: Color?

  var body: some View {
    let colors = IngredientIconColors(color)
    let fill = Color(hex: color)
    let picture = bareOn == nil ? side * IngredientTileStyle.pictureRatio : side
    let ink = bareOn == nil ? Color(hex: colors.picture) : IngredientIconColors.bare(color)
    let gap = bareOn ?? fill
    // Shapes, not a `Canvas`: its bitmap is the likely cause of a picture flickering in place of a
    // tile's owned mark (PAN-067).
    ZStack {
      ForEach(Array(Self.layers(category).enumerated()), id: \.offset) { _, layer in
        // A cut layer is drawn in the square's own color, so it reads as a gap in the picture.
        LayerShape(layer: layer).fill(layer.isCut ? gap : ink)
      }
    }
    .frame(width: picture, height: picture)
    .frame(width: side, height: side)
    .background {
      if bareOn == nil {
        RoundedRectangle(cornerRadius: side * IngredientTileStyle.iconCornerRatio).fill(fill)
      }
    }
    .accessibilityHidden(true)
  }

  private struct Layer {
    var path: Path
    var isCut = false
    var strokeWidth: CGFloat?
  }

  /// A layer scaled from the 24 by 24 box. A stroke is outlined before scaling, so its width
  /// scales with the picture.
  private struct LayerShape: Shape {
    let layer: Layer

    func path(in rect: CGRect) -> Path {
      let path = layer.strokeWidth.map {
        layer.path.strokedPath(StrokeStyle(lineWidth: $0, lineCap: .round))
      } ?? layer.path
      return path.applying(CGAffineTransform(scaleX: rect.width / 24, y: rect.height / 24))
    }
  }

  private static func layers(_ category: IngredientCategory) -> [Layer] {
    switch category {
    case .spirit: spirit
    case .liqueur: liqueur
    case .mixer: mixer
    case .juice: juice
    case .syrup: syrup
    case .bitters: bitters
    case .garnish: garnish
    case .other: other
    }
  }

  private static func point(_ across: CGFloat, _ down: CGFloat) -> CGPoint {
    CGPoint(x: across, y: down)
  }

  private static func circle(_ center: CGPoint, _ radius: CGFloat) -> Path {
    Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
  }

  private static func rect(_ origin: CGPoint, _ width: CGFloat, _ height: CGFloat) -> Path {
    Path(CGRect(x: origin.x, y: origin.y, width: width, height: height))
  }

  private static func lines(_ segments: [(CGPoint, CGPoint)]) -> Path {
    Path { path in
      for (start, end) in segments {
        path.move(to: start)
        path.addLine(to: end)
      }
    }
  }

  private static var spirit: [Layer] {
    let bottle = Path { path in
      path.move(to: point(9.2, 2))
      path.addLine(to: point(14.8, 2))
      path.addLine(to: point(14.8, 7.2))
      path.addLine(to: point(17.5, 10.8))
      path.addArc(tangent1End: point(17.5, 22), tangent2End: point(6.5, 22), radius: 1.5)
      path.addArc(tangent1End: point(6.5, 22), tangent2End: point(6.5, 10.8), radius: 1.5)
      path.addLine(to: point(6.5, 10.8))
      path.addLine(to: point(9.2, 7.2))
      path.closeSubpath()
    }
    return [Layer(path: bottle), Layer(path: rect(point(6.5, 13), 11, 4.5), isCut: true)]
  }

  private static var liqueur: [Layer] {
    let bottle = Path { path in
      path.move(to: point(10, 2))
      path.addLine(to: point(14, 2))
      path.addLine(to: point(14, 7.5))
      path.addCurve(to: point(20, 15), control1: point(17.7, 8.7), control2: point(20, 11.5))
      path.addCurve(to: point(12, 22), control1: point(20, 19.2), control2: point(17, 22))
      path.addCurve(to: point(4, 15), control1: point(7, 22), control2: point(4, 19.2))
      path.addCurve(to: point(10, 7.5), control1: point(4, 11.5), control2: point(6.3, 8.7))
      path.closeSubpath()
    }
    return [Layer(path: bottle), Layer(path: circle(point(12, 14.8), 3), isCut: true)]
  }

  private static var mixer: [Layer] {
    [
      Layer(path: circle(point(9, 15), 6)), Layer(path: circle(point(17.5, 9), 3.5)),
      Layer(path: circle(point(10.5, 4.5), 2.2))
    ]
  }

  private static var juice: [Layer] {
    let half = Path { path in
      path.move(to: point(1.5, 8))
      path.addLine(to: point(22.5, 8))
      path.addArc(
        center: point(12, 8), radius: 10.5, startAngle: .degrees(0), endAngle: .degrees(180), clockwise: false
      )
      path.closeSubpath()
    }
    let segments = lines([
      (point(12, 9.8), point(12, 16)), (point(10.3, 9.8), point(5.3, 14)), (point(13.7, 9.8), point(18.7, 14))
    ])
    return [Layer(path: half), Layer(path: segments, isCut: true, strokeWidth: 1.7)]
  }

  private static var syrup: [Layer] {
    let drop = Path { path in
      path.move(to: point(12, 2))
      path.addCurve(to: point(19.2, 15), control1: point(12, 2), control2: point(19.2, 9.8))
      path.addArc(
        center: point(12, 15), radius: 7.2, startAngle: .degrees(0), endAngle: .degrees(180), clockwise: false
      )
      path.addCurve(to: point(12, 2), control1: point(4.8, 9.8), control2: point(12, 2))
      path.closeSubpath()
    }
    return [Layer(path: drop)]
  }

  private static var bitters: [Layer] {
    let cap = Path(roundedRect: CGRect(x: 9.7, y: 1.5, width: 4.6, height: 5), cornerRadius: 2.3)
    let body = Path { path in
      path.move(to: point(7, 11))
      path.addLine(to: point(17, 11))
      path.addArc(tangent1End: point(17, 22), tangent2End: point(7, 22), radius: 1.5)
      path.addArc(tangent1End: point(7, 22), tangent2End: point(7, 11), radius: 1.5)
      path.closeSubpath()
    }
    return [
      Layer(path: cap), Layer(path: rect(point(8, 7.5), 8, 2.5)), Layer(path: body),
      Layer(path: rect(point(7, 13.8), 10, 4), isCut: true)
    ]
  }

  private static var garnish: [Layer] {
    let leaf = Path { path in
      path.move(to: point(3.5, 20.5))
      path.addCurve(to: point(21, 3), control1: point(2, 9), control2: point(9, 2.5))
      path.addCurve(to: point(3.5, 20.5), control1: point(21.5, 15), control2: point(15, 22))
      path.closeSubpath()
    }
    let vein = lines([(point(4, 20), point(14.5, 9.5))])
    return [Layer(path: leaf), Layer(path: vein, isCut: true, strokeWidth: 1.7)]
  }

  private static var other: [Layer] {
    let lid = Path(roundedRect: CGRect(x: 6, y: 2, width: 12, height: 4), cornerRadius: 1)
    let jar = Path { path in
      path.move(to: point(5, 7.5))
      path.addLine(to: point(19, 7.5))
      path.addArc(tangent1End: point(19, 22), tangent2End: point(5, 22), radius: 2.5)
      path.addArc(tangent1End: point(5, 22), tangent2End: point(5, 7.5), radius: 2.5)
      path.closeSubpath()
    }
    return [Layer(path: lid), Layer(path: jar)]
  }
}

private struct CategoryIconsPreview: View {
  var body: some View {
    HStack {
      ForEach(IngredientCategory.allCases, id: \.self) {
        CategoryIcon(category: $0, color: Look.default.color, side: IngredientTileStyle.iconSide)
      }
    }
    .padding()
    .background(Palette.page)
  }
}
#Preview("Light") { CategoryIconsPreview().preferredColorScheme(.light) }
#Preview("Dark") { CategoryIconsPreview().preferredColorScheme(.dark) }
