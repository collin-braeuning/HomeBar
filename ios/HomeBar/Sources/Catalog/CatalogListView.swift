import ComposableArchitecture
import SwiftUI

struct CatalogListView: View {
  let store: StoreOf<CatalogFeature>

  var body: some View {
    Group {
      // The split view shows the other states in place of this list.
      if case .loaded(let recipes) = store.status {
        ScrollView {
          LazyVStack(alignment: .leading, spacing: 12) {
            if store.pantryNotice {
              // With an owned set the groups are still showing, only possibly old.
              let stale = store.owned != nil
              Text(stale ? Copy.Match.pantryStale : Copy.Match.pantryUnreadable)
                .font(.callout)
                .foregroundStyle(Palette.quietInk)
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
                  .foregroundStyle(Palette.quietInk)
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
      }
    }
    .navigationTitle(Copy.Destination.recipes)
    .toolbar {
      ToolbarItem(placement: .topBarTrailing) {
        FavoritesFilterToggle(isOn: store.favoritesOnly) { store.send(.favoritesFilterToggled) }
      }
    }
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
        recipe: recipe, ingredients: store.ingredients, unit: store.unit, nearMiss: nearMiss,
        isSelected: CatalogSplit.isMarked(
          recipe.id, selected: store.selectedRecipeID, showsTwoPanes: store.showsTwoPanes
        )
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
          Text(Copy.Match.finishes(bottle.readyUnlocks)).font(.callout).foregroundStyle(Palette.quietInk)
        }
        .accessibilityElement(children: .combine)
      }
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
