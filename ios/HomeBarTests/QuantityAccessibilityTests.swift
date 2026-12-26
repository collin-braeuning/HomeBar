import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// 014 FR-009 to FR-011: the quantity control as VoiceOver gets it, and where it sits. An
/// extension of the serialized suite, which these share the accessibility switch with.
extension MatchAccessibilityTests {
  private func quantityStore(
    _ result: CatalogLoadResult, open name: String
  ) throws -> StoreOf<CatalogFeature> {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.apply(.success(result))
    state.selectedRecipeID = try #require(result.recipes.first { $0.name == name }).id
    return Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { [] }, setOwned: { _, _ in }, observe: { AsyncStream { $0.finish() } }
      )
      $0.recipePreferences = .inMemory(owner: UUID())
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
  }

  @Test(
    "the quantity buttons are named, valued, 44 pt and dimmed at the limit",
    arguments: [DynamicTypeSize.large, .accessibility5]
  )
  func quantityButtons(size: DynamicTypeSize) async throws {
    let store = try quantityStore(try shipped(), open: "Daiquiri")
    let view = CatalogListView(store: store).environment(\.dynamicTypeSize, size)

    let elements = try await read(view, until: "Increase quantity")
    let decrease = try #require(elements.first { $0.label == "Decrease quantity" })
    let increase = try #require(elements.first { $0.label == "Increase quantity" })
    for button in [decrease, increase] {
      #expect(button.isButton)
      #expect(button.value == "1 drink")
      // Rounded: a 44 pt frame comes back as 43.999999999999986.
      #expect(button.frame.width.rounded() >= 44 && button.frame.height.rounded() >= 44)
    }
    #expect(try #require(decrease.object).accessibilityTraits.contains(.notEnabled))
    #expect(!(try #require(increase.object).accessibilityTraits.contains(.notEnabled)))
    // The number between them is not read on its own.
    #expect(!elements.contains { $0.label == "1" })
  }

  @Test("activating the increase button changes the value and the lines, up to 4 drinks")
  func quantityIncreases() async throws {
    let store = try quantityStore(try shipped(), open: "Daiquiri")
    let view = CatalogListView(store: store)
    let tapping = Task {
      try await Task.sleep(for: .seconds(1))
      store.send(.quantityIncreased)
    }

    let elements = try await read(view) { found in
      found.contains { $0.label.hasPrefix("4 ounces White rum") }
    }
    try await tapping.value
    #expect(elements.contains { $0.label.hasPrefix("4 ounces White rum") }, "\(elements.map(\.label))")
    let increase = try #require(elements.first { $0.label == "Increase quantity" })
    #expect(increase.value == "2 drinks")

    #expect(try #require(increase.object).accessibilityActivate())
    try await Task.sleep(for: .milliseconds(100))
    #expect(store.quantity == 3)

    store.send(.quantityIncreased)
    let last = try await read(CatalogListView(store: store)) { found in
      found.contains { $0.label == "Increase quantity" && $0.value == "4 drinks" }
    }
    let atLimit = try #require(last.first { $0.label == "Increase quantity" })
    #expect(try #require(atLimit.object).accessibilityTraits.contains(.notEnabled))
  }

  @Test("the two buttons are one group, named Quantity")
  func quantityGroup() async throws {
    let result = try shipped()
    let daiquiri = try #require(result.recipes.first { $0.name == "Daiquiri" })
    let elements = try await read(
      detailView(daiquiri, result, unit: .ounces), until: "Quantity", containers: true
    )
    let group = try #require(elements.first { $0.label == "Quantity" })
    #expect(group.value == "1 drink")
  }

  /// The row in a set width, not the detail: how much width the detail has is the device's.
  @Test(
    "the quantity follows the unit control on its line, or wraps below it at large text",
    arguments: [(DynamicTypeSize.large, false), (.accessibility5, true)]
  )
  func quantityWraps(size: DynamicTypeSize, wraps: Bool) async throws {
    let row = RecipeDetailControlsRow(
      showsUnit: true, showsQuantity: true, unit: .constant(.ounces), quantity: 1,
      decrease: {}, increase: {}
    )
    .frame(width: 370)
    .environment(\.dynamicTypeSize, size)

    let elements = try await read(row) { found in
      found.contains { $0.label == "Parts" && $0.frame.width > 0 }
    }
    let parts = try #require(elements.first { $0.label == "Parts" }).frame
    let decrease = try #require(elements.first { $0.label == "Decrease quantity" }).frame
    if wraps {
      #expect(decrease.minY >= parts.maxY)
    } else {
      #expect(abs(decrease.midY - parts.midY) <= 2)
      // The unit control is only as wide as it needs, so the quantity has room beside it.
      #expect(parts.maxX < decrease.minX)
    }
  }

  @Test("a recipe with counts and no volume has the quantity and no unit control")
  func quantityWithoutVolume() async throws {
    let sugar = Ingredient(id: UUID(), name: "Sugar", category: .garnish)
    func recipe(amountQuarters: Int?) -> Recipe {
      Recipe(
        id: UUID(), name: "Cube", descriptor: "Only a cube", source: nil,
        ingredients: [
          RecipeIngredientLine(
            ingredientId: sugar.id, amountQuarters: amountQuarters, unit: nil, preparation: "cube",
            optional: false
          )
        ],
        steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
      )
    }

    let counted = RecipeDetailView(recipe: recipe(amountQuarters: 4), ingredients: [sugar], quantity: 2)
    let labels = try await read(counted, until: "Sugar").map(\.label)
    #expect(labels.contains("2 Sugar cubes"))
    #expect(labels.contains("Increase quantity"))
    #expect(!labels.contains { ["Milliliters", "Ounces", "Parts"].contains($0) })

    let unmeasured = RecipeDetailView(recipe: recipe(amountQuarters: nil), ingredients: [sugar])
    let others = try await read(unmeasured, until: "Sugar").map(\.label)
    #expect(!others.contains { $0.hasSuffix("quantity") })
  }
}
