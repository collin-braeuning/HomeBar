import ComposableArchitecture
import SwiftUI

struct CatalogListView: View {
  let store: StoreOf<CatalogFeature>

  var body: some View {
    NavigationStack {
      Group {
        switch store.status {
        case .loading:
          // Labelled so VoiceOver announces the wait. A bare ProgressView reads as
          // nothing at all, which is indistinguishable from an empty screen.
          ProgressView()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .accessibilityLabel("Loading recipes")
        case .loaded(let recipes):
          ScrollView {
            LazyVStack(spacing: 12) {
              ForEach(recipes) { recipe in
                Button { store.send(.select(recipe.id)) } label: {
                  RecipeCardView(recipe: recipe, ingredients: store.ingredients)
                }
                .buttonStyle(.plain)
              }
            }
            .scrollTargetLayout()
            .padding()
          }
          .scrollPosition(id: scrolledID)
        case .empty:
          CatalogEmptyView()
        case .failed:
          CatalogErrorView()
        }
      }
      .navigationTitle("Recipes")
      // The list stays in the stack beneath the pushed detail, so its scroll position
      // survives the round trip (FR-009). Driven by `selectedRecipe`, never the raw id.
      .navigationDestination(item: selectedRecipe) { RecipeDetailView(recipe: $0, ingredients: store.ingredients) }
    }
    .onAppear { store.send(.onAppear) }
  }

  private var scrolledID: Binding<Recipe.ID?> {
    Binding(get: { store.scrolledID }, set: { store.send(.scrolled($0)) })
  }

  private var selectedRecipe: Binding<Recipe?> {
    Binding(
      get: { store.selectedRecipe },
      set: { if $0 == nil { store.send(.deselect) } }
    )
  }
}

/// All text here wraps: no `lineLimit`, no fixed heights, so content grows with Dynamic
/// Type up to the largest accessibility size (FR-014).
struct RecipeCardView: View {
  let recipe: Recipe
  let ingredients: IdentifiedArrayOf<Ingredient>

  var body: some View {
    VStack(alignment: .leading, spacing: 8) {
      Text(recipe.name).font(.headline)
      Text(recipe.descriptor).font(.subheadline).foregroundStyle(.secondary)
      VStack(alignment: .leading, spacing: 4) {
        ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
          Text(line.displayText(in: ingredients)).font(.callout)
        }
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding()
    .background(.background.secondary, in: RoundedRectangle(cornerRadius: 12))
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(recipe.accessibilityLabel(in: ingredients))
  }
}

extension RecipeIngredientLine {
  /// `[measure] [name] [preparation]`, space-joined, each omitted when absent: never a
  /// dash, an empty slot, or "null". The name is the resolved catalog entry's, never the
  /// line's own (FR-006). Reproduces v1's strings: `60 ml Bourbon`, `Orange peel`.
  func displayText(in ingredients: IdentifiedArrayOf<Ingredient>) -> String {
    // The decoder skips any recipe naming an ingredient it cannot resolve, so a miss here is a
    // programming error, not data. Fail loudly rather than render "60 ml" with no ingredient
    // (the gap FR-006 rules out); Android's `getValue` fails the same way.
    guard let name = ingredients[id: ingredientId]?.name else {
      preconditionFailure("recipe line \(ingredientId) has no catalog ingredient")
    }
    return [measure, name, preparation]
      .compactMap { $0 }
      .joined(separator: " ")
  }
}

extension Recipe {
  func accessibilityLabel(in ingredients: IdentifiedArrayOf<Ingredient>) -> String {
    let list = self.ingredients.map { $0.displayText(in: ingredients) }
      .formatted(.list(type: .and))
    return "\(name). \(descriptor). Ingredients: \(list)."
  }
}

#Preview {
  CatalogListView(
    store: Store(initialState: CatalogFeature.State()) { CatalogFeature() }
  )
}
