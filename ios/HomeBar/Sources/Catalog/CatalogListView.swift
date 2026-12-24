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
                nextBottles(match.nextBottles)
                ForEach(MatchGroup.allCases, id: \.self) { group in
                  let results = match.results(in: group)
                  if !results.isEmpty {
                    header(Copy.Match.header(for: group))
                    ForEach(results, id: \.recipeId) { result in
                      if let recipe = recipes[id: result.recipeId] {
                        row(recipe, nearMiss: store.state.nearMiss(for: result))
                      }
                    }
                  }
                }
              } else {
                ForEach(recipes) { recipe in row(recipe, nearMiss: nil) }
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
  }

  /// "Worth buying next": hidden when the engine has nothing to suggest (US3).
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
      unit: Binding(get: { store.unit }, set: { store.send(.unitChosen($0)) })
    )
  }
}

/// All text here wraps: no `lineLimit`, no fixed heights, so content grows with Dynamic
/// Type up to the largest accessibility size (FR-014).
struct RecipeCardView: View {
  let recipe: Recipe
  let ingredients: IdentifiedArrayOf<Ingredient>
  var unit: DisplayUnit = .milliliters
  /// Shown as "Needs ..." on a near-miss row; `nil` everywhere else.
  var nearMiss: NearMiss?

  var body: some View {
    VStack(alignment: .leading, spacing: 8) {
      Text(recipe.name).font(.headline)
      Text(recipe.descriptor).font(.subheadline).foregroundStyle(.secondary)
      if let nearMiss { Text(Copy.Match.needs(nearMiss)).font(.callout.weight(.medium)) }
      VStack(alignment: .leading, spacing: 4) {
        let base = MeasureFormatter.base(lines: recipe.ingredients)
        ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
          Text(line.displayText(in: ingredients, unit: unit, base: base)).font(.callout)
        }
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding()
    .background(.background.secondary, in: RoundedRectangle(cornerRadius: 12))
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(
      [recipe.accessibilityLabel(in: ingredients, unit: unit), nearMiss.map { "\(Copy.Match.needs($0))." }]
        .compactMap { $0 }.joined(separator: " ")
    )
  }
}

extension RecipeIngredientLine {
  /// `[measure] [name] [preparation]`, space-joined, each omitted when absent: never a
  /// dash, an empty slot, or "null". The measure comes from `MeasureFormatter` in `unit`, and
  /// `base` is the recipe's, used for parts. In ml: `60 ml Bourbon`, `Orange peel`.
  func displayText(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit, base: Int?
  ) -> String {
    joined(MeasureFormatter.text(line: self, unit: unit, base: base), in: ingredients)
  }

  /// The same line as assistive technology reads it: `60 milliliters Bourbon`.
  func spokenText(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit, base: Int?
  ) -> String {
    joined(MeasureFormatter.spoken(line: self, unit: unit, base: base), in: ingredients)
  }

  /// The name is the resolved catalog entry's, never the line's own (FR-006).
  private func joined(_ measure: String?, in ingredients: IdentifiedArrayOf<Ingredient>) -> String {
    // The decoder skips any recipe naming an ingredient it cannot resolve, so a miss here is a
    // programming error, not data. Fail loudly rather than render "60 ml" with no ingredient
    // (the gap FR-006 rules out); Android's `getValue` fails the same way.
    guard let name = ingredients[id: ingredientId]?.name else {
      preconditionFailure("recipe line \(ingredientId) has no catalog ingredient")
    }
    return [measure, name, preparation]
      .compactMap { $0 }
      .joined(separator: " ")
  }
}

extension Recipe {
  func accessibilityLabel(
    in ingredients: IdentifiedArrayOf<Ingredient>, unit: DisplayUnit
  ) -> String {
    let base = MeasureFormatter.base(lines: self.ingredients)
    let list = self.ingredients.map { $0.spokenText(in: ingredients, unit: unit, base: base) }
      .formatted(.list(type: .and))
    return "\(name). \(descriptor). Ingredients: \(list)."
  }
}

#Preview {
  CatalogListView(
    store: Store(initialState: CatalogFeature.State()) { CatalogFeature() }
  )
}
