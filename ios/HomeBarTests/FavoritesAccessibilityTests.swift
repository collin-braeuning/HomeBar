import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// REC-022, REC-023, REC-038: the hearts and the filter as VoiceOver gets them, and what activating them
/// does. An extension of the serialized suite, which these share the accessibility switch with.
extension MatchAccessibilityTests {
  private func favoritesStore(
    _ result: CatalogLoadResult,
    favorites: Set<UUID> = [],
    favoritesOnly: Bool = false,
    opened: LockIsolated<[URL]> = LockIsolated([])
  ) -> StoreOf<CatalogFeature> {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.apply(.success(result))
    state.favorites = favorites
    state.filter.favoritesOnly = favoritesOnly
    // Nothing is emitted, so what the list shows is the state set here.
    var preferences = RecipePreferencesClient.testValue
    preferences.setFavorite = { _, _ in }
    return Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { [] }, setOwned: { _, _ in }, observe: { AsyncStream { $0.finish() } }
      )
      $0.recipePreferences = preferences
      $0.diagnostics = FixtureLoader.silentDiagnostics
      $0.openURL = OpenURLEffect { url in
        opened.withValue { $0.append(url) }
        return true
      }
    }
  }

  private func negroni(_ result: CatalogLoadResult) throws -> Recipe {
    try #require(result.recipes.first { $0.name == "Negroni" })
  }

  @Test(
    "a card's heart is its own element, named for its recipe, 44 pt, and does not open it",
    arguments: [DynamicTypeSize.large, .accessibility5]
  )
  func rowHeart(size: DynamicTypeSize) async throws {
    let result = try shipped()
    let recipe = try negroni(result)
    let store = favoritesStore(result, favorites: [recipe.id], favoritesOnly: true)
    let view = CatalogSplitView(store: store).environment(\.dynamicTypeSize, size)

    let elements = try await read(view, until: "Negroni")
    let heart = try #require(elements.first { $0.label == "Remove Negroni from favorites" })
    let card = try #require(elements.first { $0.label.hasPrefix("Negroni.") })
    #expect(heart.isSelected)
    let (heartFrame, cardFrame) = (heart.frame, card.frame)
    // Rounded: a 44 pt frame can come back as 43.999999999999986.
    #expect(heartFrame.width.rounded() >= 44 && heartFrame.height.rounded() >= 44)
    #expect(cardFrame.contains(heartFrame))
    #expect(heartFrame.midX > cardFrame.midX)
    #expect(heartFrame.minY - cardFrame.minY < heartFrame.height)
    if size.isAccessibilitySize {
      // A row of its own, above the name (REC-077).
      #expect(abs(heartFrame.minY - cardFrame.minY - RecipeCardStyle.largeTextHeartInset) <= 2)
    } else {
      // Centred on the name's first line, which starts below the card's inset.
      let lineCentre = cardFrame.minY + RecipeCardStyle.inset + titleHeight(size) / 2
      #expect(abs(heartFrame.midY - lineCentre) <= 2)
    }
  }

  private func titleHeight(_ size: DynamicTypeSize) -> CGFloat {
    let category: UIContentSizeCategory =
      size == .large ? .large : .accessibilityExtraExtraExtraLarge
    let traits = UITraitCollection(preferredContentSizeCategory: category)
    return UIFont.preferredFont(forTextStyle: .title3, compatibleWith: traits).lineHeight
  }

  @Test("the heart's room adds no height to a card: its name and descriptor stay together")
  func rowHeartAddsNoHeight() throws {
    let result = try shipped()
    let recipe = try negroni(result)
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    let base = MeasureFormatter.base(lines: recipe.ingredients)
    // The card's text alone, laid out as the card lays it out.
    let text = VStack(alignment: .leading, spacing: 0) {
      Text(recipe.name).font(RecipeCardStyle.titleFont(inPane: false))
      Text(recipe.descriptor).font(RecipeCardStyle.descriptorFont)
        .padding(.top, RecipeCardStyle.descriptorGap)
      VStack(alignment: .leading, spacing: 0) {
        ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
          Text(line.cardText(in: ingredients, unit: .standard, base: base))
            .font(RecipeCardStyle.lineFont)
        }
      }
      .padding(.top, RecipeCardStyle.linesGap)
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .padding(RecipeCardStyle.inset)
    .padding(.leading, RecipeCardStyle.sideWidth(inPane: false))

    func height(_ view: some View) -> CGFloat {
      UIHostingController(rootView: view.environment(\.dynamicTypeSize, .large))
        .sizeThatFits(in: CGSize(width: 370, height: 2000)).height
    }
    let card = RecipeCardView(recipe: recipe, ingredients: ingredients)
    #expect(abs(height(card) - height(text)) <= 1)
  }

  @Test("activating a card's heart favorites the recipe and opens nothing")
  func rowHeartActivates() async throws {
    let result = try shipped()
    let first = try #require(result.recipes.first)
    let store = favoritesStore(result)

    let elements = try await read(CatalogSplitView(store: store), until: first.name)
    let heart = try #require(elements.first { $0.label == "Add \(first.name) to favorites" })
    #expect(!heart.isSelected)
    #expect(try #require(heart.object).accessibilityActivate())
    try await Task.sleep(for: .milliseconds(100))
    #expect(store.favorites == [first.id])
    #expect(store.selectedRecipeID == nil)
  }

  @Test("the Filter button says how many are on, and the empty note leaves it reachable")
  func filterStates() async throws {
    let result = try shipped()

    let off = try await read(CatalogSplitView(store: favoritesStore(result)), until: "Filter")
    let button = try #require(off.first { $0.label == "Filter" })
    #expect(button.value == "None on")
    #expect(!off.contains { $0.label == "Favorites" })

    let store = favoritesStore(result, favoritesOnly: true)
    let filtered = try await read(CatalogSplitView(store: store), until: "No favorites yet")
    #expect(filtered.contains { $0.label == "No favorites yet" && $0.isHeader })
    #expect(filtered.contains { $0.label == "Tap the heart on a recipe to add it here." })
    // The count is announced, not shown (REC-094).
    #expect(!filtered.contains { $0.label.hasPrefix("Showing") })
    #expect(!filtered.contains { $0.label.contains("Ingredients:") })
    let back = try #require(filtered.first { $0.label == "Filter" })
    #expect(back.value == "1 on")
    #expect(try #require(back.object).accessibilityActivate())
    try await Task.sleep(for: .milliseconds(100))
    #expect(store.sheet?.choices.favoritesOnly == true)
  }

  @Test("the empty note is announced, title and body, when it appears")
  func emptyNoteAnnounced() async throws {
    let announced = LockIsolated<[String]>([])
    let view = EmptyFavoritesView { text in announced.withValue { $0.append(text) } }

    _ = try await read(view) { _ in !announced.value.isEmpty }
    #expect(announced.value == ["No favorites yet. Tap the heart on a recipe to add it here."])
  }

  @Test("the detail's heart states whether the recipe is a favorite")
  func detailHeart() async throws {
    let result = try shipped()
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    let recipe = try negroni(result)
    for isFavorite in [false, true] {
      let view = NavigationStack {
        RecipeDetailView(recipe: recipe, ingredients: ingredients, isFavorite: isFavorite)
      }
      let label = isFavorite ? "Remove from favorites" : "Add to favorites"
      let elements = try await read(view, until: label)
      let heart = try #require(elements.first { $0.label == label })
      #expect(heart.isSelected == isFavorite)
    }
  }

  @Test("unfavorited from a pushed detail with the filter on, the detail stays")
  func pushedDetailStays() async throws {
    let result = try shipped()
    let recipe = try negroni(result)
    let store = favoritesStore(result, favorites: [recipe.id], favoritesOnly: true)
    store.send(.select(recipe.id))
    let tapping = Task {
      try await Task.sleep(for: .seconds(1))
      store.send(.favoriteTapped(recipe.id))
    }

    // The navigation bar updates the selected trait a moment after the label.
    let elements = try await read(CatalogSplitView(store: store)) { found in
      found.contains { $0.label == "Add to favorites" && !$0.isSelected }
    }
    try await tapping.value
    let seen = elements.filter { $0.label.contains("favorites") }
      .map { "\($0.label)|\($0.isSelected)|\($0.value ?? "-")" }
    #expect(elements.contains { $0.label == "Add to favorites" && !$0.isSelected }, "SEEN \(seen)")
    #expect(elements.contains { $0.label == "Negroni" && $0.isHeader })
    #expect(store.selectedRecipeID == recipe.id)
  }
}

