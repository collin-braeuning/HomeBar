import ComposableArchitecture
import SwiftUI

struct IngredientsView: View {
  let store: StoreOf<IngredientsFeature>
  @Environment(\.announcementPoster) private var poster
  @Environment(\.colorScheme) private var colorScheme
  @Environment(\.dynamicTypeSize) private var dynamicTypeSize

  var body: some View {
    NavigationStack {
      Group {
        switch store.status {
        case .loading:
          ProgressView()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .accessibilityLabel("Loading ingredients")
        case .loaded:
          if let emptiness = store.emptiness {
            IngredientsNothingVisibleView(emptiness: emptiness) {
              narrowingBanner
            } clear: {
              store.send(.clearFilters)
            }
          } else {
          let ingredients = store.visible
          GeometryReader { proxy in
            // Read here, not inside the lazy stack, so a change to the regions alone redraws.
            let folds = proxy.hingeRegions
            ScrollView {
              // The banner is a pinned section header inside the scroll view, so it stays in
              // view (as Android's header above the grid does) without changing the safe area.
              // Outside the scroll view it did: as `safeAreaInset` it stranded the large title
              // (#36), and as `safeAreaBar` it jittered while the title was half collapsed,
              // the bar and the title each moving the other.
              LazyVStack(spacing: 0, pinnedViews: .sectionHeaders) {
                Section {
                  grid(ingredients, areaWidth: proxy.size.width, folds: folds)
                    .padding(.vertical)
                } header: {
                  narrowingBanner
                }
              }
            }
          }
          }
        case .empty:
          IngredientsEmptyView()
        case .failed:
          IngredientsErrorView()
        }
      }
      .navigationTitle(Copy.Destination.ingredients)
      .searchable(text: query, prompt: Copy.Controls.searchPrompt)
      .toolbar { if case .loaded = store.status { filterControls } }
    }
    .onAppear { store.send(.onAppear) }
    // On the stack, which is always present. On the banner, which is created by the very change
    // that should be announced, the first narrowing was its initial value and never reported.
    // This runs in the update that changes the state, so it is posted before the message's own
    // announcement, which waits its turn (PAN-018).
    .onChange(of: narrowingAnnouncement) { _, announcement in
      if let announcement {
        poster.post(ScreenAnnouncement(text: announcement, politeness: .standard))
      }
    }
  }

  /// `Copy.narrowing` while a criterion is active on a loaded catalog, else `nil` (PAN-031, PAN-033).
  private var narrowingAnnouncement: String? {
    guard case .loaded = store.status, store.criteria.isActive else { return nil }
    return Copy.narrowing(visible: store.visible.count, total: store.total)
  }

  /// The columns PAN-065 gives the width, or, when a fold crosses the content, each side's own
  /// with a gutter column of the fold's reported width. Rows are not navigation targets (PAN-007).
  private func grid(
    _ ingredients: [Ingredient], areaWidth: CGFloat, folds: [(frame: CGRect, isActive: Bool)]
  ) -> some View {
    let spacing = IngredientGridPlan.spacing
    let edge = IngredientTileStyle.screenEdge
    let width = max(0, areaWidth - 2 * edge)
    let accessibilitySize = dynamicTypeSize.isAccessibilitySize
    // The fold is reported in the proxy's coordinates, `edge` before the content starts.
    let fold = IngredientGridPlan.make(
      width: width, folds: folds, inset: edge, accessibilitySize: accessibilitySize
    )
    // With no column on either side, the fold is ignored (PAN-042).
    let plan = fold.flatMap { $0.leftColumns + $0.rightColumns > 0 ? $0 : nil }
    let columns =
      plan?.columns.map { GridItem(.fixed($0.width), spacing: $0.spacingAfter) }
      ?? Array(
        repeating: GridItem(.flexible(), spacing: spacing),
        count: IngredientGridPlan.columnCount(in: width, accessibilitySize: accessibilitySize)
      )
    return LazyVGrid(columns: columns, spacing: spacing) {
      if let plan {
        ForEach(Array(cells(ingredients, plan: plan).enumerated()), id: \.offset) { _, ingredient in
          if let ingredient {
            row(ingredient)
          } else {
            Color.clear.frame(height: 1)
          }
        }
      } else {
        ForEach(ingredients) { row($0) }
      }
    }
    // Anchored to the leading edge: centring a grid that is not exactly the content's width
    // moves the gutter off the hinge.
    .frame(width: width, alignment: .leading)
    .padding(.horizontal, edge)
  }

