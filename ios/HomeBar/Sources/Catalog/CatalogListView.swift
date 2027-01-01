import ComposableArchitecture
import SwiftUI

struct CatalogListView: View {
  let store: StoreOf<CatalogFeature>

  /// The list's width less its edges, which decides how the suggestions sit (REC-076).
  @State private var contentWidth: CGFloat = 0
  @State private var position = ScrollPosition(edge: .top)
  @Environment(\.announcementPoster) private var poster

  var body: some View {
    Group {
      // The split view shows the empty and error states in place of this list.
      if case .loading = store.status {
        CatalogLoadingView(inPane: store.showsTwoPanes)
      } else if case .loaded(let recipes) = store.status {
        ScrollView {
          LazyVStack(alignment: .leading, spacing: RecipeCardStyle.listGap, pinnedViews: .sectionHeaders) {
            Section {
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
            switch store.state.nothingListed {
            case .noFavorites: EmptyFavoritesView()
            case .noMatches: NoMatchingRecipesView { store.send(.filtersCleared) }
            case nil: EmptyView()
            }
            } header: {
              // Pinned inside the scroll view, as on the Ingredients screen (#36).
              if let text = store.state.narrowingText {
                NarrowingLine(text: text) { store.send(.filtersCleared) }
                  .padding(.horizontal, -RecipeCardStyle.screenEdge)
              }
            }
          }
          .padding([.horizontal, .bottom], RecipeCardStyle.screenEdge)
          .padding(.top, store.state.narrowingText == nil ? RecipeCardStyle.screenEdge : 0)
        }
        .scrollPosition($position)
        // Under the title (REC-096), and part of this column, not of the split view.
        .searchable(
          text: Binding(get: { store.search }, set: { store.send(.searchChanged($0)) }),
          placement: .navigationBarDrawer(displayMode: .always),
          prompt: Copy.Filters.listSearchPrompt
        )
        // The Filter button stays while the person types.
        .searchPresentationToolbarBehavior(.avoidHidingContent)
        // What was found is on screen (REC-095).
        .onChange(of: store.listTopRequest) { position.scrollTo(edge: .top) }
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
      // Only over a loaded list (REC-006).
      if case .loaded = store.status {
        ToolbarItem(placement: .topBarTrailing) {
          FilterButton(count: store.filter.count) { store.send(.filtersOpened) }
        }
      }
    }
    // On the screen, not the line, which is created by the very change to announce (PAN-018).
    .onChange(of: store.state.narrowingText) { _, text in
      if let text { poster.post(ScreenAnnouncement(text: text, politeness: .standard)) }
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

  private func heart(_ recipe: Recipe) -> some View {
    RowFavoriteButton(
      recipeName: recipe.name, isFavorite: store.favorites.contains(recipe.id),
      shades: recipe.look.shades
    ) {
      store.send(.favoriteTapped(recipe.id))
    }
    .modifier(CardHeartPlacement(inPane: store.showsTwoPanes))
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
