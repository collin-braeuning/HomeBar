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
                  RecipeCardView(recipe: recipe)
                }
                .buttonStyle(.plain)
              }
            }
            .padding()
          }
        case .empty:
          CatalogEmptyView()
        case .failed:
          CatalogErrorView()
        }
      }
      .navigationTitle("Recipes")
      // The list stays in the stack beneath the pushed detail, so its scroll position
      // survives the round trip (FR-009). Driven by `selectedRecipe`, never the raw id.
      .navigationDestination(item: selectedRecipe) { RecipeDetailView(recipe: $0) }
    }
    .onAppear { store.send(.onAppear) }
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

  var body: some View {
    VStack(alignment: .leading, spacing: 8) {
      Text(recipe.name).font(.headline)
      Text(recipe.descriptor).font(.subheadline).foregroundStyle(.secondary)
      VStack(alignment: .leading, spacing: 4) {
        ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, ingredient in
          Text(ingredient.displayText).font(.callout)
        }
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding()
    .background(.background.secondary, in: RoundedRectangle(cornerRadius: 12))
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(recipe.accessibilityLabel)
  }
}

extension IngredientEntry {
  /// A null measure is a bare name: never a dash, an empty slot, or "null" (T022).
  var displayText: String {
    measure.map { "\($0) \(name)" } ?? name
  }
}

extension Recipe {
  var accessibilityLabel: String {
    let list = ingredients.map(\.displayText).formatted(.list(type: .and))
    return "\(name). \(descriptor). Ingredients: \(list)."
  }
}

#Preview {
  CatalogListView(
    store: Store(initialState: CatalogFeature.State()) { CatalogFeature() }
  )
}