  /// Ingredients in order with a `nil` placeholder in each row's gutter column.
  private func cells(_ ingredients: [Ingredient], plan: IngredientGridPlan) -> [Ingredient?] {
    var result: [Ingredient?] = []
    var iterator = ingredients.makeIterator()
    outer: while true {
      for _ in 0..<plan.leftColumns {
        guard let next = iterator.next() else { break outer }
        result.append(next)
      }
      result.append(nil)
      for _ in 0..<plan.rightColumns {
        guard let next = iterator.next() else { break outer }
        result.append(next)
      }
    }
    return result
  }

  private var query: Binding<String> {
    Binding(get: { store.criteria.query }, set: { store.send(.queryChanged($0)) })
  }

  @ToolbarContentBuilder
  private var filterControls: some ToolbarContent {
    ToolbarItemGroup(placement: .topBarTrailing) {
      categoryMenu
      Toggle(
        isOn: Binding(
          get: { store.criteria.ownedOnly }, set: { store.send(.ownedOnlyChanged($0)) }
        )
      ) {
        Label(Copy.Controls.ownedOnly, systemImage: "checkmark.circle")
          .foregroundStyle(store.criteria.ownedOnly ? Palette.onInk : Palette.ink)
      }
    }
  }

  private var categoryMenu: some View {
    Menu {
      ForEach(IngredientCategory.allCases, id: \.self) { category in
        Toggle(
          category.displayName,
          isOn: Binding(
            get: { store.criteria.categories.contains(category) },
            set: { _ in store.send(.categoryToggled(category)) }
          )
        )
      }
    } label: {
      // A menu has no on state of its own, and the bar keeps neither a button style nor a
      // background on its label, so the on state is a finished image (SHL-057).
      Label {
        Text(Copy.Controls.categories)
      } icon: {
        if store.criteria.categories.isEmpty {
          Image(systemName: Self.categorySymbol)
        } else {
          Image(uiImage: Self.filledCategoryIcon(colorScheme))
        }
      }
      .labelStyle(.iconOnly)
    }
  }

  private static let categorySymbol = "line.3.horizontal.decrease.circle"

  /// The category symbol in `onInk` on a circle of `ink`, as large as the one the bar draws
  /// behind a toggle that is on.
  private static func filledCategoryIcon(_ scheme: ColorScheme) -> UIImage {
    let traits = UITraitCollection(userInterfaceStyle: scheme == .dark ? .dark : .light)
    let size = CGSize(width: 38, height: 38)
    let symbol = UIImage(
      systemName: categorySymbol,
      // A set size: the bar's own icons stop growing with the text size, and this one must too.
      withConfiguration: UIImage.SymbolConfiguration(pointSize: 17, weight: .regular, scale: .large)
    )?.withTintColor(UIColor(Palette.onInk).resolvedColor(with: traits))
    return UIGraphicsImageRenderer(size: size).image { _ in
      UIColor(Palette.ink).resolvedColor(with: traits).setFill()
      UIBezierPath(ovalIn: CGRect(origin: .zero, size: size)).fill()
      if let symbol {
        symbol.draw(
          at: CGPoint(
            x: (size.width - symbol.size.width) / 2, y: (size.height - symbol.size.height) / 2
          )
        )
      }
    }
    .withRenderingMode(.alwaysOriginal)
  }

