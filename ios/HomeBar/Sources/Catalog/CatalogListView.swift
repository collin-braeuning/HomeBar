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
            LazyVStack(alignment: .leading, spacing: 12) {
              if store.pantryNotice {
                // With an owned set the groups are still showing, only possibly old.
                let stale = store.owned != nil
                Text(stale ? Copy.Match.pantryStale : Copy.Match.pantryUnreadable)
                  .font(.callout)
                  .foregroundStyle(.secondary)
                  .onAppear {
                    AccessibilityNotification.Announcement(
                      stale
                        ? Copy.Match.pantryStaleAnnouncement
                        : Copy.Match.pantryUnreadableAnnouncement
                    )
                    .post()
                  }
              }
              if let match = store.match {
                if store.owned?.isEmpty == true {
                  Text(Copy.Match.emptyPantryNote)
                    .font(.callout)
                    .foregroundStyle(.secondary)
                }
                // Over the whole catalog, whatever the filter shows.
                nextBottles(match.nextBottles)
                ForEach(store.state.visibleGroups(of: match), id: \.group) { visible in
                  header(Copy.Match.header(for: visible.group))
                  ForEach(visible.results, id: \.recipeId) { result in
                    if let recipe = recipes[id: result.recipeId] {
                      row(recipe, nearMiss: store.state.nearMiss(for: result))
                    }
                  }
                }
              } else {
                ForEach(store.state.listedRecipes) { recipe in row(recipe, nearMiss: nil) }
              }
              if store.state.showsEmptyFavorites {
                EmptyFavoritesView()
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
      .toolbar {
        if case .loaded = store.status {
          ToolbarItem(placement: .topBarTrailing) {
            FavoritesFilterToggle(isOn: store.favoritesOnly) { store.send(.favoritesFilterToggled) }
          }
        }
      }
      // The list stays in the stack beneath the pushed detail, so its scroll position
      // survives the round trip (REC-017). Driven by `selectedRecipe`, never the raw id.
      .navigationDestination(item: selectedRecipe) { recipe in
        CatalogDetailView(store: store, recipe: recipe)
      }
    }
    .onAppear { store.send(.onAppear) }
    .task { await store.send(.observePantry).finish() }
    .task { await store.send(.observePreferences).finish() }
  }

  private func header(_ title: String) -> some View {
    Text(title)
      .font(.title3.weight(.semibold))
      .padding(.top, 8)
      .accessibilityAddTraits(.isHeader)
  }

  private func row(_ recipe: Recipe, nearMiss: NearMiss?) -> some View {
    Button { store.send(.select(recipe.id)) } label: {
      RecipeCardView(
        recipe: recipe, ingredients: store.ingredients, unit: store.unit, nearMiss: nearMiss
      )
    }
    .buttonStyle(.plain)
    // Over the card, not in its label: the card speaks as one element, which would hide it.
    .overlay(alignment: .topTrailing) {
      RowFavoriteButton(recipeName: recipe.name, isFavorite: store.favorites.contains(recipe.id)) {
        store.send(.favoriteTapped(recipe.id))
      }
      .centredOnCardTitleLine()
      // The card's own padding, so the line above falls where the name's first line does.
      .padding()
    }
  }

  /// "Worth buying next": hidden when the engine has nothing to suggest (REC-011).
  @ViewBuilder
  private func nextBottles(_ bottles: [NextBottle]) -> some View {
    if !bottles.isEmpty {
      header(Copy.Match.nextBottleHeader)
      ForEach(bottles, id: \.ingredientId) { bottle in
        HStack {
          Text(store.state.ingredientName(bottle.ingredientId)).font(.body)
          Spacer()
          Text(Copy.Match.finishes(bottle.readyUnlocks)).font(.callout).foregroundStyle(.secondary)
        }
        .accessibilityElement(children: .combine)
      }
    }
  }

  private var selectedRecipe: Binding<Recipe?> {
    Binding(
      get: { store.selectedRecipe },
      set: { if $0 == nil { store.send(.deselect) } }
    )
  }
}

/// The pushed detail. A view of its own so that its body, not the destination closure, reads the
/// store: a change of unit then redraws the screen it was made on.
private struct CatalogDetailView: View {
  let store: StoreOf<CatalogFeature>
  let recipe: Recipe

  var body: some View {
    RecipeDetailView(
      recipe: recipe, ingredients: store.ingredients, owned: store.owned,
      match: store.match.flatMap { $0.group(of: recipe.id) },
      unit: Binding(get: { store.unit }, set: { store.send(.unitChosen($0)) }),
      isFavorite: store.favorites.contains(recipe.id),
      tapFavorite: { store.send(.favoriteTapped(recipe.id)) },
      tapSource: { store.send(.sourceTapped) },
      quantity: store.quantity,
      decreaseQuantity: { store.send(.quantityDecreased) },
      increaseQuantity: { store.send(.quantityIncreased) }
    )
  }
}

#Preview {
  CatalogListView(
    store: Store(initialState: CatalogFeature.State()) { CatalogFeature() }
  )
}
