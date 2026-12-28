import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// REC-031, REC-081, REC-082 and REC-084: the header and rows read as the plain screen did.
extension MatchAccessibilityTests {
  @Test("the recipe reads in the same order, with no stop for its drawing", arguments: [false, true])
  func recipeReadingOrder(inPane: Bool) async throws {
    let result = try shipped()
    let martini = try #require(result.recipes.first { $0.name == "Dry Martini" })
    let match = MatchEngine.match(
      ingredients: result.ingredients, recipes: result.recipes, owned: []
    )
    var view = RecipeDetailView(
      recipe: martini, ingredients: IdentifiedArray(uniqueElements: result.ingredients),
      owned: [], match: match.group(of: martini.id), unit: .constant(.ounces)
    )
    view.inPane = inPane

    let elements = try await read(view) { found in
      found.contains { $0.label == "Parts" }
    }
    let labels = elements.map(\.label)
    let status = try #require(labels.first { $0.hasPrefix("You need") })
    var expected = [
      "Dry Martini", martini.descriptor, status, "Ingredients", "Milliliters", "Ounces", "Parts",
      "Decrease quantity", "Increase quantity", "2 ounces Gin, Not in your bar",
      "a quarter of an ounce Dry vermouth, Not in your bar", "Lemon peel, Optional, Not in your bar",
      "Steps"
    ]
    expected += martini.steps.enumerated().map { "Step \($0.offset + 1). \($0.element)" }
    expected.append(try #require(martini.source).spokenText)
    #expect(labels == expected)
    #expect(elements.first?.isHeader == true)
  }

  @Test("a line has no mark while the owned set is unread")
  func lineMarks() {
    #expect(LineMark(owned: nil) == .unread)
    #expect(LineMark(owned: true) == .owned)
    #expect(LineMark(owned: false) == .notOwned)
  }

  @Test("the header has no drawing at an accessibility text size")
  func headerDrawing() {
    #expect(RecipeHeaderView.showsDrawing(at: .xxxLarge))
    #expect(!RecipeHeaderView.showsDrawing(at: .accessibility1))
  }
}