  /// Makes the narrowing visible (PAN-031, PAN-033); the announcement is posted from `body`.
  @ViewBuilder
  private var narrowingBanner: some View {
    if let text = narrowingAnnouncement {
      // Centre-aligned so the count and the button share one baseline band at any height.
      HStack(alignment: .center) {
        Text(text).font(.footnote).foregroundStyle(Palette.quietInk)
        Spacer()
        Button {
          store.send(.clearFilters)
        } label: {
          Text(Copy.Controls.clearFilters)
            .font(.footnote)
            // A 44pt-tall target (HIG minimum), tappable across its whole height, with the
            // text centred in it; a little extra width so it is not only as wide as the word.
            .padding(.horizontal, 8)
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .padding(.trailing, -8)
      }
      .padding(.horizontal)
      .padding(.vertical, 4)
      // Opaque enough that rows scrolling under the pinned header do not show through.
      .background(.bar)
    }
  }

  private func row(_ ingredient: Ingredient) -> some View {
    IngredientRowView(
      ingredient: ingredient, isOwned: store.owned.contains(ingredient.id),
      onToggle: { store.send(.toggleOwned(ingredient.id)) }
    )
  }
}

/// The ingredient's tile (PAN-066, PAN-067). Wraps, never truncates (PAN-009). The whole tile is
/// one control (PAN-007): one accessibility element reading name, category and owned state, with
/// one action (PAN-008).
struct IngredientRowView: View {
  let ingredient: Ingredient
  var isOwned = false
  var onToggle: () -> Void = {}

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize
  @ScaledMetric(relativeTo: .callout) private var iconSide = IngredientTileStyle.iconSide
  @ScaledMetric(relativeTo: .callout) private var markSide = IngredientTileStyle.markSide

  var body: some View {
    let colors = IngredientColors.of(ingredient.category)
    let shape = RoundedRectangle(cornerRadius: IngredientTileStyle.corner)
    Button(action: onToggle) {
      VStack(alignment: .leading, spacing: 0) {
        HStack(alignment: .top) {
          CategoryIcon(
            category: ingredient.category, side: min(iconSide, IngredientTileStyle.largestIconSide)
          )
          Spacer(minLength: IngredientTileStyle.gridGap)
          mark
        }
        Spacer(minLength: dynamicTypeSize.isAccessibilitySize ? IngredientTileStyle.largeTextGap : 0)
        VStack(alignment: .leading, spacing: 0) {
          Text(ingredient.name).font(IngredientTileStyle.nameFont).foregroundStyle(Palette.ink)
          Text(ingredient.category.displayName)
            .font(IngredientTileStyle.categoryFont)
            .foregroundStyle(Palette.categoryText)
        }
        .multilineTextAlignment(.leading)
      }
      .padding(IngredientTileStyle.insets)
      // A row of the grid is as tall as its tallest tile, and every tile in it fills that height.
      .frame(
        maxWidth: .infinity, minHeight: IngredientTileStyle.minHeight, maxHeight: .infinity,
        alignment: .topLeading
      )
      .background(isOwned ? colors.owned : colors.notOwned, in: shape)
      .contentShape(shape)
    }
    .buttonStyle(.plain)
    // No `.accessibilityElement(children: .ignore)` here: it drops the button's activation (PAN-007).
    .accessibilityLabel(ingredient.accessibilityLabel(owned: isOwned))
    .accessibilityHint(isOwned ? Copy.RowAction.markNotOwned : Copy.RowAction.markOwned)
    .accessibilityAddTraits(.isButton)
  }

  /// A filled check or an empty ring, so ownership shows without color (SHL-057).
  private var mark: some View {
    let side = min(markSide, IngredientTileStyle.largestMarkSide)
    return Image(systemName: isOwned ? "checkmark.circle.fill" : "circle")
      .resizable()
      .symbolRenderingMode(isOwned ? .palette : .monochrome)
      .foregroundStyle(isOwned ? Palette.onInk : Palette.ring, Palette.ink)
      .frame(width: side, height: side)
  }
}

private struct IngredientTilesPreview: View {
  var body: some View {
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    let long = Ingredient(id: UUID(), name: "Elderflower liqueur from the hills", category: .liqueur)
    Grid(horizontalSpacing: IngredientTileStyle.gridGap) {
      GridRow {
        IngredientRowView(ingredient: gin, isOwned: true)
        IngredientRowView(ingredient: long)
      }
    }
    .fixedSize(horizontal: false, vertical: true)
    .padding()
    .background(Palette.page)
  }
}

#Preview("Tiles, light") { IngredientTilesPreview().preferredColorScheme(.light) }
#Preview("Tiles, dark") { IngredientTilesPreview().preferredColorScheme(.dark) }
