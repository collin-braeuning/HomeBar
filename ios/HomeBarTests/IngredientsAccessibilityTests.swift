import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// PAN-007 and PAN-008: what VoiceOver is given for the ingredient rows, and everything else on
/// the screen that can be pressed. An extension of the serialized suite, whose window these share
/// the screen with. What the row's action is called is not asserted here.
extension MatchAccessibilityTests {
  /// Every button the screen may have besides its rows; "Search" is the system's, from
  /// `searchable`. None adds, renames, recategorises or removes an ingredient (PAN-007); a button
  /// not listed here fails.
  private static let barButtons = [Copy.Controls.categories, Copy.Controls.ownedOnly]
  private static let toolbarButtons = barButtons + ["Search"]

  /// The names of every navigation bar item. A text button there is missing from the tree `read`
  /// walks, so the bar is asked for its items as well.
  private static func barItems(in view: UIView) -> [String] {
    var names: [String] = []
    if let item = (view as? UINavigationBar)?.topItem {
      let groups = item.leadingItemGroups + item.centerItemGroups + item.trailingItemGroups
      names = groups.flatMap(\.barButtonItems).map { $0.accessibilityLabel ?? $0.title ?? "unnamed" }
    }
    return names + view.subviews.flatMap { barItems(in: $0) }
  }

  /// Wide enough that all the shipped ingredients are within the window's height, so the lazy grid
  /// builds every row.
  private static let allRowsWidth: CGFloat = 2000

  private struct Screen {
    let store: StoreOf<IngredientsFeature>
    let writes: LockIsolated<[String]>
    let ingredients: [Ingredient]
  }

