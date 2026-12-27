import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// REC-009, REC-020, REC-033 and REC-035: what VoiceOver is given for the match tiers, read from
/// the accessibility tree of the real views in a window. Stands in for a manual VoiceOver pass
/// (T029); it checks words and traits, not how the reading order feels.
@MainActor
@Suite(.serialized)
struct MatchAccessibilityTests {
  struct Element {
    var label: String
    var isHeader = false
    var isSelected = false
    /// A button or a link.
    var isAction = false
    var isButton = false
    var isLink = false
    var value: String?
    /// Read while the window is up; it is zero afterwards.
    var frame = CGRect.zero
    var object: NSObject?
  }

  /// With `containers`, a labelled group is listed too, ahead of what it holds.
  private static func elements(in object: NSObject, containers: Bool = false) -> [Element] {
    if object.isAccessibilityElement {
      return [
        Element(
          label: object.accessibilityLabel ?? "",
          isHeader: object.accessibilityTraits.contains(.header),
          isSelected: object.accessibilityTraits.contains(.selected),
          isAction: !object.accessibilityTraits.isDisjoint(with: [.button, .link]),
          isButton: object.accessibilityTraits.contains(.button),
          isLink: object.accessibilityTraits.contains(.link),
          value: object.accessibilityValue, frame: object.accessibilityFrame, object: object
        )
      ]
    }
    if let children = object.accessibilityElements as? [NSObject], !children.isEmpty {
      let group =
        containers
        ? object.accessibilityLabel.map { [Element(label: $0, value: object.accessibilityValue)] } ?? []
        : []
      return group + children.flatMap { elements(in: $0, containers: containers) }
    }
    let count = object.accessibilityElementCount()
    if count != NSNotFound, count > 0 {
      return (0..<count).compactMap { object.accessibilityElement(at: $0) as? NSObject }
        .flatMap { elements(in: $0, containers: containers) }
    }
    return (object as? UIView)?.subviews.flatMap { elements(in: $0, containers: containers) } ?? []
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
  func read(
    _ view: some View, until label: String, containers: Bool = false
  ) async throws -> [Element] {
    try await read(view, containers: containers) { found in
      found.contains { $0.label.contains(label) }
    }
  }

  /// As above, waiting until `isReady`, for a state that lands after its label does.
  func read(
    _ view: some View,
    width: CGFloat = 402,
    sizeClass: UIUserInterfaceSizeClass = .compact,
    containers: Bool = false,
    until isReady: ([Element]) -> Bool
  ) async throws -> [Element] {
    let wasEnabled = try Automation.isEnabled()
    try Automation.set(true)
    defer { try? Automation.set(wasEnabled) }
    let scene = try #require(
      UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
    )
    let window = UIWindow(windowScene: scene)
    // Tall, so a lazy stack builds every row the test reads.
    window.frame = CGRect(x: 0, y: 0, width: width, height: 4000)
    // Set here so that the split view's columns do not depend on which simulator runs this.
    window.traitOverrides.horizontalSizeClass = sizeClass
    window.rootViewController = UIHostingController(rootView: view)
    window.isHidden = false
    defer {
      window.isHidden = true
      window.rootViewController = nil
    }
    var found: [Element] = []
    for _ in 0..<50 {
      window.layoutIfNeeded()
      found = Self.elements(in: window, containers: containers)
      if isReady(found) { break }
      try await Task.sleep(for: .milliseconds(100))
    }
    return found
  }

  func shipped() throws -> CatalogLoadResult {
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

    let elements = try await read(CatalogSplitView(store: store), until: "Ready to make")
    for header in ["Worth buying next", "Ready to make", "One ingredient away"] {
      #expect(elements.contains { $0.label == header && $0.isHeader }, "\(header)")
    }
    #expect(
      elements.contains { $0.label.hasPrefix("Boulevardier.") && $0.label.hasSuffix("Needs Bourbon.") }
    )
    // A card speaks its measures in words.
    #expect(
      elements.contains {
        $0.label.hasPrefix("Boulevardier.") && $0.label.contains("1 and a half ounces Bourbon")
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
    let martini = try #require(result.recipes.first { $0.name == "Dry Martini" })
    let match = MatchEngine.match(
      ingredients: result.ingredients, recipes: result.recipes, owned: owned
    )
    let view = RecipeDetailView(
      recipe: martini, ingredients: IdentifiedArray(uniqueElements: result.ingredients),
      owned: owned, match: match.group(of: martini.id)
    )

    let labels = try await read(view, until: "You need").map(\.label)
    #expect(labels.contains("You need one more ingredient"))
    #expect(labels.contains("2 ounces Gin, In your bar"))
    #expect(labels.contains { $0.hasSuffix("Dry vermouth, Not in your bar") })
    #expect(labels.contains("Lemon peel, Optional, Not in your bar"))
    #expect(!labels.contains(""))
  }

