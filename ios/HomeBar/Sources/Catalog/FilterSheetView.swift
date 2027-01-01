import ComposableArchitecture
import SwiftUI

/// The filter sheet (REC-090): Favorites, the liquors, the ingredients with their search, and
/// "Show". In one column, or on two sides of a wide sheet or a hinge (REC-093).
struct FilterSheetView: View {
  let store: StoreOf<CatalogFeature>

  /// What was last open, so the sheet keeps its content while it slides away.
  @State private var last = SheetChoices(choices: RecipeFilter())
  /// On two sides, for the heading beside the top row.
  @State private var topRowHeight: CGFloat = 0
  @FocusState var searching: Bool
  @Environment(\.dynamicTypeSize) var dynamicTypeSize
  @Environment(\.stubbedHingeRegions) private var stubbedRegions
  @Environment(\.announcementPoster) private var poster

  static let edge: CGFloat = 16
  static let spacing = FilterSheetLayout.spacing
  private static let topRowGap: CGFloat = 12
  private static let ingredientsAnchor = "ingredients"

  var body: some View {
    let sheet = store.sheet ?? last
    GeometryReader { proxy in
      let width = max(0, proxy.size.width - 2 * Self.edge)
      // Read in the sheet's own coordinates, which start `edge` before the content does.
      let hinge = HingeBoundary.first(
        in: stubbedRegions ?? proxy.hingeRegions, contentWidth: width, inset: Self.edge
      )
      let layout = FilterSheetLayout.make(
        width: width, hinge: hinge, accessibilitySize: dynamicTypeSize.isAccessibilitySize
      )
      content(sheet, layout)
        .padding(.leading, Self.edge + layout.leading.x)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }
    .background(Palette.page)
    .presentationDetents([.large])
    // The default sheet on an iPad is too narrow for two sides.
    .presentationSizing(.page)
    .onChange(of: store.sheet, initial: true) { _, open in
      if let open { last = open }
    }
    // The button's new number, after a choice (REC-092).
    .onChange(of: Announced(choices: store.sheet?.choices, count: store.state.shownCount)) { old, new in
      if old.choices != nil, new.choices != nil, let count = new.count {
        poster.post(ScreenAnnouncement(text: Copy.Filters.show(count), politeness: .standard))
      }
    }
  }

  private struct Announced: Equatable {
    var choices: RecipeFilter?
    var count: Int?
  }

  @ViewBuilder
  private func content(_ sheet: SheetChoices, _ layout: FilterSheetLayout) -> some View {
    if let trailing = layout.trailing {
      HStack(alignment: .top, spacing: trailing.x - layout.leading.x - layout.leading.width) {
        VStack(spacing: 0) {
          topRow(sheet)
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { topRowHeight = $0 }
          ScrollView {
            VStack(alignment: .leading, spacing: Self.spacing) {
              favoritesRow(sheet)
              liquorGrid(sheet, columns: layout.liquorColumns)
            }
            .padding(.bottom, Self.spacing)
          }
        }
        .frame(width: layout.leading.width)
        VStack(spacing: 0) {
          ingredientScroll(sheet, columns: layout.ingredientColumns) {
            // Laid out as the top row beside it, so the two sides' tops line up (REC-093).
            heading(Copy.Filters.ingredients)
              .frame(minHeight: max(0, topRowHeight - Self.edge - Self.topRowGap), alignment: .leading)
              .padding(.bottom, Self.topRowGap - Self.spacing)
          }
          showButton(sheet)
        }
        .padding(.top, Self.edge)
        .frame(width: trailing.width)
      }
    } else {
      VStack(spacing: 0) {
        topRow(sheet)
        ingredientScroll(sheet, columns: layout.ingredientColumns) {
          favoritesRow(sheet)
          liquorGrid(sheet, columns: layout.liquorColumns)
          heading(Copy.Filters.ingredients).padding(.top, 12)
        }
        showButton(sheet)
      }
      .frame(width: layout.leading.width)
    }
  }

