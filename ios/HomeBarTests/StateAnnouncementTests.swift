import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// SHL-034 and PAN-018: what each empty, nothing-visible and error message posts to VoiceOver, and
/// when, read from a recording poster under the real views in a window. An extension of the
/// serialized suite, whose window these share the screen with.
extension MatchAccessibilityTests {
  struct Message: CustomTestStringConvertible, Sendable {
    let testDescription: String
    let expected: ScreenAnnouncement
    let view: @MainActor @Sendable () -> AnyView
  }

  nonisolated static let messages: [Message] = [
    Message(
      testDescription: "empty recipe list",
      expected: ScreenAnnouncement(
        text: "No recipes yet. The catalog is empty.", politeness: .polite
      ),
      view: { AnyView(CatalogEmptyView()) }
    ),
    Message(
      testDescription: "unreadable recipe list",
      expected: ScreenAnnouncement(
        text: "Error. Couldn't load recipes. Something went wrong reading the catalog.",
        politeness: .assertive
      ),
      view: { AnyView(CatalogErrorView()) }
    ),
    Message(
      testDescription: "empty ingredient catalog",
      expected: ScreenAnnouncement(text: Copy.EmptyCatalog.announcement, politeness: .polite),
      view: { AnyView(IngredientsEmptyView()) }
    ),
    Message(
      testDescription: "unreadable ingredient catalog",
      expected: ScreenAnnouncement(text: Copy.Unreadable.announcement, politeness: .assertive),
      view: { AnyView(IngredientsErrorView()) }
    ),
    Message(
      testDescription: "nothing matched",
      expected: ScreenAnnouncement(text: Copy.NoMatches.announcement, politeness: .polite),
      view: { AnyView(IngredientsNothingVisibleView(emptiness: .noMatches) {} clear: {}) }
    ),
    Message(
      testDescription: "empty bar",
      expected: ScreenAnnouncement(text: Copy.EmptyPantry.announcement, politeness: .polite),
      view: { AnyView(IngredientsNothingVisibleView(emptiness: .barIsEmpty) {} clear: {}) }
    )
  ]

  /// What VoiceOver stops on in each message, in order: the drawing above it is not among them.
  nonisolated static let stops: [[String]] = [
    ["No recipes yet. The catalog is empty."],
    ["Error. Couldn't load recipes. Something went wrong reading the catalog."],
    [Copy.EmptyCatalog.announcement],
    [Copy.Unreadable.announcement],
    [Copy.NoMatches.heading, Copy.NoMatches.body, Copy.Controls.clearFilters],
    [Copy.EmptyPantry.heading, Copy.EmptyPantry.body, Copy.Controls.clearFilters]
  ]

  @Test(
    "a message's drawing is no stop, and it reads as before",
    arguments: zip(messages, stops))
  func messageStops(message: Message, stops: [String]) async throws {
    let elements = try await read(message.view(), until: stops[0])
    #expect(elements.map(\.label) == stops)
  }

  @Test("the recipe prompt is one stop, and the favorites note a heading and its text")
  func otherMessageStops() async throws {
    let prompt = try await read(CatalogPromptView(), until: Copy.Prompt.heading)
    #expect(prompt.map(\.label) == [Copy.Prompt.announcement])
    let note = try await read(EmptyFavoritesView(announce: { _ in }), until: Copy.Favorites.emptyTitle)
    #expect(note.map(\.label) == [Copy.Favorites.emptyTitle, Copy.Favorites.emptyBody])
    #expect(note.map(\.isHeader) == [true, false])
  }

