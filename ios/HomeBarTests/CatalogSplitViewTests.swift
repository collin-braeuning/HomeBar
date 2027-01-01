import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// The decisions behind the list beside the recipe, with no view hosted.
@MainActor
struct CatalogSplitTests {
  @Test("one column shows the recipe when one is selected, and the list otherwise")
  func compactColumn() {
    #expect(CatalogSplit.compactColumn(hasSelection: true) == .detail)
    #expect(CatalogSplit.compactColumn(hasSelection: false) == .sidebar)
  }

  @Test("the system moving one column to the list deselects")
  func movingToListDeselects() {
    #expect(
      CatalogSplit.deselects(
        movingTo: .sidebar, isCompact: true, showsTwoPanes: false, hasSelection: true
      )
    )
  }

  @Test(
    "nothing else deselects: two panes, a change of width under way, the recipe, or no selection",
    arguments: [
      (NavigationSplitViewColumn.sidebar, false, true, true),
      // Collapsing: already compact, two panes not yet reported gone.
      (.sidebar, true, true, true),
      // Expanding: already regular, two panes not yet reported.
      (.sidebar, false, false, true),
      (.detail, true, false, true),
      (.sidebar, true, false, false)
    ]
  )
  func otherMovesKeep(
    column: NavigationSplitViewColumn, isCompact: Bool, showsTwoPanes: Bool, hasSelection: Bool
  ) {
    #expect(
      !CatalogSplit.deselects(
        movingTo: column, isCompact: isCompact, showsTwoPanes: showsTwoPanes,
        hasSelection: hasSelection
      )
    )
  }

  @Test("only the selected recipe's card is marked, and only with two panes")
  func markedCard() {
    let (open, other) = (UUID(), UUID())
    #expect(CatalogSplit.isMarked(open, selected: open, showsTwoPanes: true))
    #expect(!CatalogSplit.isMarked(other, selected: open, showsTwoPanes: true))
    #expect(!CatalogSplit.isMarked(open, selected: open, showsTwoPanes: false))
    #expect(!CatalogSplit.isMarked(open, selected: nil, showsTwoPanes: true))
  }

  @Test("the prompt's strings are the spec's")
  func promptCopy() {
    #expect(Copy.Prompt.heading == "Choose a drink")
    #expect(Copy.Prompt.body == "Pick a recipe from the list to see how to make it.")
    #expect(
      Copy.Prompt.announcement
        == "Choose a drink. Pick a recipe from the list to see how to make it."
    )
  }
}

