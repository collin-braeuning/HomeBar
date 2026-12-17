import ComposableArchitecture
import SwiftUI

struct IngredientsView: View {
  let store: StoreOf<IngredientsFeature>

  var body: some View {
    NavigationStack {
      Group {
        switch store.status {
        case .loading:
          ProgressView()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .accessibilityLabel("Loading ingredients")
        case .loaded(let ingredients):
          GeometryReader { proxy in
            let folds = proxy.reservedRegions(kind: .division).map {
              (frame: $0.frame, isActive: $0.isActive)
            }
            ScrollView {
              grid(ingredients, plan: IngredientGridPlan.make(width: proxy.size.width, folds: folds))
                .scrollTargetLayout()
                // Vertical only: horizontal padding would shift the content away from the
                // proxy's coordinate space, which is where the fold's frame is reported.
                .padding(.vertical)
            }
            .scrollPosition(id: scrolledID)
          }
        case .empty:
          IngredientsEmptyView()
        case .failed:
          IngredientsErrorView()
        }
      }
      .navigationTitle(Copy.Destination.ingredients)
    }
    .onAppear { store.send(.onAppear) }
  }

  /// Adaptive across the full width, or, when a fold crosses the content, fixed columns on
  /// each side with a gutter column of the fold's reported width. Rows are not navigation
  /// targets (FR-030).
  @ViewBuilder
  private func grid(_ ingredients: IdentifiedArrayOf<Ingredient>, plan: IngredientGridPlan?)
    -> some View
  {
    let spacing = IngredientGridPlan.spacing
    if let plan, plan.leftColumns + plan.rightColumns > 0 {
      let columns =
        Array(repeating: GridItem(.fixed(columnWidth(plan.leftWidth, plan.leftColumns)), spacing: spacing), count: plan.leftColumns)
        + [GridItem(.fixed(plan.gutter), spacing: spacing)]
        + Array(repeating: GridItem(.fixed(columnWidth(plan.rightWidth, plan.rightColumns)), spacing: spacing), count: plan.rightColumns)
      LazyVGrid(columns: columns, spacing: spacing) {
        ForEach(Array(cells(ingredients, plan: plan).enumerated()), id: \.offset) { _, ingredient in
          if let ingredient {
            IngredientRowView(ingredient: ingredient).id(ingredient.id)
          } else {
            Color.clear.frame(height: 1)
          }
        }
      }
    } else {
      LazyVGrid(columns: [GridItem(.adaptive(minimum: IngredientGridPlan.minimumColumnWidth), spacing: spacing)], spacing: spacing) {
        ForEach(ingredients) { IngredientRowView(ingredient: $0) }
      }
      .padding(.horizontal)
    }
  }

  private func columnWidth(_ side: CGFloat, _ count: Int) -> CGFloat {
    guard count > 0 else { return 0 }
    return (side - CGFloat(count - 1) * IngredientGridPlan.spacing) / CGFloat(count)
  }

  /// Ingredients in order with a `nil` placeholder in each row's gutter column.
  private func cells(_ ingredients: IdentifiedArrayOf<Ingredient>, plan: IngredientGridPlan)
    -> [Ingredient?]
  {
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

  private var scrolledID: Binding<Ingredient.ID?> {
    Binding(get: { store.scrolledID }, set: { store.send(.scrolled($0)) })
  }
}

/// Wraps, never truncates (FR-014). One accessibility element reading name and category (FR-026).
struct IngredientRowView: View {
  let ingredient: Ingredient

  var body: some View {
    VStack(alignment: .leading, spacing: 4) {
      Text(ingredient.name).font(.headline)
      Text(ingredient.category.displayName).font(.subheadline).foregroundStyle(.secondary)
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding()
    .background(.background.secondary, in: RoundedRectangle(cornerRadius: 12))
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(ingredient.accessibilityLabel)
  }
}