  /// Hosts `view` with a recording poster for as long as `body` runs.
  private func recording(
    _ view: some View,
    _ body: (UIWindow, LockIsolated<[ScreenAnnouncement]>) async throws -> Void
  ) async throws {
    let posted = LockIsolated<[ScreenAnnouncement]>([])
    let poster = AnnouncementPoster { announcement in
      posted.withValue { $0.append(announcement) }
    }
    let scene = try #require(
      UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
    )
    let window = UIWindow(windowScene: scene)
    window.frame = CGRect(x: 0, y: 0, width: 402, height: 874)
    window.rootViewController = UIHostingController(
      rootView: view.environment(\.announcementPoster, poster)
    )
    window.isHidden = false
    defer {
      window.isHidden = true
      window.rootViewController = nil
    }
    window.layoutIfNeeded()
    try await body(window, posted)
  }

  /// Waits for `count` posts, then long enough for one too many to arrive.
  private func settle(
    _ window: UIWindow, _ posted: LockIsolated<[ScreenAnnouncement]>, count: Int
  ) async throws {
    for _ in 0..<50 {
      window.layoutIfNeeded()
      if posted.value.count >= count { break }
      try await Task.sleep(for: .milliseconds(100))
    }
    for _ in 0..<5 {
      window.layoutIfNeeded()
      try await Task.sleep(for: .milliseconds(100))
    }
  }

  @Test("each message posts its announcement once, when it appears", arguments: messages)
  func messageIsAnnounced(message: Message) async throws {
    try await recording(message.view()) { window, posted in
      try await settle(window, posted, count: 1)
      #expect(posted.value == [message.expected])
    }
  }

  @Test(
    "REC-087: loading recipes is one element, with one pane or two, and nothing in it is a stop",
    arguments: [(402.0, UIUserInterfaceSizeClass.compact), (1032, .regular)]
  )
  func recipesLoading(width: Double, sizeClass: UIUserInterfaceSizeClass) async throws {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    let store = Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { [] }, setOwned: { _, _ in }, observe: { AsyncStream { $0.finish() } }
      )
      $0.recipePreferences = .testValue
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }

    // The width the list has, which an iPhone Duo's side bar makes less than the window's.
    var safeWidth: CGFloat = 0
    let elements = try await read(
      CatalogSplitView(store: store), width: width, height: 874, sizeClass: sizeClass,
      inspect: { safeWidth = $0.safeAreaLayoutGuide.layoutFrame.width },
      until: { found in found.contains { $0.label == "Loading recipes" } }
    )

    // The rest is the system's, the title and the unnamed edge between two columns: no Favorites
    // button and no "Choose a drink".
    let labels = elements.map(\.label).filter { !$0.isEmpty && $0 != Copy.Destination.recipes }
    #expect(labels == ["Loading recipes"])
    #expect(elements.filter(\.isAction).map(\.label) == [])
    // With two panes it is in the list's column.
    let frame = try #require(elements.first { $0.label == "Loading recipes" }).frame
    #expect(sizeClass == .compact ? frame.width == safeWidth : frame.maxX < width / 2, "\(frame)")
  }

  @Test("loading and the recipe prompt announce nothing")
  func nothingElseIsAnnounced() async throws {
    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    let view = VStack {
      CatalogLoadingView()
      IngredientsView(store: Store(initialState: state) { IngredientsFeature() })
      CatalogPromptView()
    }
    try await recording(view) { window, posted in
      try await settle(window, posted, count: 0)
      #expect(posted.value == [])
    }
  }

  @Test("polite is posted at low priority, assertive at high, and the narrowing text as before")
  func priorities() {
    func priority(
      _ politeness: ScreenAnnouncement.Politeness
    ) -> AttributeScopes.AccessibilityAttributes.AnnouncementPriorityAttribute.Value? {
      ScreenAnnouncement(text: "Text", politeness: politeness).attributed
        .accessibilitySpeechAnnouncementPriority
    }
    #expect(priority(.polite) == .low)
    #expect(priority(.assertive) == .high)
    #expect(priority(.standard) == nil)
  }

  /// The list takes the app's language and the device's region, so this holds only on a US English
  /// run, not on the Turkish one.
  @Test(
    "a card's lines are joined as the system joins a list",
    .enabled(if: Locale.current.identifier == "en_US"),
    arguments: [
      (["Gin"], "Gin"), (["Gin", "Rum"], "Gin and Rum"), (["Gin", "Rum", "Rye"], "Gin, Rum, and Rye")
    ]
  )
  func cardList(names: [String], list: String) {
    let ingredients = names.map { Ingredient(id: UUID(), name: $0, category: .spirit) }
    let recipe = Recipe(
      id: UUID(), name: "Mix", descriptor: "Stirred", source: nil,
      ingredients: ingredients.map {
        RecipeIngredientLine(
          ingredientId: $0.id, amountQuarters: nil, unit: nil, preparation: nil, optional: false
        )
      },
      steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )
    let label = recipe.accessibilityLabel(
      in: IdentifiedArray(uniqueElements: ingredients), unit: .milliliters
    )
    #expect(label == "Mix. Stirred. Ingredients: \(list).")
  }

  @Test("a filter posts the narrowing text, then the message, once each time the message appears")
  func ingredientFilterAnnouncements() async throws {
    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    state.status = .loaded([
      Ingredient(id: UUID(), name: "Gin", category: .spirit),
      Ingredient(id: UUID(), name: "Rum", category: .spirit)
    ])
    let store = Store(initialState: state) { IngredientsFeature() }
    let narrowing = ScreenAnnouncement(
      text: Copy.narrowing(visible: 0, total: 2), politeness: .standard
    )
    let noMatches = ScreenAnnouncement(text: Copy.NoMatches.announcement, politeness: .polite)
    let emptyBar = ScreenAnnouncement(text: Copy.EmptyPantry.announcement, politeness: .polite)

    try await recording(IngredientsView(store: store)) { window, posted in
      /// Makes `change` and checks what it posted.
      @MainActor func expect(
        _ expected: [ScreenAnnouncement],
        after change: @MainActor () -> Void,
        sourceLocation: SourceLocation = #_sourceLocation
      ) async throws {
        posted.setValue([])
        change()
        try await settle(window, posted, count: expected.count)
        #expect(posted.value == expected, sourceLocation: sourceLocation)
      }

      try await expect([]) {}
      try await expect([narrowing, noMatches]) { store.send(.queryChanged("x")) }
      // Another letter, still nothing.
      try await expect([]) { store.send(.queryChanged("xq")) }
      // The message is replaced; the count it narrows to is the same.
      try await expect([emptyBar]) { store.send(.ownedOnlyChanged(true)) }
      // A change of width.
      try await expect([]) { window.frame.size.width = 1032 }
      try await expect([]) { store.send(.clearFilters) }
      try await expect([narrowing, noMatches]) { store.send(.queryChanged("x")) }
    }
  }

  @Test("the recipe list posts its count when a search or filter changes it (REC-094)")
  func recipeFilterAnnouncements() async throws {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.apply(.success(try shipped()))
    let store = Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
    func count(_ visible: Int) -> ScreenAnnouncement {
      ScreenAnnouncement(
        text: Copy.Filters.narrowing(visible: visible, total: 105), politeness: .standard
      )
    }

    try await recording(NavigationStack { CatalogListView(store: store) }) { window, posted in
      /// Makes `change` and checks what it posted.
      @MainActor func expect(
        _ expected: [ScreenAnnouncement],
        after change: @MainActor () -> Void,
        sourceLocation: SourceLocation = #_sourceLocation
      ) async throws {
        posted.setValue([])
        change()
        try await settle(window, posted, count: expected.count)
        #expect(posted.value == expected, sourceLocation: sourceLocation)
      }

      try await expect([]) {}
      try await expect([count(4)]) { store.send(.searchChanged("sour")) }
      // Other text, the same drinks.
      try await expect([]) { store.send(.searchChanged("SOUR")) }
      try await expect([]) { store.send(.filtersCleared) }
      try await expect([count(27)]) {
        store.send(.filtersOpened)
        store.send(.liquorChoiceToggled("Gin"))
        store.send(.showTapped)
      }
      try await expect([]) { store.send(.filtersCleared) }
      // The message is not posted through this recorder: it is checked below.
      try await expect([count(0)]) { store.send(.searchChanged("zzz")) }
      try await expect([]) { store.send(.searchChanged("zzzz")) }
    }
  }

  @Test("the recipe list's \"No matches\" announces itself once, when it appears (REC-025)")
  func noMatchingRecipesAnnounced() async throws {
    let announced = LockIsolated<[String]>([])
    let view = NoMatchingRecipesView(
      announce: { text in announced.withValue { $0.append(text) } }, clear: {}
    )
    _ = try await read(view, until: Copy.Filters.noMatchesHeading)
    #expect(announced.value == [Copy.Filters.noMatchesAnnouncement])
  }

  struct Return: CustomTestStringConvertible, Sendable {
    let testDescription: String
    let recipes: CatalogFeature.State.Status
    let recipeMessage: ScreenAnnouncement
    let ingredients: IngredientsFeature.State.Status
    var query = ""
    let ingredientMessage: ScreenAnnouncement
  }

  nonisolated static let returns: [Return] = [
    Return(
      testDescription: "empty recipe list, nothing matched",
      recipes: .empty,
      recipeMessage: messages[0].expected,
      ingredients: .loaded([Ingredient(id: UUID(), name: "Gin", category: .spirit)]),
      query: "x",
      ingredientMessage: messages[4].expected
    ),
    Return(
      testDescription: "unreadable recipe list, unreadable ingredient catalog",
      recipes: .failed(.unreadable),
      recipeMessage: messages[1].expected,
      ingredients: .failed(.unreadable),
      ingredientMessage: messages[3].expected
    )
  ]

  /// Each destination shows its own message, so what a switch posts also shows that the other
  /// destination appeared.
  @Test("a message is posted once more on coming back to its destination", arguments: returns)
  func returningAnnouncesAgain(scenario: Return) async throws {
    var state = RootFeature.State()
    state.catalog.hasStartedLoading = true
    state.catalog.status = scenario.recipes
    state.ingredients.hasStartedLoading = true
    state.ingredients.status = scenario.ingredients
    state.ingredients.criteria.query = scenario.query
    let store = Store(initialState: state) {
      RootFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { [] }, setOwned: { _, _ in }, observe: { AsyncStream { $0.finish() } }
      )
      $0.recipePreferences = .testValue
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }

    try await recording(RootView(store: store)) { window, posted in
      try await settle(window, posted, count: 1)
      #expect(posted.value == [scenario.recipeMessage])

      // Twice over: the first visit to Ingredients builds it, the second comes back to it.
      for _ in 0..<2 {
        for (destination, message) in [
          (RootFeature.Destination.ingredients, scenario.ingredientMessage),
          (.recipes, scenario.recipeMessage)
        ] {
          posted.setValue([])
          store.send(.destinationSelected(destination))
          try await settle(window, posted, count: 1)
          #expect(posted.value == [message], "after switching to \(destination)")
        }
      }
    }
  }
}
