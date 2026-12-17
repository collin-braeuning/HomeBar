import SwiftUI

/// One recipe in full. Text wraps with Dynamic Type; nothing here has a fixed height.
///
/// VoiceOver reads: the name (as a heading), the descriptor, then each ingredient as one
/// element ("2 oz Gin"), then each step as one element ("Step 1. ..."). Decorative
/// numerals are folded into the step's label rather than read as separate elements.
struct RecipeDetailView: View {
  let recipe: Recipe

  var body: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 24) {
        VStack(alignment: .leading, spacing: 4) {
          Text(recipe.name)
            .font(.largeTitle.weight(.bold))
            .accessibilityAddTraits(.isHeader)
          Text(recipe.descriptor)
            .font(.title3)
            .foregroundStyle(.secondary)
        }
        // Deliberately not combined. Merging these would fold the descriptor into the
        // heading element, so VoiceOver's Headings rotor would read the descriptor as part
        // of the heading. Android keeps `heading()` on the name alone for the same reason.

        section("Ingredients") {
          ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, ingredient in
            Text(ingredient.displayText)
              .font(.body)
              .frame(maxWidth: .infinity, alignment: .leading)
          }
        }

        // A build-in-glass drink has no steps: omit the header with the body, so the
        // screen never shows a title over nothing.
        if !recipe.steps.isEmpty {
          section("Steps") {
            ForEach(Array(recipe.steps.enumerated()), id: \.offset) { index, step in
              HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text("\(index + 1).")
                  .font(.body.weight(.semibold))
                  .foregroundStyle(.secondary)
                Text(step).font(.body)
              }
              .frame(maxWidth: .infinity, alignment: .leading)
              .accessibilityElement(children: .ignore)
              .accessibilityLabel("Step \(index + 1). \(step)")
            }
          }
        }
      }
      .padding()
    }
    .navigationBarTitleDisplayMode(.inline)
  }

  private func section<Content: View>(
    _ title: String, @ViewBuilder content: () -> Content
  ) -> some View {
    VStack(alignment: .leading, spacing: 8) {
      Text(title)
        .font(.title2.weight(.semibold))
        .accessibilityAddTraits(.isHeader)
      content()
    }
  }
}

#Preview("With steps") {
  NavigationStack {
    RecipeDetailView(
      recipe: Recipe(
        id: UUID(), name: "Margarita", descriptor: "Bright and salty",
        ingredients: [
          IngredientEntry(name: "Tequila", measure: "2 oz"),
          IngredientEntry(name: "Lime wheel", measure: nil),
        ],
        steps: ["Shake with ice.", "Strain into a salted glass."],
        updatedAt: .distantPast, deletedAt: nil, ownerId: nil))
  }
}

#Preview("Build in glass") {
  NavigationStack {
    RecipeDetailView(
      recipe: Recipe(
        id: UUID(), name: "Negroni", descriptor: "Bitter and bold",
        ingredients: [IngredientEntry(name: "Gin", measure: "1 oz")],
        steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil))
  }
}
