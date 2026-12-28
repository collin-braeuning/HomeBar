import SwiftUI

/// The wait for the catalog: the buy suggestions and cards to come, as plain shapes in the list's
/// own layouts (REC-087). One element, so the wait is announced (REC-001).
struct CatalogLoadingView: View {
  /// The list beside a recipe, where the card is narrower.
  var inPane = false

  /// More than any window shows.
  private static let cards = 8

  var body: some View {
    GeometryReader { proxy in
      VStack(alignment: .leading, spacing: RecipeCardStyle.listGap) {
        heading(width: inPane ? 150 : 170)
        SuggestionPlaceholders(contentWidth: proxy.size.width - 2 * RecipeCardStyle.screenEdge)
        heading(width: 136)
        ForEach(0..<Self.cards, id: \.self) { _ in RecipeCardPlaceholder(inPane: inPane) }
      }
      .padding(RecipeCardStyle.screenEdge)
      .fixedSize(horizontal: false, vertical: true)
    }
    .loadingPlaceholders(label: "Loading recipes")
  }

  private func heading(width: CGFloat) -> some View {
    PlaceholderBar(font: RecipeCardStyle.headingFont, style: .title3, width: width)
      .padding(.top, RecipeCardStyle.headingTopGap)
  }
}

/// A card to come, with its block, its heart and its lines.
private struct RecipeCardPlaceholder: View {
  let inPane: Bool

  var body: some View {
    let descriptor: [CGFloat] = inPane ? [184, 126] : [220, 140]
    RecipeCardFrame(inPane: inPane, header: Palette.placeholder, fill: Palette.panel) {
      EmptyView()
    } words: {
      RecipeCardWords {
        PlaceholderBar(
          font: RecipeCardStyle.titleFont(inPane: inPane), style: inPane ? .headline : .title3,
          width: inPane ? 120 : 128
        )
      } summary: {
        VStack(alignment: .leading, spacing: 0) {
          ForEach(descriptor, id: \.self) { width in
            PlaceholderBar(font: RecipeCardStyle.descriptorFont, style: .subheadline, width: width)
          }
        }
        .padding(.top, RecipeCardStyle.descriptorGap)
      } lines: {
        ForEach([112, 88, 136, 104, 92], id: \.self) { (width: CGFloat) in
          PlaceholderBar(font: RecipeCardStyle.lineFont, style: .subheadline, width: width)
        }
      }
    }
    .overlay(alignment: .topTrailing) {
      FavoriteGlyph(isFavorite: false)
        .hidden()
        .overlay { Circle().fill(Palette.placeholder).frame(width: 22, height: 22) }
        .modifier(CardHeartPlacement(inPane: inPane))
    }
  }
}

/// Three suggestions to come, arranged as the loaded ones will be (REC-076, REC-077).
private struct SuggestionPlaceholders: View {
  let contentWidth: CGFloat

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize

  private struct Place: Identifiable {
    let id: Int
  }

  var body: some View {
    SuggestionGroup(
      items: (0..<3).map(Place.init),
      arrangement: BuySuggestions.arrangement(contentWidth: contentWidth, size: dynamicTypeSize)
    ) { _, arrangement in
      suggestion(arrangement)
        .background(Palette.panel, in: RoundedRectangle(cornerRadius: RecipeCardStyle.buyCorner))
    }
  }

  @ViewBuilder
  private func suggestion(_ arrangement: BuySuggestions.Arrangement) -> some View {
    switch arrangement {
    case .tiles:
      SuggestionTile { icon(RecipeCardStyle.buyIconSide) } words: { words }
    case .rows:
      SuggestionRow {
        icon(RecipeCardStyle.buyBareIconSide)
      } name: {
        PlaceholderBar(font: RecipeCardStyle.buyRowNameFont, style: .callout, width: 86)
      } note: {
        PlaceholderBar(font: RecipeCardStyle.buyRowNoteFont, style: .footnote, width: 92)
      }
    case .largeRows:
      SuggestionLargeRow { icon(RecipeCardStyle.buyLargeIconSide) } words: { words }
    }
  }

  private func icon(_ side: CGFloat) -> some View {
    RoundedRectangle(cornerRadius: side * IngredientTileStyle.iconCornerRatio)
      .fill(Palette.placeholder)
      .frame(width: side, height: side)
  }

  private var words: some View {
    VStack(alignment: .leading, spacing: 0) {
      PlaceholderBar(font: RecipeCardStyle.buyNameFont, style: .subheadline, width: 78)
      PlaceholderBar(font: RecipeCardStyle.buyNoteFont, style: .caption1, width: 90)
    }
  }
}

#Preview("Loading, light") { CatalogLoadingView().preferredColorScheme(.light) }
#Preview("Loading, dark") { CatalogLoadingView().preferredColorScheme(.dark) }
