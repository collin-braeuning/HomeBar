import ComposableArchitecture
import SwiftUI

/// All text here wraps: no `lineLimit`, no fixed heights, so content grows with Dynamic
/// Type up to the largest accessibility size (REC-021). The card takes its drink's shades and is
/// the same size and strength whether or not the drink can be made (REC-074, REC-075).
struct RecipeCardView: View {
  let recipe: Recipe
  let ingredients: IdentifiedArrayOf<Ingredient>
  var unit = DisplayUnit.standard
  /// Shown as "Needs ..." on a near-miss row; `nil` everywhere else.
  var nearMiss: NearMiss?
  /// The recipe showing beside the list.
  var isSelected = false
  /// The list beside a recipe, where the card is narrower.
  var inPane = false

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize

  var body: some View {
    let shades = recipe.look.shades
    let shape = RoundedRectangle(cornerRadius: RecipeCardStyle.corner)

    RecipeCardFrame(inPane: inPane, header: shades.color(\.header), fill: shades.color(\.card)) {
      DrinkDrawing(look: recipe.look)
    } words: {
      words(shades).foregroundStyle(shades.color(\.text))
    }
    // An outline as well as the trait, so color is not the only mark. Drawn over the card, so
    // selecting moves nothing.
    .overlay {
      if isSelected {
        shape.strokeBorder(shades.color(\.strong), lineWidth: RecipeCardStyle.outlineWidth)
      }
    }
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(
      [recipe.accessibilityLabel(in: ingredients, unit: unit), nearMiss.map { "\(Copy.Match.needs($0))." }]
        .compactMap { $0 }.joined(separator: " ")
    )
    .accessibilityAddTraits(isSelected ? .isSelected : [])
  }

  /// `nil` at an accessibility text size, where the drawing gives way to the words (REC-077).
  static func sideWidth(inPane: Bool, size: DynamicTypeSize) -> CGFloat? {
    size.isAccessibilitySize ? nil : RecipeCardStyle.sideWidth(inPane: inPane)
  }

  private func words(_ shades: Shades) -> some View {
    RecipeCardWords {
      Text(recipe.name).font(RecipeCardStyle.titleFont(inPane: inPane))
    } summary: {
      Text(recipe.descriptor)
        .font(RecipeCardStyle.descriptorFont)
        .foregroundStyle(shades.color(\.quietText))
        .padding(.top, RecipeCardStyle.descriptorGap)
      if let nearMiss {
        Text(Copy.Match.needs(nearMiss))
          .font(RecipeCardStyle.needsFont)
          .foregroundStyle(shades.color(\.strong))
          .padding(.top, RecipeCardStyle.needsGap)
      }
    } lines: {
      let base = MeasureFormatter.base(lines: recipe.ingredients)
      ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
        Text(line.asOnCard.cardText(in: ingredients, unit: unit, base: base))
          .font(RecipeCardStyle.lineFont)
      }
    }
  }
}

/// The card's layout: the drawing on its block beside the words. A loading list's placeholder
/// takes it too, so that the two can't drift apart (REC-087).
struct RecipeCardFrame<Art: View, Words: View>: View {
  let inPane: Bool
  /// The block behind the drawing.
  let header: Color
  let fill: Color
  @ViewBuilder let art: Art
  @ViewBuilder let words: Words

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize

  var body: some View {
    let sideWidth = RecipeCardView.sideWidth(inPane: inPane, size: dynamicTypeSize)
    let drawingWidth = (sideWidth ?? 0) * RecipeCardStyle.drawingRatio
    // The drawing's height, with the room a leaf tip takes above it, and as much below so that
    // it stays centred.
    let drawingRoom =
      drawingWidth * (DrinkDrawing.grid.height + 2 * DrinkDrawing.headroom) / DrinkDrawing.grid.width

    words
      .padding(RecipeCardStyle.inset)
      .frame(maxWidth: .infinity, alignment: .leading)
      .padding(.leading, sideWidth ?? 0)
      .frame(minHeight: drawingRoom)
      .overlay(alignment: .leading) {
        if let sideWidth {
          art
            .frame(width: drawingWidth)
            .frame(width: sideWidth)
        }
      }
      .background(alignment: .leading) { header.frame(width: sideWidth ?? 0) }
      .background(fill)
      .clipShape(RoundedRectangle(cornerRadius: RecipeCardStyle.corner))
  }
}

/// The card's text: the name, what sums the drink up, and its ingredient lines.
struct RecipeCardWords<Name: View, Summary: View, Lines: View>: View {
  @ViewBuilder let name: Name
  @ViewBuilder let summary: Summary
  @ViewBuilder let lines: Lines

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize

  var body: some View {
    VStack(alignment: .leading, spacing: 0) {
      title
      summary
      VStack(alignment: .leading, spacing: 0) { lines }
        .padding(.top, RecipeCardStyle.linesGap)
    }
  }

  /// The name, clear of the heart the list lays over the card: beside it, or under it at an
  /// accessibility text size.
  @ViewBuilder
  private var title: some View {
    // The hidden glyph holds the heart's room at whatever size it is drawn.
    let room = FavoriteGlyph(isFavorite: false).hidden()
    if dynamicTypeSize.isAccessibilitySize {
      VStack(alignment: .leading, spacing: 0) {
        room.padding(.top, RecipeCardStyle.largeTextHeartInset - RecipeCardStyle.inset)
        name
      }
    } else {
      HStack(alignment: .top) {
        name
        Spacer(minLength: 0)
        // The width, not the height: the row stays as tall as the name. The heart reaches into
        // the card's inset.
        room.frame(height: 0)
          .padding(.trailing, RecipeCardStyle.heartTrailing - RecipeCardStyle.inset)
      }
    }
  }
}