  @Test("an ingredient on a required and an optional line labels only the optional line")
  func optionalLabelIsPerLine() async throws {
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    func line(_ amount: Int, optional: Bool) -> RecipeIngredientLine {
      RecipeIngredientLine(
        ingredientId: gin.id, amountQuarters: amount * 4, unit: .milliliters, preparation: nil,
        optional: optional
      )
    }
    let recipe = Recipe(
      id: UUID(), name: "Twice Gin", descriptor: "Gin, then more",
      source: RecipeSource(name: "HomeBar", edition: nil, collection: nil),
      ingredients: [line(60, optional: false), line(15, optional: true)], steps: [],
      updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let view = RecipeDetailView(recipe: recipe, ingredients: [gin], owned: [])

    let labels = try await read(view, until: "ounces").map(\.label)
    #expect(labels.contains("2 ounces Gin, Not in your bar"))
    #expect(labels.contains("half an ounce Gin, Optional, Not in your bar"))
  }

  @Test("recipe detail with no pantry read still speaks milliliters, not ml")
  func detailWithoutPantry() async throws {
    let result = try shipped()
    let martini = try #require(result.recipes.first { $0.name == "Dry Martini" })
    let view = detailView(martini, result, unit: .milliliters)

    let labels = try await read(view, until: "milliliters").map(\.label)
    #expect(labels.contains("60 milliliters Gin"))
    #expect(labels.contains("10 milliliters Dry vermouth"))
  }

  @Test("an optional line is labelled while the pantry is unread, with no ownership")
  func optionalWithoutPantry() async throws {
    let result = try shipped()
    let martini = try #require(result.recipes.first { $0.name == "Dry Martini" })
    let view = RecipeDetailView(
      recipe: martini, ingredients: IdentifiedArray(uniqueElements: result.ingredients)
    )

    let labels = try await read(view, until: "Lemon peel").map(\.label)
    #expect(labels.contains("Lemon peel, Optional"))
    #expect(!labels.contains { $0.contains("your bar") })
  }
}

/// REC-041, REC-042 and UNT-019: the unit control, and measures in the chosen unit, on detail and
/// cards.
extension MatchAccessibilityTests {
  func detailView(
    _ recipe: Recipe, _ result: CatalogLoadResult, unit: DisplayUnit
  ) -> RecipeDetailView {
    RecipeDetailView(
      recipe: recipe, ingredients: IdentifiedArray(uniqueElements: result.ingredients),
      unit: .constant(unit)
    )
  }

  @Test("the Daiquiri in oz is spoken in words on its detail, and the unit control with its choice")
  func detailInOunces() async throws {
    let result = try shipped()
    let daiquiri = try #require(result.recipes.first { $0.name == "Daiquiri" })

    // The segments are built after the lines, and their selection settles after that.
    let options = ["Milliliters", "Ounces", "Parts"]
    let elements = try await read(detailView(daiquiri, result, unit: .ounces)) { found in
      options.allSatisfy { option in
        found.contains { $0.label == option && $0.isSelected == (option == "Ounces") }
      }
    }
    let labels = elements.map(\.label)
    #expect(labels.contains { $0.hasPrefix("2 ounces ") })
    #expect(labels.filter { $0.hasPrefix("three quarters of an ounce ") }.count == 1)
    // The sugar is a spoon measure, which no unit converts.
    #expect(labels.contains("2 barspoons Sugar"))
    #expect(!labels.contains { $0.contains("¾") || $0.contains("milliliters ") })
    let seen = elements.map { "\($0.label)|\($0.isSelected)" }
    for option in options {
      #expect(
        elements.contains { $0.label == option && $0.isSelected == (option == "Ounces") },
        "\(option) in \(seen)"
      )
    }
    let grouped = try await read(
      detailView(daiquiri, result, unit: .ounces), until: "ounces", containers: true
    )
    #expect(grouped.contains { $0.label == "Units" })
  }