/// The split view as hosted. An extension of the serialized suite, which these share the window
/// scene and the accessibility switch with.
extension MatchAccessibilityTests {
  private func splitStore(_ result: CatalogLoadResult) -> StoreOf<CatalogFeature> {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.apply(.success(result))
    // Two cards, so that the lazy list builds both at any column width.
    state.favorites = Set(
      result.recipes.filter { ["Daiquiri", "Negroni"].contains($0.name) }.map(\.id)
    )
    state.filter.favoritesOnly = true
    return Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { [] }, setOwned: { _, _ in }, observe: { AsyncStream { $0.finish() } }
      )
      $0.recipePreferences = .testValue
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
  }

  private static func selectedCards(in elements: [Element]) -> [Element] {
    elements.filter { $0.isSelected && $0.label.contains("Ingredients:") }
  }

  private func negroniID(_ result: CatalogLoadResult) throws -> Recipe.ID {
    try #require(result.recipes.first { $0.name == "Negroni" }).id
  }

  @Test("the prompt is one element whose label is the announcement")
  func promptIsOneElement() async throws {
    let elements = try await read(
      CatalogPromptView(), until: Copy.Prompt.announcement
    )
    #expect(elements.map(\.label) == [Copy.Prompt.announcement])
  }

  @Test("with two panes the prompt shows beside the list, and the selected card says so")
  func twoPanes() async throws {
    let result = try shipped()
    let store = splitStore(result)
    let before = try await read(
      CatalogSplitView(store: store), width: 1000, sizeClass: .regular
    ) { found in
      found.contains { $0.label == Copy.Prompt.announcement }
        && found.contains { $0.label.hasPrefix("Negroni.") }
    }
    #expect(before.contains { $0.label == Copy.Prompt.announcement })
    #expect(before.contains { $0.label.hasPrefix("Negroni.") && !$0.isSelected })
    #expect(store.showsTwoPanes)

    store.send(.select(try negroniID(result)))
    let after = try await read(
      CatalogSplitView(store: store), width: 1000, sizeClass: .regular
    ) { found in found.contains { $0.label == "Negroni" && $0.isHeader } }
    #expect(after.contains { $0.label.hasPrefix("Negroni.") && $0.isSelected })
    // Cards only: a favorite's heart and the chosen unit are selected too.
    #expect(Self.selectedCards(in: after).count == 1)
    #expect(!after.contains { $0.label == Copy.Prompt.announcement })
    // The recipe's name took the request.
    #expect(store.focusRequest == nil)
  }

  @Test("with one pane there is no prompt, and no card is marked")
  func onePane() async throws {
    let result = try shipped()
    let store = splitStore(result)
    let elements = try await read(CatalogSplitView(store: store), until: "Negroni.")
    #expect(!store.showsTwoPanes)
    #expect(!elements.contains { $0.label == Copy.Prompt.announcement })
    #expect(Self.selectedCards(in: elements).isEmpty)
  }

  /// Folding, unfolding and rotating, as the window's size class changes them.
  @Test(
    "collapsing and expanding keeps the recipe and its quantity",
    arguments: [UIUserInterfaceSizeClass.regular, .compact]
  )
  func resizingKeepsSelection(start: UIUserInterfaceSizeClass) async throws {
    let result = try shipped()
    let negroni = try negroniID(result)
    let store = splitStore(result)
    store.send(.select(negroni))
    store.send(.quantityIncreased)

    try await hosted(CatalogSplitView(store: store), sizeClass: start) { window in
      let other: UIUserInterfaceSizeClass = start == .regular ? .compact : .regular
      for sizeClass in [other, start, other, start] {
        try await resize(window, to: sizeClass)
        #expect(store.selectedRecipeID == negroni)
        #expect(store.quantity == 2)
        #expect(store.showsTwoPanes == (sizeClass == .regular))
      }
    }
  }

  @Test("going back with one pane deselects, after a collapse too", arguments: [false, true])
  func backDeselects(afterCollapse: Bool) async throws {
    let result = try shipped()
    let store = splitStore(result)
    store.send(.select(try negroniID(result)))

    let start: UIUserInterfaceSizeClass = afterCollapse ? .regular : .compact
    try await hosted(CatalogSplitView(store: store), sizeClass: start) { window in
      if afterCollapse { try await resize(window, to: .compact) }
      #expect(store.selectedRecipeID != nil)
      let navigation = try #require(
        Self.navigationControllers(under: window.rootViewController)
          .first { $0.viewControllers.count > 1 },
        "no pushed recipe to go back from"
      )
      navigation.popViewController(animated: false)
      try await Task.sleep(for: .seconds(1))
      #expect(store.selectedRecipeID == nil)
    }
  }

  private func hosted(
    _ view: some View,
    sizeClass: UIUserInterfaceSizeClass,
    _ body: (UIWindow) async throws -> Void
  ) async throws {
    let scene = try #require(
      UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
    )
    let window = UIWindow(windowScene: scene)
    window.frame = CGRect(x: 0, y: 0, width: 800, height: 800)
    window.traitOverrides.horizontalSizeClass = sizeClass
    window.rootViewController = UIHostingController(rootView: view)
    window.isHidden = false
    defer {
      window.isHidden = true
      window.rootViewController = nil
    }
    try await Task.sleep(for: .seconds(1))
    try await body(window)
  }

  private func resize(_ window: UIWindow, to sizeClass: UIUserInterfaceSizeClass) async throws {
    window.traitOverrides.horizontalSizeClass = sizeClass
    window.frame.size.width = sizeClass == .regular ? 800 : 400
    try await Task.sleep(for: .seconds(1))
  }

  private static func navigationControllers(
    under controller: UIViewController?
  ) -> [UINavigationController] {
    guard let controller else { return [] }
    let own = (controller as? UINavigationController).map { [$0] } ?? []
    return own + controller.children.flatMap { navigationControllers(under: $0) }
  }
}
