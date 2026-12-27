import ComposableArchitecture
import SwiftUI

struct IngredientsView: View {
  let store: StoreOf<IngredientsFeature>
  @Environment(\.announcementPoster) private var poster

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
            // Both kinds, per the constitution: a hinge division and a hardware occlusion. Only a
            // vertical crease splits columns; the rest is kept clear by the safe area.
            let folds = (proxy.reservedRegions(kind: .division) + proxy.reservedRegions(kind: .occlusion))
              .map { (frame: $0.frame, isActive: $0.isActive) }
            ScrollView {
              // The banner is a pinned section header inside the scroll view, so it stays in
              // view (as Android's header above the grid does) without changing the safe area.
              // Outside the scroll view it did: as `safeAreaInset` it stranded the large title
              // (#36), and as `safeAreaBar` it jittered while the title was half collapsed,
              // the bar and the title each moving the other.
              LazyVStack(spacing: 0, pinnedViews: .sectionHeaders) {
                Section {
                  grid(
                    ingredients, plan: IngredientGridPlan.make(width: proxy.size.width, folds: folds),
                    width: proxy.size.width
                  )
                    // Vertical only: horizontal padding would shift the content away from the
                    // proxy's coordinate space, which is where the fold's frame is reported.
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

  /// Adaptive across the full width, or, when a fold crosses the content, fixed columns on
  /// each side with a gutter column of the fold's reported width. Rows are not navigation
  /// targets (PAN-007).
  @ViewBuilder
  private func grid(
    _ ingredients: [Ingredient], plan: IngredientGridPlan?, width: CGFloat
  ) -> some View {
    let spacing = IngredientGridPlan.spacing
    if let plan, plan.leftColumns + plan.rightColumns > 0 {
      let columns = plan.columns.map { GridItem(.fixed($0.width), spacing: $0.spacingAfter) }
      LazyVGrid(columns: columns, spacing: spacing) {
        ForEach(Array(cells(ingredients, plan: plan).enumerated()), id: \.offset) { _, ingredient in
          if let ingredient {
            row(ingredient)
          } else {
            Color.clear.frame(height: 1)
          }
        }
      }
      // Anchored to the leading edge: centring a grid that is not exactly the content's width
      // moves the gutter off the hinge.
      .frame(width: width, alignment: .leading)
    } else {
      LazyVGrid(
        columns: [GridItem(.adaptive(minimum: IngredientGridPlan.minimumColumnWidth), spacing: spacing)],
        spacing: spacing
      ) {
        ForEach(ingredients) { row($0) }
      }
      .padding(.horizontal)
    }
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
        Label(Copy.Controls.categories, systemImage: "line.3.horizontal.decrease.circle")
      }
      Toggle(
        Copy.Controls.ownedOnly, systemImage: "checkmark.circle",
        isOn: Binding(
          get: { store.criteria.ownedOnly }, set: { store.send(.ownedOnlyChanged($0)) }
        )
      )
    }
  }

  /// Makes the narrowing visible (PAN-031, PAN-033); the announcement is posted from `body`.
  @ViewBuilder
  private var narrowingBanner: some View {
    if let text = narrowingAnnouncement {
      // Centre-aligned so the count and the button share one baseline band at any height.
      HStack(alignment: .center) {
        Text(text).font(.footnote).foregroundStyle(.secondary)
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

/// Wraps, never truncates (PAN-009). The whole row is one control (PAN-007): one accessibility
/// element reading name, category and owned state, with one action (PAN-008).
struct IngredientRowView: View {
  let ingredient: Ingredient
  var isOwned = false
  var onToggle: () -> Void = {}

  var body: some View {
    Button(action: onToggle) {
      HStack(alignment: .top) {
        VStack(alignment: .leading, spacing: 4) {
          Text(ingredient.name).font(.headline)
          Text(ingredient.category.displayName).font(.subheadline).foregroundStyle(.secondary)
        }
        Spacer(minLength: 8)
        Image(systemName: isOwned ? "checkmark.circle.fill" : "circle")
          .foregroundStyle(isOwned ? Color.accentColor : .secondary)
          .imageScale(.large)
      }
      .frame(maxWidth: .infinity, alignment: .leading)
      .padding()
      .background(.background.secondary, in: RoundedRectangle(cornerRadius: 12))
      .contentShape(RoundedRectangle(cornerRadius: 12))
    }
    .buttonStyle(.plain)
    // No `.accessibilityElement(children: .ignore)` here: it drops the button's activation (PAN-007).
    .accessibilityLabel(ingredient.accessibilityLabel(owned: isOwned))
    .accessibilityHint(isOwned ? Copy.RowAction.markNotOwned : Copy.RowAction.markOwned)
    .accessibilityAddTraits(.isButton)
  }
}
