import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// PAN-070 for the system's search field: when it offers its clear button, what the button is
/// called and what it empties. Whether the field keeps focus is not asserted: a tap sent from a
/// test does not move focus the way a touch does.
extension MatchAccessibilityTests {
  private func views(in view: UIView) -> [UIView] {
    [view] + view.subviews.flatMap { views(in: $0) }
  }

  /// The visible button inside the search field, which is the clear button or nothing.
  private func clearButton(in window: UIWindow) -> UIButton? {
    let field = views(in: window).compactMap { $0 as? UITextField }.first
    return field.flatMap { field in
      views(in: field).compactMap { $0 as? UIButton }.first { !$0.isHidden && $0.alpha > 0 }
    }
  }

  private func searchScreen(query: String) -> StoreOf<IngredientsFeature> {
    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    state.status = .loaded([Ingredient(id: UUID(), name: "Gin", category: .spirit)])
    state.criteria.query = query
    state.criteria.categories = [.spirit]
    state.criteria.ownedOnly = true
    return Store(initialState: state) { IngredientsFeature() }
  }

  @Test("PAN-070: the clear button empties the search term only", arguments: ["gin", " "])
  func clearButtonEmptiesTheTerm(query: String) async throws {
    let store = searchScreen(query: query)
    var label: String?
    _ = try await read(
      IngredientsView(store: store),
      inspect: { window in
        let button = clearButton(in: window)
        label = button?.accessibilityLabel
        button?.sendActions(for: .touchUpInside)
      },
      until: { found in found.contains { $0.label == "Clear text" } }
    )

    // The system's own label, which Android's `Clear text` matches.
    #expect(label == "Clear text")
    #expect(store.criteria.query == "")
    #expect(store.criteria.categories == [.spirit])
    #expect(store.criteria.ownedOnly)
  }

  @Test("PAN-070: with no text there is no clear button")
  func noClearButtonWithoutText() async throws {
    var hasField = false
    var hasButton = true
    _ = try await read(
      IngredientsView(store: searchScreen(query: "")),
      inspect: { window in
        hasField = views(in: window).contains { $0 is UITextField }
        hasButton = clearButton(in: window) != nil
      },
      until: { found in found.contains { $0.label == Copy.Controls.ownedOnly } }
    )

    #expect(hasField)
    #expect(!hasButton)
  }
}
