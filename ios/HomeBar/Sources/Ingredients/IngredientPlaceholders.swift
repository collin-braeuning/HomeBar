import SwiftUI

/// Where each placeholder is, by its place in the grid. Held in the environment so that a test can
/// read it, which assistive technology is not told.
@MainActor
final class PlaceholderFrames {
  var frames: [Int: CGRect] = [:]
}

extension EnvironmentValues {
  @Entry var placeholderFrames: PlaceholderFrames?
}

/// The wait for the catalog: the tiles to come, as plain shapes in the grid's own layout
/// (PAN-013, PAN-074). One element, so the wait is announced.
struct IngredientsLoadingView: View {
  private struct Place: Identifiable {
    let id: Int
  }

  /// More than any window shows.
  private static let places = (0..<64).map(Place.init)

  var body: some View {
    IngredientGridArea { areaWidth, folds in
      IngredientGrid(items: Self.places, areaWidth: areaWidth, folds: folds) {
        IngredientPlaceholder(index: $0.id)
      }
      .fixedSize(horizontal: false, vertical: true)
    }
    .loadingPlaceholders(label: "Loading ingredients")
  }
}

private struct IngredientPlaceholder: View {
  let index: Int

  @Environment(\.placeholderFrames) private var recorder

  private static let nameWidths: [CGFloat] = [108, 84, 122]

  var body: some View {
    IngredientTileFrame(fill: Palette.panel) { side in
      RoundedRectangle(cornerRadius: side * IngredientTileStyle.iconCornerRatio)
        .fill(Palette.placeholder)
        .frame(width: side, height: side)
    } mark: { side in
      Circle().fill(Palette.placeholder).frame(width: side, height: side)
    } words: {
      PlaceholderBar(
        font: IngredientTileStyle.nameFont, style: .callout,
        width: Self.nameWidths[index % Self.nameWidths.count]
      )
      PlaceholderBar(font: IngredientTileStyle.categoryFont, style: .footnote, width: 56)
    }
    .onGeometryChange(for: CGRect.self) { $0.frame(in: .global) } action: { recorder?.frames[index] = $0 }
  }
}

#Preview("Loading, light") { IngredientsLoadingView().preferredColorScheme(.light) }
#Preview("Loading, dark") { IngredientsLoadingView().preferredColorScheme(.dark) }