/// Where the list lays a heart over a card's top trailing corner.
struct CardHeartPlacement: ViewModifier {
  let inPane: Bool

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize

  func body(content: Content) -> some View {
    if dynamicTypeSize.isAccessibilitySize {
      content.padding(RecipeCardStyle.largeTextHeartInset)
    } else {
      content
        .centredOnCardTitleLine(inPane: inPane)
        // The card's own inset, so the line above falls where the name's first line does.
        .padding(.top, RecipeCardStyle.inset)
        .padding(.trailing, RecipeCardStyle.heartTrailing)
    }
  }
}

extension View {
  /// For what the list lays over a card's trailing edge: centres it on the first line of the
  /// name, whichever of the two is taller, without changing its size or tap target.
  func centredOnCardTitleLine(inPane: Bool) -> some View {
    // A blank line in the name's font is exactly as tall as the name's first line.
    Text(verbatim: " ")
      .font(RecipeCardStyle.titleFont(inPane: inPane))
      .hidden()
      .accessibilityHidden(true)
      .overlay(alignment: .trailing) { fixedSize() }
  }
}

extension RecipeIngredientLine {
  /// The line as a card shows and speaks it: by its own ingredient alone, without the others it
  /// accepts (REC-018).
  var asOnCard: RecipeIngredientLine {
    var line = self
    line.alternatives = []
    return line
  }

  /// `<brand> suggested`, for the brands the line's choices name, or `nil` when none does (REC-089).
  var brandSuggestion: String? {
    let brands = choices.compactMap(\.brand)
    return brands.isEmpty ? nil : Copy.Match.brandSuggested(MeasureFormatter.choiceText(brands))
  }

  /// `[measure] [names] [preparation]`, space-joined, each omitted when absent: never a
  /// dash, an empty slot, or "null". The measure comes from `MeasureFormatter` in `unit`, and
  /// `base` is the recipe's, used for parts. In ml: `60 ml Bourbon`, `Orange peel`. A count can
  /// make the last word plural (UNT-023): `2 Sugar cubes`, `3 Cocktail cherries`.
  func displayText(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit, base: Int?, quantity: Int = 1
  ) -> String {
    let measure = MeasureFormatter.text(line: self, unit: unit, base: base, quantity: quantity)
    return joined(measure, in: ingredients, quantity: quantity)
  }

  /// The line as a card shows it, with its measure in the stronger weight.
  func cardText(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit, base: Int?
  ) -> AttributedString {
    var text = AttributedString(displayText(in: ingredients, unit: unit, base: base))
    if let measure = MeasureFormatter.text(line: self, unit: unit, base: base, quantity: 1),
      let range = text.range(of: measure, options: .anchored) {
      text[range].font = RecipeCardStyle.measureFont
    }
    return text
  }

  /// The same line as assistive technology reads it: `60 milliliters Bourbon`.
  func spokenText(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit, base: Int?, quantity: Int = 1
  ) -> String {
    let measure = MeasureFormatter.spoken(line: self, unit: unit, base: base, quantity: quantity)
    return joined(measure, in: ingredients, quantity: quantity)
  }

  /// The names are the line's choices (CAT-072), from the resolved catalog entries, never the line's
  /// own (CAT-028, CAT-034).
  private func joined(
    _ measure: String?, in ingredients: IdentifiedArrayOf<Ingredient>, quantity: Int
  ) -> String {
    // The decoder skips any recipe naming an ingredient it cannot resolve, so a miss here is a
    // programming error, not data. Fail loudly rather than render "60 ml" with no ingredient
    // (the gap CAT-034 rules out); Android's `checkNotNull` fails the same way.
    let names = choices.map { choice in
      guard let name = ingredients[id: choice.ingredientId]?.name else {
        // No id: a crash report carries this text (SHL-058).
        preconditionFailure("a recipe line has no catalog ingredient")
      }
      // A count's plural is on the preparation when there is one, else on every name (UNT-023).
      return preparation == nil ? MeasureFormatter.pluralized(name, of: self, quantity: quantity) : name
    }
    let text = [measure, MeasureFormatter.choiceText(names), preparation]
      .compactMap { $0 }
      .joined(separator: " ")
    return preparation == nil ? text : MeasureFormatter.pluralized(text, of: self, quantity: quantity)
  }
}

extension Recipe {
  func accessibilityLabel(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit
  ) -> String {
    let base = MeasureFormatter.base(lines: self.ingredients)
    let list = self.ingredients.map { $0.asOnCard.spokenText(in: ingredients, unit: unit, base: base) }
      .formatted(.list(type: .and))
    return "\(name). \(descriptor). Ingredients: \(list)."
  }
}

private struct RecipeCardPreview: View {
  private let catalog = try? CatalogClient.liveValue.load()

  var body: some View {
    if let catalog, let recipe = catalog.recipes.first(where: { $0.name == "Negroni" }) {
      let ingredients = IdentifiedArray(uniqueElements: catalog.ingredients)
      ScrollView {
        VStack(spacing: RecipeCardStyle.listGap) {
          RecipeCardView(recipe: recipe, ingredients: ingredients)
          RecipeCardView(recipe: recipe, ingredients: ingredients, nearMiss: .one("Campari"))
          RecipeCardView(recipe: recipe, ingredients: ingredients, isSelected: true, inPane: true)
          RecipeCardView(recipe: recipe, ingredients: ingredients)
            .environment(\.dynamicTypeSize, .accessibility3)
        }
        .padding()
      }
      .background(Palette.page)
    }
  }
}

#Preview("Cards, light") { RecipeCardPreview().preferredColorScheme(.light) }
#Preview("Cards, dark") { RecipeCardPreview().preferredColorScheme(.dark) }
