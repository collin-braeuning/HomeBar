import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// REC-090, REC-093 and REC-092: the filter sheet as VoiceOver gets it, at a large text size, and
/// at a hinge. An extension of the serialized suite, which these share the accessibility switch with.
extension MatchAccessibilityTests {
  private func sheetStore(
    _ choices: RecipeFilter = RecipeFilter(), query: String = ""
  ) throws -> StoreOf<CatalogFeature> {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.apply(.success(try shipped()))
    state.sheet = SheetChoices(choices: choices, query: query)
    return Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
  }

  @Test(
    "every control and choice of the sheet has a name and a state",
    arguments: [DynamicTypeSize.large, .accessibility5]
  )
  func sheetNames(size: DynamicTypeSize) async throws {
    let store = try sheetStore(RecipeFilter(liquors: ["Gin"]))
    let view = FilterSheetView(store: store).environment(\.dynamicTypeSize, size)
    let elements = try await read(view, height: 6000, until: { found in
      found.contains { $0.label == "Agave nectar, ingredient" }
    })

    for label in ["Filters", "Liquors, any of these", "Ingredients, all of these"] {
      #expect(elements.contains { $0.label == label && $0.isHeader }, "\(label)")
    }
    for label in ["Cancel", "Clear all", "Show 27 drinks", "Whiskey, liquor", "Agave nectar, ingredient"] {
      #expect(elements.contains { $0.label == label && $0.isButton }, "\(label)")
    }
    // Each section's name and how it combines are one element (REC-090).
    let parts = ["Liquors", "Ingredients", "· any of these", "· all of these"]
    #expect(!elements.contains { parts.contains($0.label) })
    // One element for the row, spoken as a switch.
    let favorites = elements.filter { $0.label == "Favorites" }
    #expect(favorites.count == 1)
    #expect(favorites.first?.value == "0")
    #expect(try #require(elements.first { $0.label == "Gin, liquor" }).isSelected)
    #expect(!(try #require(elements.first { $0.label == "Whiskey, liquor" })).isSelected)
    // The liquor and the ingredient of one name are told apart.
    #expect(elements.contains { $0.label == "Absinthe, liquor" })
    #expect(elements.contains { $0.label == "Absinthe, ingredient" })
  }

  @Test("at the largest text size a heading wraps rather than cutting off (REC-090)")
  func sheetHeadingsWrap() async throws {
    let view = FilterSheetView(store: try sheetStore()).environment(\.dynamicTypeSize, .accessibility5)
    let elements = try await read(view, width: 402, height: 6000, until: { found in
      found.contains { $0.label == "Agave nectar, ingredient" }
    })
    for label in ["Liquors, any of these", "Ingredients, all of these"] {
      let heading = try #require(elements.first { $0.label == label })
      // More than one line of it, within the sheet.
      let largest = UITraitCollection(preferredContentSizeCategory: .accessibilityExtraExtraExtraLarge)
      let line = UIFont.preferredFont(forTextStyle: .title3, compatibleWith: largest).lineHeight
      #expect(heading.frame.height > 1.5 * line, "\(label) \(heading.frame)")
      #expect(heading.frame.width <= 402, "\(label) \(heading.frame)")
    }
  }

  @Test("activating a tile chooses it, and Show applies it")
  func sheetActivates() async throws {
    let store = try sheetStore()
    let elements = try await read(FilterSheetView(store: store), until: "Whiskey, liquor")
    let tile = try #require(elements.first { $0.label == "Whiskey, liquor" })
    #expect(try #require(tile.object).accessibilityActivate())
    try await Task.sleep(for: .milliseconds(200))
    #expect(store.sheet?.choices.liquors == ["Whiskey"])
    #expect(!store.filter.isOn)
  }

  @Test("the sheet's own search says when nothing matches")
  func sheetNoIngredients() async throws {
    let store = try sheetStore(query: "zzz")
    let elements = try await read(FilterSheetView(store: store), until: "No ingredients match")
    #expect(elements.contains { $0.label.contains("No matches") })
    #expect(!elements.contains { $0.label.hasSuffix(", ingredient") })
  }

  @Test(
    "at a hinge nothing in the sheet sits under it (REC-093)",
    // Two sides of 300 or more, and a hinge that leaves only the leading part.
    arguments: [(CGFloat(700), CGFloat(338)), (CGFloat(460), CGFloat(440))]
  )
  func sheetHinge(width: CGFloat, hingeX: CGFloat) async throws {
    let hinge = CGRect(x: hingeX, y: 0, width: 24, height: 3000)
    let store = try sheetStore()
    let view = FilterSheetView(store: store)
      .environment(\.stubbedHingeRegions, [(frame: hinge, isActive: true)])
    let elements = try await read(view, width: width, height: 3000, until: { found in
      found.contains { $0.label == "Agave nectar, ingredient" }
    })
    #expect(!elements.isEmpty)
    for element in elements where !element.label.isEmpty {
      #expect(
        element.frame.maxX <= hinge.minX + 0.5 || element.frame.minX >= hinge.maxX - 0.5,
        "\(element.label) \(element.frame)"
      )
    }
  }
}