  /// `above`, then the search, which stays in view once the list scrolls, and the ingredients.
  private func ingredientScroll(
    _ sheet: SheetChoices, columns: Int, @ViewBuilder above: () -> some View
  ) -> some View {
    let offered = offeredIngredients(query: sheet.query)
    let before = above()
    return ScrollViewReader { scroll in
      ScrollView {
        LazyVStack(alignment: .leading, spacing: Self.spacing, pinnedViews: .sectionHeaders) {
          before
          Section {
            if offered.isEmpty {
              noIngredients
            } else {
              ForEach(rows(offered, columns: columns), id: \.[0].id) { row in
                tileRow(row, columns: columns) { ingredientTile($0, sheet: sheet) }
              }
            }
          } header: {
            searchField(sheet.query).id(Self.ingredientsAnchor)
          }
        }
        .padding(.bottom, Self.spacing)
      }
      .scrollDismissesKeyboard(.interactively)
      // What is typed and what it finds come above the keyboard.
      .onChange(of: searching) { _, focused in
        if focused { scroll.scrollTo(Self.ingredientsAnchor, anchor: .top) }
      }
      .onChange(of: sheet.query) {
        if searching { scroll.scrollTo(Self.ingredientsAnchor, anchor: .top) }
      }
    }
  }

  private func offeredIngredients(query: String) -> [Ingredient] {
    guard case .loaded(let recipes) = store.status else { return [] }
    return FilterOffer.ingredients(recipes, ingredients: store.ingredients).named(query)
  }

  // MARK: - Top row

  /// "Cancel", the title and "Clear all", which stack at large text rather than cutting off.
  private func topRow(_ sheet: SheetChoices) -> some View {
    ViewThatFits(in: .horizontal) {
      HStack {
        cancelButton
        Spacer(minLength: Self.spacing)
        title.fixedSize()
        Spacer(minLength: Self.spacing)
        clearButton(sheet)
      }
      VStack(spacing: 4) {
        title
        HStack {
          cancelButton
          Spacer(minLength: Self.spacing)
          clearButton(sheet)
        }
      }
      VStack(spacing: 4) {
        title
        cancelButton
        clearButton(sheet)
      }
    }
    .padding(.top, Self.edge)
    .padding(.bottom, Self.topRowGap)
  }

  private var title: some View {
    Text(Copy.Filters.title)
      .font(.headline)
      .foregroundStyle(Palette.ink)
      .accessibilityAddTraits(.isHeader)
  }

  private var cancelButton: some View {
    textButton(Copy.Filters.cancel, color: Palette.ink) { store.send(.sheetDismissed) }
  }

  private func clearButton(_ sheet: SheetChoices) -> some View {
    // Quiet with nothing to clear.
    textButton(Copy.Filters.clearAll, color: sheet.choices.isOn ? Palette.ink : Palette.quietInk) {
      store.send(.choicesCleared)
    }
  }

  func textButton(_ text: String, color: Color, action: @escaping () -> Void) -> some View {
    Button(action: action) {
      Text(text)
        .foregroundStyle(color)
        .padding(.horizontal, 14)
        .frame(minHeight: 44)
        .background(Palette.panel, in: Capsule())
        .contentShape(Capsule())
    }
    .buttonStyle(.plain)
  }

  // MARK: - Show

  /// Always in view, with the number the choices would list (REC-092). It works at 0.
  private func showButton(_ sheet: SheetChoices) -> some View {
    VStack(spacing: Self.spacing) {
      Divider()
      Button {
        store.send(.showTapped)
      } label: {
        Text(Copy.Filters.show(store.state.recipes(under: sheet.choices).count))
          .fontWeight(.bold)
          .multilineTextAlignment(.center)
          .foregroundStyle(Palette.onInk)
          .frame(maxWidth: .infinity, minHeight: 50)
          .background(Palette.ink, in: Capsule())
          .contentShape(Capsule())
      }
      .buttonStyle(.plain)
    }
    .padding(.bottom, Self.spacing)
  }
}

#Preview {
  FilterSheetView(
    store: Store(initialState: CatalogFeature.State()) { CatalogFeature() }
  )
}