  private func screen(owning names: [String], query: String = "") throws -> Screen {
    let all = IngredientsFeature.ordered(try shipped().ingredients)
    let owned = Set(
      try names.map { name in try #require(all.first { $0.name == name }).id }
    )
    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    state.status = .loaded(IdentifiedArray(uniqueElements: all))
    state.owned = owned
    state.criteria.query = query
    let writes = LockIsolated<[String]>([])
    let store = Store(initialState: state) {
      IngredientsFeature()
    } withDependencies: {
      $0.pantry = PantryClient(
        owned: { owned },
        setOwned: { id, isOwned in writes.withValue { $0.append("\(id) \(isOwned)") } },
        observe: { AsyncStream { $0.finish() } }
      )
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
    return Screen(store: store, writes: writes, ingredients: all)
  }

  func rowLabel(_ ingredient: Ingredient, owned: Bool) -> String {
    "\(ingredient.name), \(ingredient.category.displayName), \(owned ? "owned" : "not owned")"
  }

  @Test("each ingredient row is one button reading name, category and ownership, and nothing more")
  func ingredientRows() async throws {
    let screen = try screen(owning: ["Gin", "Campari"])
    let owned = screen.store.owned
    let expected = screen.ingredients.map { rowLabel($0, owned: owned.contains($0.id)) }

    var barItems: [String] = []
    let elements = try await read(
      IngredientsView(store: screen.store), width: Self.allRowsWidth,
      inspect: { barItems = Self.barItems(in: $0) },
      until: { found in
        Set(expected).isSubset(of: found.map(\.label))
          && Self.toolbarButtons.allSatisfy { button in found.contains { $0.label == button } }
      }
    )

    #expect(expected.contains("Gin, Spirit, owned"))
    for (ingredient, label) in zip(screen.ingredients, expected) {
      // Anything else that speaks of this ingredient, its texts read apart or a second control,
      // is a second element (PAN-008).
      let speaking = elements.filter {
        $0.label == ingredient.name || $0.label.hasPrefix("\(ingredient.name), ")
      }
      #expect(speaking.map(\.label) == [label])
      for row in speaking {
        #expect(row.isButton, "\(label)")
        #expect(!row.isLink, "\(label)")
        #expect(!row.isAdjustable, "\(label)")
        #expect(row.customActions == [], "\(label)")
      }
    }
    // PAN-007: no other control.
    let rows = Set(expected)
    let others = elements.filter { !rows.contains($0.label) }
    #expect(others.filter(\.isAction).map(\.label).sorted() == Self.toolbarButtons.sorted())
    #expect(barItems.sorted() == Self.barButtons.sorted())
    #expect(others.filter { $0.isAdjustable || !$0.customActions.isEmpty }.map(\.label) == [])
  }

  @Test("a narrowed screen adds only the control that clears the filters")
  func narrowedControls() async throws {
    let screen = try screen(owning: [], query: "gin")
    let rows = Set(screen.store.visible.map { rowLabel($0, owned: false) })
    let known = (Self.toolbarButtons + [Copy.Controls.clearFilters]).sorted()

    var barItems: [String] = []
    let elements = try await read(
      IngredientsView(store: screen.store), width: Self.allRowsWidth,
      inspect: { barItems = Self.barItems(in: $0) },
      until: { found in
        rows.isSubset(of: found.map(\.label))
          && known.allSatisfy { button in found.contains { $0.label == button } }
      }
    )

    #expect(!rows.isEmpty)
    let others = elements.filter { !rows.contains($0.label) }
    #expect(others.filter(\.isAction).map(\.label).sorted() == known)
    #expect(barItems.sorted() == Self.barButtons.sorted())
    #expect(others.filter { $0.isAdjustable || !$0.customActions.isEmpty }.map(\.label) == [])
  }

  @Test("activating a row changes only that ingredient's mark, at once", arguments: [false, true])
  func activatingARow(wasOwned: Bool) async throws {
    let screen = try screen(owning: wasOwned ? ["Gin", "Campari"] : ["Campari"])
    let gin = try #require(screen.ingredients.first { $0.name == "Gin" })
    let before = rowLabel(gin, owned: wasOwned)
    let after = rowLabel(gin, owned: !wasOwned)
    var expectedState = screen.store.state
    if wasOwned {
      expectedState.owned.remove(gin.id)
    } else {
      expectedState.owned.insert(gin.id)
    }

    var initial: [String] = []
    var activated = false
    var readsSince = 0
    let elements = try await read(
      IngredientsView(store: screen.store), width: Self.allRowsWidth
    ) { found in
      if initial.isEmpty {
        guard let row = found.first(where: { $0.label == before }),
          Self.toolbarButtons.allSatisfy({ button in found.contains { $0.label == button } })
        else { return false }
        initial = found.map(\.label)
        activated = row.object?.accessibilityActivate() ?? false
        return false
      }
      // A second of reads after the activation, so that a dialog or a push would be on screen.
      readsSince += 1
      return readsSince >= 10
    }

    #expect(activated)
    // The screen as it was, but for that row's words: nothing asked for confirmation, and nothing
    // was pushed or switched (PAN-007).
    #expect(elements.map(\.label) == initial.map { $0 == before ? after : $0 })
    #expect(screen.store.state == expectedState)
    #expect(screen.writes.value == ["\(gin.id) \(!wasOwned)"])
  }

  @Test(
    "PAN-068: a row is as tall as its tallest tile",
    arguments: [DynamicTypeSize.large, .accessibility5])
  func rowHeights(size: DynamicTypeSize) async throws {
    let all = [
      Ingredient(id: UUID(), name: "Gin", category: .spirit),
      Ingredient(id: UUID(), name: "Elderflower liqueur from the far hills beyond the river", category: .liqueur),
      Ingredient(id: UUID(), name: "Lime", category: .garnish),
      Ingredient(id: UUID(), name: "Cola", category: .mixer)
    ]
    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    state.status = .loaded(IdentifiedArray(uniqueElements: all))
    let store = Store(initialState: state) {
      IngredientsFeature()
    }
    let labels = all.map { rowLabel($0, owned: false) }

    // Wide enough for two columns at the default text size and, at an accessibility size, four.
    let width: CGFloat = size.isAccessibilitySize ? 1400 : 600
    var frames: [CGRect] = []
    _ = try await read(
      IngredientsView(store: store).dynamicTypeSize(size), width: width
    ) { found in
      frames = labels.compactMap { label in
        found.first { $0.label == label }?.object?.accessibilityFrame
      }
      return frames.count == labels.count
    }

    try #require(frames.count == 4)
    // The first two share a row: the wrapped name makes both taller than a short row.
    try #require(frames[0].minY == frames[1].minY)
    #expect(abs(frames[0].height - frames[1].height) < 0.5)
    let shortRow = try #require(frames.first { $0.minY > frames[0].minY })
    #expect(frames[0].height > shortRow.height)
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

  @Test(
    "PAN-072: Clear filters is its own element and can be scrolled to at the largest text size",
    arguments: [IngredientsFeature.State.Emptiness.noMatches, .barIsEmpty])
  func clearFiltersInReach(emptiness: IngredientsFeature.State.Emptiness) async throws {
    let view = IngredientsNothingVisibleView(emptiness: emptiness) {} clear: {}
    var reachable: CGFloat = 0
    var button: Element?
    // A short landscape window.
    _ = try await read(
      view.dynamicTypeSize(.accessibility5), width: 667, height: 375,
      inspect: { window in
        if let scroll = Self.scrollView(in: window) {
          reachable = scroll.convert(CGRect(origin: .zero, size: scroll.contentSize), to: nil).maxY
        }
      },
      until: { found in
        button = found.first { $0.label == Copy.Controls.clearFilters }
        return button != nil
      }
    )
    let clear = try #require(button)
    #expect(clear.isButton)
    // Taller than the window, and the button is within what scrolls.
    #expect(reachable > 375)
    #expect(clear.frame.maxY <= reachable + 0.5)
  }

  @Test(
    "PAN-073: an ingredient message takes the side of a hinge that MessagePlacement gives",
    arguments: [CGFloat(200), 500])
  func messagesClearOfHinge(foldAt: CGFloat) async throws {
    let fold = (frame: CGRect(x: foldAt, y: 0, width: 20, height: 4000), isActive: true)
    let views: [(view: AnyView, last: String)] = [
      (AnyView(IngredientsEmptyView()), Copy.EmptyCatalog.announcement),
      (AnyView(IngredientsErrorView()), Copy.Unreadable.announcement),
      (
        AnyView(IngredientsNothingVisibleView(emptiness: .noMatches) {} clear: {}),
        Copy.Controls.clearFilters
      ),
      (
        AnyView(IngredientsNothingVisibleView(emptiness: .barIsEmpty) {} clear: {}),
        Copy.Controls.clearFilters
      )
    ]
    for (view, last) in views {
      // The area the message is given, which the safe area can make narrower than the window.
      var area = CGRect.zero
      let elements = try await read(
        view.environment(\.stubbedHingeRegions, [fold]), width: 800,
        inspect: { window in
          if let scroll = Self.scrollView(in: window) { area = scroll.convert(scroll.bounds, to: nil) }
        },
        until: { found in found.contains { $0.label == last } }
      )
      let side = MessagePlacement.make(contentWidth: area.width, folds: [fold])
      #expect(!elements.isEmpty)
      for element in elements {
        #expect(element.frame.minX >= area.minX + side.offset - 0.5, "\(element.label)")
        #expect(element.frame.maxX <= area.minX + side.offset + side.width + 0.5, "\(element.label)")
      }
    }
  }

  func loadingStore() -> StoreOf<IngredientsFeature> {
    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    return Store(initialState: state) {
      IngredientsFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
  }

  @Test(
    "PAN-013: loading is one element, no placeholder is a stop, and the search field shows",
    arguments: [CGFloat(402), 1032])
  func loading(width: CGFloat) async throws {
    var barItems: [String] = []
    var scrolls = true
    let elements = try await read(
      IngredientsView(store: loadingStore()), width: width, height: 874,
      inspect: { window in
        barItems = Self.barItems(in: window)
        scrolls = Self.scrollView(in: window) != nil
      },
      until: { found in
        ["Loading ingredients", "Search"].allSatisfy { label in found.contains { $0.label == label } }
      }
    )
    // The rest is the system's: the title and the search field.
    #expect(
      elements.map(\.label).sorted()
        == ["Ingredients", "Loading ingredients", "Search", "Search ingredients"]
    )
    #expect(elements.filter(\.isAction).map(\.label) == ["Search"])
    #expect(barItems == [])
    // A screen whose first content scrolls opens with its search field away, and the list that
    // follows inherits that. Only a whole app shows it, so the screenshots are what would.
    #expect(!scrolls)
  }

  @Test("PAN-075: text typed while loading narrows the list when it arrives")
  func typedWhileLoading() async throws {
    let all = try shipped().ingredients
    let store = loadingStore()
    var typed = false
    let elements = try await read(IngredientsView(store: store), width: Self.allRowsWidth) { found in
      if !typed {
        guard found.contains(where: { $0.label == "Loading ingredients" }) else { return false }
        typed = true
        store.send(.queryChanged("gin"))
        store.send(.loadFinished(.success(all)))
      }
      return found.contains { $0.label.hasPrefix("Gin, ") }
    }
    let expected = store.visible.map { rowLabel($0, owned: false) }
    #expect(!expected.isEmpty)
    #expect(store.visible.count < all.count)
    #expect(elements.map(\.label).filter { $0.hasSuffix("owned") } == expected)
  }

  private static func scrollView(in view: UIView) -> UIScrollView? {
    view as? UIScrollView ?? view.subviews.lazy.compactMap { scrollView(in: $0) }.first
  }
}
