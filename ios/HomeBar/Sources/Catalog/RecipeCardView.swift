import ComposableArchitecture
import SwiftUI

/// All text here wraps: no `lineLimit`, no fixed heights, so content grows with Dynamic
/// Type up to the largest accessibility size (REC-021).
struct RecipeCardView: View {
  let recipe: Recipe
  let ingredients: IdentifiedArrayOf<Ingredient>
  var unit = DisplayUnit.standard
  /// Shown as "Needs ..." on a near-miss row; `nil` everywhere else.
  var nearMiss: NearMiss?
  /// The recipe showing beside the list.
  var isSelected = false

  var body: some View {
    VStack(alignment: .leading, spacing: 8) {
      HStack(alignment: .top) {
        Text(recipe.name).font(.headline)
        Spacer(minLength: 0)
        // Holds the width, not the height, of the heart the list lays over the card, at
        // whatever size it is drawn: the row stays as tall as the name.
        FavoriteGlyph(isFavorite: false).hidden().frame(height: 0)
      }
      Text(recipe.descriptor).font(.subheadline).foregroundStyle(.secondary)
      if let nearMiss { Text(Copy.Match.needs(nearMiss)).font(.callout.weight(.medium)) }
      VStack(alignment: .leading, spacing: 4) {
        let base = MeasureFormatter.base(lines: recipe.ingredients)
        ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
          Text(line.displayText(in: ingredients, unit: unit, base: base)).font(.callout)
        }
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding()
    .background(.background.secondary, in: RoundedRectangle(cornerRadius: 12))
    // An outline as well as the trait, so color is not the only mark. Drawn over the card, so
    // selecting moves nothing.
    .overlay {
      if isSelected {
        RoundedRectangle(cornerRadius: 12).strokeBorder(Color.accentColor, lineWidth: 3)
      }
    }
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(
      [recipe.accessibilityLabel(in: ingredients, unit: unit), nearMiss.map { "\(Copy.Match.needs($0))." }]
        .compactMap { $0 }.joined(separator: " ")
    )
    .accessibilityAddTraits(isSelected ? .isSelected : [])
  }
}

extension View {
  /// For what the list lays over a card's trailing edge: centres it on the first line of the
  /// name, whichever of the two is taller, without changing its size or tap target.
  func centredOnCardTitleLine() -> some View {
    // A blank line in the name's font is exactly as tall as the name's first line.
    Text(verbatim: " ")
      .font(.headline)
      .hidden()
      .accessibilityHidden(true)
      .overlay(alignment: .trailing) { fixedSize() }
  }
}

extension RecipeIngredientLine {
  /// `[measure] [name] [preparation]`, space-joined, each omitted when absent: never a
  /// dash, an empty slot, or "null". The measure comes from `MeasureFormatter` in `unit`, and
  /// `base` is the recipe's, used for parts. In ml: `60 ml Bourbon`, `Orange peel`. For more
  /// than one drink a count written as 1 is plural: `2 Sugar cubes`.
  func displayText(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit, base: Int?, quantity: Int = 1
  ) -> String {
    let measure = MeasureFormatter.text(line: self, unit: unit, base: base, quantity: quantity)
    return joined(measure, in: ingredients, quantity: quantity)
  }

  /// The same line as assistive technology reads it: `60 milliliters Bourbon`.
  func spokenText(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit, base: Int?, quantity: Int = 1
  ) -> String {
    let measure = MeasureFormatter.spoken(line: self, unit: unit, base: base, quantity: quantity)
    return joined(measure, in: ingredients, quantity: quantity)
  }

  /// The name is the resolved catalog entry's, never the line's own (CAT-028, CAT-034).
  private func joined(
    _ measure: String?, in ingredients: IdentifiedArrayOf<Ingredient>, quantity: Int
  ) -> String {
    // The decoder skips any recipe naming an ingredient it cannot resolve, so a miss here is a
    // programming error, not data. Fail loudly rather than render "60 ml" with no ingredient
    // (the gap CAT-034 rules out); Android's `getValue` fails the same way.
    guard let name = ingredients[id: ingredientId]?.name else {
      preconditionFailure("recipe line \(ingredientId) has no catalog ingredient")
    }
    let text = [measure, name, preparation]
      .compactMap { $0 }
      .joined(separator: " ")
    // The last word of the text is the preparation's, or the name's when there is none.
    return MeasureFormatter.pluralizes(self, quantity: quantity)
      ? MeasureFormatter.plural(text) : text
  }
}

extension Recipe {
  func accessibilityLabel(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit
  ) -> String {
    let base = MeasureFormatter.base(lines: self.ingredients)
    let list = self.ingredients.map { $0.spokenText(in: ingredients, unit: unit, base: base) }
      .formatted(.list(type: .and))
    return "\(name). \(descriptor). Ingredients: \(list)."
  }
}