  @Test("activating a segment chooses that unit")
  func segmentChooses() async throws {
    let result = try shipped()
    let daiquiri = try #require(result.recipes.first { $0.name == "Daiquiri" })
    let chosen = LockIsolated<[DisplayUnit]>([])
    let view = RecipeDetailView(
      recipe: daiquiri, ingredients: IdentifiedArray(uniqueElements: result.ingredients),
      unit: Binding(get: { .milliliters }, set: { unit in chosen.withValue { $0.append(unit) } })
    )

    let elements = try await read(view) { found in
      found.contains { $0.label == "Parts" }
    }
    let parts = try #require(elements.first { $0.label == "Parts" }?.object as? UIView)
    let control = try #require(sequence(first: parts, next: \.superview).compactMap { $0 as? UISegmentedControl }.first)
    control.selectedSegmentIndex = 2
    control.sendActions(for: .valueChanged)
    #expect(chosen.value == [.parts])
  }

  @Test("the Daiquiri's card speaks the chosen unit")
  func cardInOunces() async throws {
    let result = try shipped()
    let daiquiri = try #require(result.recipes.first { $0.name == "Daiquiri" })
    let card = RecipeCardView(
      recipe: daiquiri, ingredients: IdentifiedArray(uniqueElements: result.ingredients),
      unit: .ounces
    )

    let labels = try await read(card, until: "ounces").map(\.label)
    #expect(labels.contains { $0.contains("2 ounces ") && $0.contains("three quarters of an ounce ") })
    #expect(!labels.contains { $0.contains("milliliters") })
  }

  @Test("a recipe with no volume lines has no unit control")
  func noUnitControlWithoutVolume() async throws {
    let sugar = Ingredient(id: UUID(), name: "Sugar", category: .garnish)
    let recipe = Recipe(
      id: UUID(), name: "Cube", descriptor: "Only a cube",
      source: RecipeSource(name: "HomeBar", edition: nil, collection: nil),
      ingredients: [
        RecipeIngredientLine(
          ingredientId: sugar.id, amountQuarters: 4, unit: nil, preparation: "cube", optional: false
        )
      ],
      steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let view = RecipeDetailView(recipe: recipe, ingredients: [sugar])

    let labels = try await read(view, until: "Sugar").map(\.label)
    #expect(labels.contains("1 Sugar cube"))
    #expect(!labels.contains { ["Units", "Milliliters", "Ounces", "Parts"].contains($0) })
  }

  private func listStore(_ result: CatalogLoadResult) -> StoreOf<CatalogFeature> {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.apply(.success(result))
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

  @Test("choosing oz changes every card")
  func everyCardFollows() async throws {
    let result = try shipped()
    let store = listStore(result)
    store.send(.unitChosen(.ounces))

    let labels = try await read(CatalogSplitView(store: store), until: "ounces").map(\.label)
    let cards = labels.filter { $0.contains("Ingredients:") }
    #expect(cards.count > 1)
    #expect(cards.contains { $0.contains("ounce") })
    #expect(!cards.contains { $0.contains("milliliter") })
  }

  @Test("a unit chosen while the detail is pushed redraws it")
  func pushedDetailFollows() async throws {
    let result = try shipped()
    // The Margarita, because its parts have halves.
    let margarita = try #require(result.recipes.first { $0.name == "Margarita" })
    let store = listStore(result)
    store.send(.select(margarita.id))
    let choosing = Task {
      try await Task.sleep(for: .seconds(1))
      store.send(.unitChosen(.parts))
    }

    let labels = try await read(CatalogSplitView(store: store), until: "3 and a half parts ")
      .map(\.label)
    try await choosing.value
    #expect(labels.contains { $0.hasPrefix("3 and a half parts ") })
    #expect(labels.contains { $0.hasPrefix("1 and a half parts ") })
    #expect(labels.contains { $0.hasPrefix("1 part ") })
  }

  @Test("PAN-029: the category menu says that it filters")
  func categoryMenuLabel() async throws {
    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    state.status = .loaded([Ingredient(id: UUID(), name: "Gin", category: .spirit)])
    let store = Store(initialState: state) {
      IngredientsFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { [] }, setOwned: { _, _ in }, observe: { AsyncStream { $0.finish() } }
      )
    }

    let labels = try await read(IngredientsView(store: store), until: "Filter by category")
      .map(\.label)
    #expect(labels.filter { $0 == "Filter by category" }.count == 1)
    #expect(!labels.contains("Categories"))
  }
}
