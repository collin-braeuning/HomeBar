import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// 004 FR-018: what VoiceOver is given for the match tiers, read from the accessibility tree of
/// the real views in a window. Stands in for a manual VoiceOver pass (T029); it checks words and
/// traits, not how the reading order feels.
@MainActor
@Suite(.serialized)
struct MatchAccessibilityTests {
  private struct Element {
    var label: String
    var isHeader: Bool
  }

  private static func elements(in object: NSObject) -> [Element] {
    if object.isAccessibilityElement {
      return [
        Element(
          label: object.accessibilityLabel ?? "",
          isHeader: object.accessibilityTraits.contains(.header)
        )
      ]
    }
    if let children = object.accessibilityElements as? [NSObject], !children.isEmpty {
      return children.flatMap(elements(in:))
    }
    let count = object.accessibilityElementCount()
    if count != NSNotFound, count > 0 {
      return (0..<count).compactMap { object.accessibilityElement(at: $0) as? NSObject }
        .flatMap(elements(in:))
    }
    return (object as? UIView)?.subviews.flatMap(elements(in:)) ?? []
  }

  /// SwiftUI builds its accessibility tree only while an assistive technology or UI automation is
  /// on, and a fresh simulator (every CI run) has neither, so the tree would be empty. UIKit has
  /// no public switch for it; these are the libAccessibility calls UI-testing tools use. A
  /// missing symbol fails the test rather than reading an empty tree.
  private enum Automation {
    private static func symbol<T>(_ name: String, as type: T.Type) throws -> T {
      let library = try #require(dlopen("/usr/lib/libAccessibility.dylib", RTLD_NOW))
      return unsafeBitCast(try #require(dlsym(library, name), "\(name)"), to: type)
    }

    static func isEnabled() throws -> Bool {
      try symbol("_AXSAutomationEnabled", as: (@convention(c) () -> Int32).self)() != 0
    }

    static func set(_ enabled: Bool) throws {
      try symbol("_AXSSetAutomationEnabled", as: (@convention(c) (Int32) -> Void).self)(
        enabled ? 1 : 0
      )
    }
  }

  /// Hosts `view` in the test host's window and waits until its tree contains `label`.
  private func read(_ view: some View, until label: String) async throws -> [Element] {
    let wasEnabled = try Automation.isEnabled()
    try Automation.set(true)
    defer { try? Automation.set(wasEnabled) }
    let scene = try #require(
      UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
    )
    let window = UIWindow(windowScene: scene)
    // Tall, so a lazy stack builds every row the test reads.
    window.frame = CGRect(x: 0, y: 0, width: 402, height: 4000)
    window.rootViewController = UIHostingController(rootView: view)
    window.isHidden = false
    defer {
      window.isHidden = true
      window.rootViewController = nil
    }
    var found: [Element] = []
    for _ in 0..<50 {
      window.layoutIfNeeded()
      found = Self.elements(in: window)
      if found.contains(where: { $0.label.contains(label) }) { break }
      try await Task.sleep(for: .milliseconds(100))
    }
    return found
  }

  private func shipped() throws -> CatalogLoadResult {
    try CatalogClient.decoding(loadCatalogData: {
      try Data(contentsOf: FixtureLoader.shippedCatalog)
    }).load()
  }

  private func ids(_ names: [String], in result: CatalogLoadResult) throws -> Set<UUID> {
    Set(try names.map { name in try #require(result.ingredients.first { $0.name == name }).id })
  }

  @Test("the grouped list reads headers as headings and each status in words")
  func groupedList() async throws {
    let result = try shipped()
    let owned = try ids(["Gin", "Campari", "Sweet vermouth"], in: result)
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    state.status = .loaded(IdentifiedArray(uniqueElements: result.recipes))
    state.owned = owned
    let store = Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { owned }, setOwned: { _, _ in }, observe: { AsyncStream { $0.finish() } }
      )
    }

    let elements = try await read(CatalogListView(store: store), until: "Ready to make")
    for header in ["Worth buying next", "Ready to make", "One ingredient away"] {
      #expect(elements.contains { $0.label == header && $0.isHeader }, "\(header)")
    }
    #expect(
      elements.contains { $0.label.hasPrefix("Boulevardier.") && $0.label.hasSuffix("Needs Bourbon.") }
    )
    // A card speaks its measures in words.
    #expect(
      elements.contains {
        $0.label.hasPrefix("Boulevardier.") && $0.label.contains("45 milliliters Bourbon")
      }
    )
    // One stop, not a name and a number read apart.
    #expect(elements.contains { $0.label.hasPrefix("Bourbon") && $0.label.contains("Finishes") })
    #expect(!elements.contains { $0.label.isEmpty })
  }

  @Test("recipe detail reads the status, and each line as owned, not owned or optional")
  func detail() async throws {
    let result = try shipped()
    let owned = try ids(["Gin"], in: result)
    let martini = try #require(result.recipes.first { $0.name == "Martini" })
    let match = MatchEngine.match(
      ingredients: result.ingredients, recipes: result.recipes, owned: owned
    )
    let view = RecipeDetailView(
      recipe: martini, ingredients: IdentifiedArray(uniqueElements: result.ingredients),
      owned: owned, match: match.group(of: martini.id)
    )

    let labels = try await read(view, until: "You need").map(\.label)
    #expect(labels.contains("You need one more ingredient"))
    #expect(labels.contains("60 milliliters Gin, In your bar"))
    #expect(labels.contains { $0.hasSuffix("Dry vermouth, Not in your bar") })
    #expect(labels.contains("Lemon peel, Optional, Not in your bar"))
    #expect(!labels.contains(""))
  }

  @Test("an ingredient on a required and an optional line labels only the optional line")
  func optionalLabelIsPerLine() async throws {
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    func line(_ amount: Int, optional: Bool) -> RecipeIngredientLine {
      RecipeIngredientLine(
        ingredientId: gin.id, amount: amount, unit: .milliliters, preparation: nil,
        optional: optional
      )
    }
    let recipe = Recipe(
      id: UUID(), name: "Twice Gin", descriptor: "Gin, then more",
      ingredients: [line(60, optional: false), line(15, optional: true)], steps: [],
      updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let view = RecipeDetailView(recipe: recipe, ingredients: [gin], owned: [])

    let labels = try await read(view, until: "milliliters").map(\.label)
    #expect(labels.contains("60 milliliters Gin, Not in your bar"))
    #expect(labels.contains("15 milliliters Gin, Optional, Not in your bar"))
  }

  @Test("recipe detail with no pantry read still speaks milliliters, not ml")
  func detailWithoutPantry() async throws {
    let result = try shipped()
    let martini = try #require(result.recipes.first { $0.name == "Martini" })
    let view = RecipeDetailView(
      recipe: martini, ingredients: IdentifiedArray(uniqueElements: result.ingredients)
    )

    let labels = try await read(view, until: "milliliters").map(\.label)
    #expect(labels.contains("60 milliliters Gin"))
    #expect(labels.contains("10 milliliters Dry vermouth"))
  }

  @Test("an optional line is labelled while the pantry is unread, with no ownership")
  func optionalWithoutPantry() async throws {
    let result = try shipped()
    let martini = try #require(result.recipes.first { $0.name == "Martini" })
    let view = RecipeDetailView(
      recipe: martini, ingredients: IdentifiedArray(uniqueElements: result.ingredients)
    )

    let labels = try await read(view, until: "Lemon peel").map(\.label)
    #expect(labels.contains("Lemon peel, Optional"))
    #expect(!labels.contains { $0.contains("your bar") })
  }
}
