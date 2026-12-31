import SwiftUI

/// A look's drink in its glass with its ice and garnishes. Decoration: assistive technology skips it, and the
/// words beside it say what the drink is. It lays out in the grid's 4 to 5 shape, and isn't clipped
/// to it: a leaf tip can pass the top by up to `headroom` units and a slice the right side by up to
/// `sideRoom`, so whoever places a drawing on a card or a header leaves that much room (DRW-011).
struct DrinkDrawing: View {
  let look: Look

  nonisolated static let grid = CGSize(width: 120, height: 150)
  nonisolated static let headroom: CGFloat = 5
  nonisolated static let sideRoom: CGFloat = 12

  var body: some View {
    let shades = look.shades
    // Placed here, not in the canvas's closure, which runs on each draw.
    let elements = Self.elements(glass: look.glass, ice: look.ice, garnish: look.garnish)
    Color.clear
      .aspectRatio(Self.grid, contentMode: .fit)
      .overlay {
        GeometryReader { proxy in
          // Points to a grid unit. The canvas reaches above and to the right of the layout, since a
          // canvas clips.
          let unit = proxy.size.width / Self.grid.width
          Canvas { context, _ in
            context.scaleBy(x: unit, y: unit)
            context.translateBy(x: 0, y: Self.headroom)
            draw(elements, in: context, shades)
          }
          .frame(
            width: proxy.size.width + Self.sideRoom * unit,
            height: proxy.size.height + Self.headroom * unit
          )
          .offset(y: -Self.headroom * unit)
        }
      }
      .accessibilityHidden(true)
  }

  private func draw(_ elements: [DrawingElement], in context: GraphicsContext, _ shades: Shades) {
    for element in elements {
      let shading = GraphicsContext.Shading.color(color(element.paint, shades))
      if let width = element.strokeWidth {
        let style = StrokeStyle(lineWidth: width, lineCap: element.roundCaps ? .round : .butt)
        context.stroke(element.path, with: shading, style: style)
      } else {
        context.fill(element.path, with: shading)
      }
    }
  }

  /// Puts any glass, any ice and any garnishes together, in the order to draw them (DRW-005). Nothing
  /// when the drawings could not be read (DRW-009).
  static func elements(
    glass: Glass,
    ice: Ice,
    garnish: [Garnish],
    drawings: Drawings = .shared
  ) -> [DrawingElement] {
    guard let drawn = drawings.glass(glass) else { return [] }
    let placed = drawn.placed(garnish)
    let pieces = drawn.ice[ice]
    var elements = placed.behind
    elements += pieces?.above ?? []
    elements += drawn.shapes
    elements += pieces?.inside ?? []
    elements += placed.front
    return elements
  }

  private func color(_ paint: DrawingElement.Paint, _ shades: Shades) -> Color {
    switch paint {
    case .liquid: Color(light: look.color, dark: look.color)
    case .ice: Color(light: shades.ice, dark: shades.ice)
    case .stem: Color(light: shades.stem, dark: shades.stem)
    case .glass: DrawingColors.glass(darkHeader: shades.dark.header)
    case .fixed(let color): color
    }
  }
}

/// Every glass with no garnish and with each one a look can name, a row to a glass. Each glass has the
/// color `design/sheets/garnishes.html` gives it.
private struct PairsPreview: View {
  fileprivate static let colors: [Glass: UInt32] = [
    .cocktail: 0xD2304A, .martini: 0x8CCBEA, .rocks: 0xD9780F, .highball: 0x6CC58C, .flute: 0xE3B021,
    .wine: 0xA33A26, .goblet: 0xD9BC8C, .mug: 0xC9601A, .julep: 0x6CC58C, .hurricane: 0xF08A2B,
    .tiki: 0xE8412C
  ]

  var body: some View {
    ScrollView([.horizontal, .vertical]) {
      Grid {
        ForEach(Glass.allCases, id: \.self) { glass in
          GridRow {
            ForEach([[]] + Garnish.all.map { [$0] }, id: \.self) { garnish in
              DrinkDrawing(look: Look(glass: glass, garnish: garnish, color: Self.colors[glass] ?? 0))
                .frame(width: 60)
            }
          }
        }
      }
      .padding()
    }
    .background(Palette.page)
  }
}

/// Every glass with each kind of ice, a row to a glass.
private struct IcePreview: View {
  var body: some View {
    ScrollView {
      Grid {
        ForEach(Glass.allCases, id: \.self) { glass in
          GridRow {
            ForEach(Ice.allCases, id: \.self) { ice in
              DrinkDrawing(
                look: Look(glass: glass, garnish: [], color: PairsPreview.colors[glass] ?? 0, ice: ice)
              )
              .frame(width: 60)
            }
          }
        }
      }
      .padding()
    }
    .background(Palette.page)
  }
}

/// The shipped drinks.
private struct DrinksPreview: View {
  private let recipes = (try? CatalogClient.liveValue.load().recipes) ?? []

  var body: some View {
    ScrollView {
      LazyVGrid(columns: [GridItem(.adaptive(minimum: 80))]) {
        ForEach(recipes) { recipe in
          VStack {
            DrinkDrawing(look: recipe.look).frame(width: 60)
            Text(recipe.name).font(.caption2).foregroundStyle(Palette.ink).multilineTextAlignment(.center)
          }
        }
      }
      .padding()
    }
    .background(Palette.page)
  }
}

#Preview("All pairs, light") { PairsPreview().preferredColorScheme(.light) }
#Preview("All pairs, dark") { PairsPreview().preferredColorScheme(.dark) }
#Preview("All ice, light") { IcePreview().preferredColorScheme(.light) }
#Preview("All ice, dark") { IcePreview().preferredColorScheme(.dark) }
#Preview("All drinks, light") { DrinksPreview().preferredColorScheme(.light) }
#Preview("All drinks, dark") { DrinksPreview().preferredColorScheme(.dark) }