/// REC-056 and REC-057: the source line. Here because `MatchAccessibilityTests.swift` is near
/// its length limit.
extension MatchAccessibilityTests {
  @Test(
    "the source is one plain element, last on detail, with steps and without",
    arguments: [["Stir."], []]
  )
  func sourceIsLast(steps: [String]) async throws {
    // Inline: every shipped recipe has steps, and a source with a link.
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    let recipe = Recipe(
      id: UUID(), name: "Neat", descriptor: "Gin, alone",
      source: RecipeSource(name: "HomeBar", edition: nil, collection: nil),
      ingredients: [
        RecipeIngredientLine(
          ingredientId: gin.id, amountQuarters: 240, unit: .milliliters, preparation: nil,
          optional: false
        )
      ],
      steps: steps, updatedAt: .distantPast, deletedAt: nil, ownerId: nil
    )

    let view = RecipeDetailView(recipe: recipe, ingredients: [gin])
    let elements = try await read(view, until: "Source, HomeBar")
    let sources = elements.filter { $0.label.contains("Source") }
    #expect(sources.map(\.label) == ["Source, HomeBar"])
    let source = try #require(sources.first)
    #expect(!source.isHeader)
    #expect(!source.isAction)
    // Last as read, and lowest on screen.
    #expect(elements.last?.label == "Source, HomeBar", "\(elements.map(\.label))")
    #expect(elements.allSatisfy { $0.frame.maxY <= source.frame.maxY })
  }

