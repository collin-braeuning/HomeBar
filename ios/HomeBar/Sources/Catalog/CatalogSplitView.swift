import ComposableArchitecture
import SwiftUI

/// The split view's decisions, apart from the view so that they can be tested.
enum CatalogSplit {
  /// The column that shows when there is room for one.
  static func compactColumn(hasSelection: Bool) -> NavigationSplitViewColumn {
    hasSelection ? .detail : .sidebar
  }

  /// Whether the system moving to `column` is the person going back from the recipe. It is only
  /// with one column, and a fold or rotation never is: while the width is changing, `isCompact`
  /// and the pane count last reported disagree.
  static func deselects(
    movingTo column: NavigationSplitViewColumn,
    isCompact: Bool,
    showsTwoPanes: Bool,
    hasSelection: Bool
  ) -> Bool {
    column == .sidebar && isCompact && !showsTwoPanes && hasSelection
  }

  /// With one pane no card is marked.
  static func isMarked(_ recipe: Recipe.ID, selected: Recipe.ID?, showsTwoPanes: Bool) -> Bool {
    showsTwoPanes && recipe == selected
  }
}

/// The recipe list beside the selected recipe, or one at a time where there is room for one
/// (`NavigationSplitView`, whose columns clear a hinge themselves). The empty and error states take
/// its place at every width (REC-067). Loading keeps the columns, so that the list arrives where
/// its placeholders were (REC-087).
struct CatalogSplitView: View {
  let store: StoreOf<CatalogFeature>

  /// Read here, outside the split view: a column's own size class can differ from the window's.
  @Environment(\.horizontalSizeClass) private var sizeClass
  /// Set when the recipe's own heart closed it, so the screen reader's focus was in it.
  @State private var promptTakesFocus = false

  var body: some View {
    // A stack, not a `Group`, which would give each branch its own tasks and restart them.
    ZStack {
      switch store.status {
      case .loading, .loaded:
        split
      case .empty:
        alone { CatalogEmptyView() }
      case .failed:
        alone { CatalogErrorView() }
      }
    }
    .onChange(of: sizeClass, initial: true) {
      store.send(.paneCountChanged(twoPanes: sizeClass == .regular))
    }
    .onAppear { store.send(.onAppear) }
    .task { await store.send(.observePantry).finish() }
    .task { await store.send(.observePreferences).finish() }
  }

  private func alone(@ViewBuilder _ state: () -> some View) -> some View {
    NavigationStack {
      state().navigationTitle(Copy.Destination.recipes)
    }
  }

  private var split: some View {
    // Read in the body, so that a change of selection redraws.
    let recipe = store.selectedRecipe
    // On an iPhone Duo (iOS 27.3 simulator) the system back button is sometimes missing after
    // folding closed with a recipe open. A plain NavigationSplitView does it too, and the edge
    // swipe still goes back. Nothing here works around it: recheck on later iOS versions.
    return NavigationSplitView(
      columnVisibility: .constant(.all),
      preferredCompactColumn: compactColumn(hasSelection: recipe != nil)
    ) {
      CatalogListView(store: store)
        .toolbar(removing: .sidebarToggle)
    } detail: {
      if case .loading = store.status {
        // Nothing to choose from yet: the bare page.
        Color.clear.containerBackground(Palette.page, for: .navigation)
      } else if let recipe {
        CatalogDetailView(store: store, recipe: recipe) { promptTakesFocus = true }
          // A different recipe is a different screen, so it starts at its top.
          .id(recipe.id)
          .onAppear { promptTakesFocus = false }
      } else {
        CatalogPromptView(
          takesFocus: promptTakesFocus, focusTaken: { promptTakesFocus = false },
          inPane: store.showsTwoPanes
        )
      }
    }
    .navigationSplitViewStyle(.balanced)
    // On the split view, so that it stays through a change of width or posture (REC-023).
    .sheet(isPresented: sheetShown) { FilterSheetView(store: store) }
  }

  private var sheetShown: Binding<Bool> {
    Binding(
      get: { store.sheet != nil },
      set: { if !$0 { store.send(.sheetDismissed) } }
    )
  }

  private func compactColumn(hasSelection: Bool) -> Binding<NavigationSplitViewColumn> {
    Binding(
      get: { CatalogSplit.compactColumn(hasSelection: hasSelection) },
      set: { column in
        if CatalogSplit.deselects(
          movingTo: column, isCompact: sizeClass == .compact,
          showsTwoPanes: store.showsTwoPanes, hasSelection: store.selectedRecipe != nil
        ) {
          store.send(.deselect)
        }
      }
    )
  }
}

/// The recipe pane's content. A view of its own so that its body, not the column closure, reads
/// the store: a change of unit then redraws the screen it was made on.
private struct CatalogDetailView: View {
  let store: StoreOf<CatalogFeature>
  let recipe: Recipe
  /// The recipe closed by its own heart, which held the screen reader's focus.
  let closedByOwnHeart: () -> Void

  var body: some View {
    RecipeDetailView(
      recipe: recipe, ingredients: store.ingredients, owned: store.owned,
      match: store.match.flatMap { $0.group(of: recipe.id) },
      unit: Binding(get: { store.unit }, set: { store.send(.unitChosen($0)) }),
      isFavorite: store.favorites.contains(recipe.id),
      tapFavorite: {
        store.send(.favoriteTapped(recipe.id))
        if store.selectedRecipeID == nil { closedByOwnHeart() }
      },
      tapSource: { store.send(.sourceTapped) },
      quantity: store.quantity,
      decreaseQuantity: { store.send(.quantityDecreased) },
      increaseQuantity: { store.send(.quantityIncreased) },
      takesFocus: store.showsTwoPanes && store.focusRequest == recipe.id,
      focusTaken: { store.send(.focusTaken) },
      inPane: store.showsTwoPanes
    )
  }
}

#Preview {
  CatalogSplitView(
    store: Store(initialState: CatalogFeature.State()) { CatalogFeature() }
  )
}
