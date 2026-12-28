import ComposableArchitecture
import SwiftUI

struct CatalogListView: View {
  let store: StoreOf<CatalogFeature>

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize
  /// The list's width less its edges, which decides how the suggestions sit (REC-076).
  @State private var contentWidth: CGFloat = 0

  var body: some View {
    Group {
      // The split view shows the other states in place of this list.
      if case .loaded(let recipes) = store.status {
        ScrollView {
          LazyVStack(alignment: .leading, spacing: RecipeCardStyle.listGap) {
            if store.pantryNotice {
              // With an owned set the groups are still showing, only possibly old.
              PantryNotice(kind: store.owned == nil ? .unreadable : .stale)
            }
            if let match = store.match {
              if store.owned?.isEmpty == true {
                PantryNotice(kind: .nothingMarked)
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
          .padding(RecipeCardStyle.screenEdge)
        }
        .onGeometryChange(for: CGFloat.self) {
          $0.size.width - 2 * RecipeCardStyle.screenEdge
        } action: {
          contentWidth = $0
        }
      }
    }
    // The page color, not the sidebar's material, beside a recipe (REC-078).
    .containerBackground(Palette.page, for: .navigation)
    .navigationTitle(Copy.Destination.recipes)
    .toolbar {
      ToolbarItem(placement: .topBarTrailing) {
        FavoritesFilterToggle(isOn: store.favoritesOnly) { store.send(.favoritesFilterToggled) }
      }
    }
  }

  private func header(_ title: String) -> some View {
    Text(title)
      .font(RecipeCardStyle.headingFont)
      .padding(.top, RecipeCardStyle.headingTopGap)
      .accessibilityAddTraits(.isHeader)
  }

  private func row(_ recipe: Recipe, nearMiss: NearMiss?) -> some View {
    Button { store.send(.select(recipe.id)) } label: {
      RecipeCardView(
        recipe: recipe, ingredients: store.ingredients, unit: store.unit, nearMiss: nearMiss,
        isSelected: CatalogSplit.isMarked(
          recipe.id, selected: store.selectedRecipeID, showsTwoPanes: store.showsTwoPanes
        ),
        inPane: store.showsTwoPanes
      )
    }
    .buttonStyle(.plain)
    // Over the card, not in its label: the card speaks as one element, which would hide it.
    .overlay(alignment: .topTrailing) { heart(recipe) }
  }

  @ViewBuilder
  private func heart(_ recipe: Recipe) -> some View {
    let button = RowFavoriteButton(
      recipeName: recipe.name, isFavorite: store.favorites.contains(recipe.id),
      shades: recipe.look.shades
    ) {
      store.send(.favoriteTapped(recipe.id))
    }
    if dynamicTypeSize.isAccessibilitySize {
      button.padding(RecipeCardStyle.largeTextHeartInset)
    } else {
      button
        .centredOnCardTitleLine(inPane: store.showsTwoPanes)
        // The card's own inset, so the line above falls where the name's first line does.
        .padding(.top, RecipeCardStyle.inset)
        .padding(.trailing, RecipeCardStyle.heartTrailing)
    }
  }

  /// "Worth buying next": hidden when the engine has nothing to suggest (REC-011).
  @ViewBuilder
  private func nextBottles(_ bottles: [NextBottle]) -> some View {
    if !bottles.isEmpty {
      header(Copy.Match.nextBottleHeader)
      BuySuggestions(
        suggestions: bottles.compactMap { bottle in
          store.ingredients[id: bottle.ingredientId].map {
            BuySuggestions.Suggestion(ingredient: $0, finishes: bottle.readyUnlocks)
          }
        },
        contentWidth: contentWidth
      )
    }
  }
}

#Preview {
  NavigationStack {
    CatalogListView(
      store: Store(initialState: CatalogFeature.State()) { CatalogFeature() }
    )
  }
}