  @Test(
    "a shipped recipe's source is a link, last on detail",
    arguments: ["Daiquiri", "Old Fashioned"]
  )
  func shippedSourceIsLast(name: String) async throws {
    let result = try shipped()
    let recipe = try #require(result.recipes.first { $0.name == name })

    let spoken = "Source, IBA Official Cocktails, 2023"
    let elements = try await read(detailView(recipe, result, unit: .standard), until: spoken)
    let sources = elements.filter { $0.label.hasPrefix("Source") }
    #expect(sources.map(\.label) == [spoken])
    let source = try #require(sources.first)
    #expect(source.isLink)
    #expect(elements.last?.label == spoken, "\(elements.map(\.label))")
    #expect(elements.allSatisfy { $0.frame.maxY <= source.frame.maxY })
  }

  @Test("a source with every field is read with no symbols")
  func sourceWithEveryField() async throws {
    let result = try FixtureLoader.client(fixture: "valid-minimal.json").load()
    let recipe = try #require(result.recipes.last)

    let spoken = "Source, IBA Official Cocktails, 2023, The Unforgettables"
    let labels = try await read(detailView(recipe, result, unit: .standard), until: spoken)
      .map(\.label)
    #expect(labels.last == spoken, "\(labels)")
  }

  @Test(
    "a linked source is one link with the same words, 44 pt, and activating it opens the address",
    arguments: [DynamicTypeSize.large, .accessibility5]
  )
  func linkedSource(size: DynamicTypeSize) async throws {
    let result = try FixtureLoader.client(fixture: "source-fields.json").load()
    let recipe = try #require(result.recipes.first)
    let opened = LockIsolated<[URL]>([])
    let store = favoritesStore(result, opened: opened)
    store.send(.select(recipe.id))

    let spoken = "Source, IBA Official Cocktails, 2023, The Unforgettables"
    let view = CatalogSplitView(store: store).environment(\.dynamicTypeSize, size)
    let elements = try await read(view, until: spoken)
    // By prefix: this fixture's descriptor also starts its sentence with "Source".
    let sources = elements.filter { $0.label.hasPrefix("Source,") || $0.label.hasPrefix("Source:") }
    #expect(sources.map(\.label) == [spoken])
    let source = try #require(sources.first)
    #expect(source.isLink)
    #expect(!source.isButton)
    #expect(source.frame.height >= 44)
    #expect(try #require(source.object).accessibilityActivate())
    try await Task.sleep(for: .milliseconds(100))
    #expect(opened.value == [recipe.source?.url])
  }

  @Test("a recipe with no source has no element mentioning it")
  func noSource() async throws {
    let result = try FixtureLoader.client(fixture: "source-fields.json").load()
    let recipe = try #require(result.recipes.last)
    #expect(recipe.source == nil)

    let view = detailView(recipe, result, unit: .standard)
    let elements = try await read(view, until: "Step 1. Stir.")
    #expect(elements.contains { $0.label == "Step 1. Stir." })
    // This fixture's name is "No Source", so the recipe's own words are set aside.
    let others = elements.filter { $0.label != recipe.name && $0.label != recipe.descriptor }
    #expect(
      !others.contains { "\($0.label) \($0.value ?? "")".contains("Source") },
      "\(others.map(\.label))"
    )
  }

  @Test("no element of the recipe list mentions the source")
  func listHasNoSource() async throws {
    let result = try shipped()
    let store = favoritesStore(result)

    let elements = try await read(CatalogSplitView(store: store), until: "Ingredients:")
    #expect(elements.contains { $0.label.contains("Ingredients:") })
    #expect(
      !elements.contains { "\($0.label) \($0.value ?? "")".contains("Source") },
      "\(elements.map(\.label))"
    )
  }
}
