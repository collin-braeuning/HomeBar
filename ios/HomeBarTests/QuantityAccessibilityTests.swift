import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// REC-047, REC-049 and REC-050: the quantity control as VoiceOver gets it, and where it sits. An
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
    let view = CatalogSplitView(store: store).environment(\.dynamicTypeSize, size)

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
    let view = CatalogSplitView(store: store)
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
    let last = try await read(CatalogSplitView(store: store)) { found in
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
      shades: Look.default.shades, showsUnit: true, showsQuantity: true, unit: .constant(.ounces), quantity: 1,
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

/// REC-052, REC-053 and REC-055: the two columns as VoiceOver reads them. The view is given its width, so
/// these hold whatever the simulator's own screen is; no test can give it a hinge.
extension MatchAccessibilityTests {
  /// The view's leading edge: the recipe's name sits one padding inside it.
  private func leadingEdge(_ elements: [Element], name: String) throws -> CGFloat {
    try #require(elements.first { $0.label == name }).frame.minX - RecipeDetailLayout.padding
  }

  @Test("a line reads its brand before Optional and the owned words, and a card none (REC-035, REC-018)")
  func brandIsRead() async throws {
    let rum = Ingredient(id: UUID(), name: "White rum", category: .spirit)
    let lime = Ingredient(id: UUID(), name: "Lime", category: .garnish)
    let drink = Recipe(
      id: UUID(), name: "Test", descriptor: "A drink", source: nil,
      ingredients: [
        RecipeIngredientLine(
          ingredientId: rum.id, amountQuarters: 240, unit: .milliliters, preparation: nil, optional: false,
          brand: "Goslings"
        ),
        RecipeIngredientLine(
          ingredientId: lime.id, amountQuarters: nil, unit: nil, preparation: "wheel", optional: true,
          brand: "First", alternatives: [LineChoice(ingredientId: rum.id, brand: "Second")]
        )
      ],
      steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let result = CatalogLoadResult(recipes: [drink], skips: [], ingredients: [rum, lime], ingredientSkips: [])
    var detail = detailView(drink, result, unit: .ounces)
    detail.owned = [rum.id]
    let view = detail.frame(width: 402)

    let elements = try await read(view) { found in
      found.contains { $0.label.hasSuffix("In your bar") }
    }
    let labels = elements.map(\.label)
    #expect(labels.contains("2 ounces White rum, Goslings suggested, In your bar"), "\(labels)")
    #expect(
      labels.contains("Lime or White rum wheel, First or Second suggested, Optional, In your bar"), "\(labels)"
    )
    let card = drink.accessibilityLabel(in: [rum, lime], unit: .ounces)
    #expect(!card.contains("suggested") && !card.contains("Goslings"))
  }

  @Test("on a wide area every ingredient is read before the first step, which is beside them")
  func columnsReadingOrder() async throws {
    let result = try shipped()
    let martini = try #require(result.recipes.first { $0.name == "Dry Martini" })
    let view = detailView(martini, result, unit: .ounces).frame(width: 1032)

    let elements = try await read(view) { found in
      found.contains { $0.label == "Parts" && $0.frame.width > 0 }
    }
    let labels = elements.map(\.label)
    let firstStep = try #require(elements.firstIndex { $0.label.hasPrefix("Step 1.") }, "\(labels)")
    for ending in ["Gin", "Dry vermouth", "Lemon peel, Optional"] {
      let index = try #require(elements.firstIndex { $0.label.hasSuffix(ending) }, "\(labels)")
      #expect(index < firstStep, "\(labels)")
    }
    // Past the leading column and the gap: (1000 - 24) / 2 is 488.
    let edge = try leadingEdge(elements, name: "Dry Martini")
    #expect(elements[firstStep].frame.minX >= edge + 16 + 488 + 24)
    // The unit control takes what its options need, not the width.
    let first = try #require(elements.first { $0.label == "Milliliters" }).frame
    let last = try #require(elements.first { $0.label == "Parts" }).frame
    #expect(last.maxX - first.minX < 1032 / 2)
  }

  @Test("at the largest text on a phone the quantity wraps below the unit control, inside the view")
  func narrowLargeText() async throws {
    let result = try shipped()
    let martini = try #require(result.recipes.first { $0.name == "Dry Martini" })
    let view = detailView(martini, result, unit: .ounces)
      .frame(width: 402)
      .environment(\.dynamicTypeSize, .accessibility5)

    let elements = try await read(view) { found in
      found.contains { $0.label == "Parts" && $0.frame.width > 0 }
    }
    let edge = try leadingEdge(elements, name: "Dry Martini")
    let parts = try #require(elements.first { $0.label == "Parts" }).frame
    for label in ["Decrease quantity", "Increase quantity"] {
      let button = try #require(elements.first { $0.label == label }).frame
      #expect(button.minY >= parts.maxY, "\(label)")
      #expect(button.minX >= edge && button.maxX <= edge + 402, "\(label)")
    }
  }

  @Test("with no steps there is no Steps header, and the ingredients keep the leading column")
  func noStepsKeepsLeadingColumn() async throws {
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    // Long enough to run past the leading column if it were given the whole width.
    let preparation = Array(repeating: "chilled", count: 30).joined(separator: " ")
    let recipe = Recipe(
      id: UUID(), name: "Neat", descriptor: "Gin, alone", source: nil,
      ingredients: [
        RecipeIngredientLine(
          ingredientId: gin.id, amountQuarters: 240, unit: .milliliters, preparation: preparation,
          optional: false
        )
      ],
      steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let view = RecipeDetailView(recipe: recipe, ingredients: [gin]).frame(width: 1032)

    let elements = try await read(view, until: "chilled")
    #expect(!elements.contains { $0.label == "Steps" })
    let edge = try leadingEdge(elements, name: "Neat")
    let line = try #require(elements.first { $0.label.contains("chilled") }).frame
    #expect(line.maxX <= edge + 16 + 488, "\(line)")
  }
}

/// REC-054: at a hinge nothing above or below the columns runs under it. No hosted view reports
/// a fold, so the layout is handed to the view.
extension MatchAccessibilityTests {
  @Test("at a hinge the name, descriptor and source stay within the leading column", arguments: [true, false])
  func textAtHinge(atHinge: Bool) async throws {
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    // Each long enough to run past a 300 pt column when given the whole 620.
    let long = Array(repeating: "stirred", count: 12).joined(separator: " ")
    let recipe = Recipe(
      id: UUID(), name: "Name \(long)", descriptor: "Descriptor \(long)",
      source: RecipeSource(
        name: long, edition: nil, collection: nil, url: URL(string: "https://iba-world.com")
      ),
      ingredients: [
        RecipeIngredientLine(
          ingredientId: gin.id, amountQuarters: 240, unit: .milliliters, preparation: nil,
          optional: false
        )
      ],
      steps: ["Stir."], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let match = MatchEngine.match(ingredients: [gin], recipes: [recipe], owned: [])
    let detail = RecipeDetailView(
      recipe: recipe, ingredients: [gin], owned: [], match: match.group(of: recipe.id)
    )
    let view = detail.scroll(.split(leading: 300, gutter: 20, trailing: 300, atHinge: atHinge))
      .frame(width: 652)

    let elements = try await read(view, until: "Source, ")
    let edge = try leadingEdge(elements, name: recipe.name)
    let hinge = edge + RecipeDetailLayout.padding + 300
    let status = try #require(elements.first { $0.label.hasPrefix("You need") }).frame
    #expect(status.maxX <= hinge)
    for prefix in ["Name ", "Descriptor ", "Source, "] {
      let frame = try #require(elements.first { $0.label.hasPrefix(prefix) }, "\(prefix)").frame
      // Rounded, as a frame that just fits can come back a fraction over.
      if atHinge {
        #expect(frame.maxX.rounded() <= hinge, "\(prefix)\(frame)")
      } else {
        #expect(frame.maxX > hinge, "\(prefix)\(frame)")
      }
    }
  }
}
