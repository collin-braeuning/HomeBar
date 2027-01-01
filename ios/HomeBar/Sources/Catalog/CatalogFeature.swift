import Foundation
import ComposableArchitecture

@Reducer
struct CatalogFeature {
  /// The four situations the list can be in. One enum, so an impossible combination
  /// (loading *and* failed, empty *and* a list of recipes) cannot be constructed.
  /// `.empty` and `.failed` are separate cases with no shared payload: a view that
  /// switches over `Status` cannot render a failure as an empty catalog (REC-002, REC-003).
  @ObservableState
  struct State: Equatable {
    var status: Status = .loading

    /// The loaded ingredient catalog, kept so recipe lines can resolve their canonical name
    /// (CAT-028). Populated with `status`; empty while loading or failed.
    var ingredients: IdentifiedArrayOf<Ingredient> = []

    /// The loaded kinds of spirit (CAT-076). Populated with `status`.
    var liquors: [Liquor] = []

    /// True once `.onAppear` has asked for the catalog. Deliberately not the same as
    /// `status == .loading`: that stays true for as long as the load is in flight, so a
    /// second `.onAppear` arriving before the first finished would pass a status check and
    /// start a second wait on it.
    var hasStartedLoading = false

    /// `nil` or the id of a recipe in `.loaded` (REC-028). Not persisted.
    /// Writes go through the reducer, which refuses any id not in the loaded set. Views
    /// read `selectedRecipe`, which re-checks membership, so a stale id can never render.
    var selectedRecipeID: Recipe.ID?

    /// Whether the list and a recipe show side by side, as the view last reported it.
    var showsTwoPanes = false

    /// The recipe whose name should take the screen reader's focus, always the selected one;
    /// `nil` once the view reports that it did, or the window goes to one pane.
    var focusRequest: Recipe.ID?

    /// A recipe to open as soon as the catalog has loaded. Set only by the DEBUG
    /// `-startRecipe` launch argument (screenshot tooling); `nil` for a real user. Consumed
    /// by `apply(_:)`, which applies it only if the id is in the loaded set.
    var pendingSelectionID: Recipe.ID?

    /// How many drinks the open recipe is shown for. Screen state: 1 whenever a recipe opens,
    /// and never saved.
    var quantity = 1

    /// The quantity for `pendingSelectionID`'s recipe. Set only by the DEBUG scenario loader;
    /// `nil` for a real user. Consumed by `apply(_:)`, clamped to `quantityRange`.
    var pendingQuantity: Int?

    /// The ingredient ids the person owns; `nil` until the pantry has been read (MAT-024: the
    /// match below is derived from this, never stored).
    var owned: Set<UUID>?

    /// True while the last read of the pantry has failed and nothing has arrived since. `owned`
    /// keeps its last value, so a failure never erases groups already showing (REC-014).
    var pantryNotice = false

    /// The person's one display unit, for the detail and every card. `standard` until they choose.
    var unit = DisplayUnit.standard

    /// The recipes shown as favorites. May name recipes the catalog lacks; nothing shows those.
    var favorites: Set<Recipe.ID> = []

    /// Choices the store does not have: their write is in flight, or it failed. Emissions leave
    /// what is shown for them alone, so a choice never flips back by itself (REC-065; why: 008 O12).
    var unsaved: Set<PreferenceWrite> = []

    /// The filters that are on. Screen state: off at launch and never saved (REC-023).
    var filter = RecipeFilter()

    /// The list's search of drink names, as typed (REC-096). Not one of `filter`'s choices, and lasts
    /// as they do.
    var search = ""

    /// The filter sheet while it is open, `nil` while closed.
    var sheet: SheetChoices?

    /// Goes up each time the list is to start at its top again (015 FR-028).
    var listTopRequest = 0

    /// What the person can make. `nil` (ungrouped list) until both the catalog and the owned
    /// set are present. Computed on every read; never stored.
    var match: MatchOutcome? {
      guard let owned, case .loaded(let recipes) = status else { return nil }
      return MatchEngine.match(
        ingredients: Array(ingredients), recipes: Array(recipes), owned: owned
      )
    }

    func ingredientName(_ id: UUID) -> String { ingredients[id: id]?.name ?? "" }

    /// What a near-miss row is missing; `nil` for every other group.
    func nearMiss(for result: MatchResult) -> NearMiss? {
      // A card names each need by its first choice alone.
      let names = result.missing.compactMap(\.first).map(ingredientName)
      switch names.count {
      case 1: return .one(names[0])
      case 2: return .two(names[0], names[1])
      default: return nil
      }
    }

    /// Closes the open recipe, and with it anything that was only about that recipe.
    mutating func clearSelection() {
      selectedRecipeID = nil
      quantity = 1
      focusRequest = nil
    }

    /// The selected recipe, resolved against the loaded set. `nil` if nothing is selected
    /// or the catalog is not in `.loaded`.
    var selectedRecipe: Recipe? {
      guard case .loaded(let recipes) = status, let id = selectedRecipeID else { return nil }
      return recipes[id: id]
    }

    /// Puts the catalog's outcome on screen, whether it was awaited or already kept.
    mutating func apply(_ outcome: CatalogOutcome) {
      clearSelection()
      switch outcome {
      case .success(let result):
        ingredients = IdentifiedArray(uniqueElements: result.ingredients)
        liquors = result.liquors
        status =
          result.recipes.isEmpty ? .empty : .loaded(IdentifiedArray(uniqueElements: result.recipes))
        // Same invariant as `.select`: only a loaded recipe can be selected, so an unknown
        // pending id just leaves the list showing.
        if let id = pendingSelectionID, case .loaded(let recipes) = status, recipes[id: id] != nil {
          selectedRecipeID = id
          let range = Self.quantityRange
          quantity = min(max(pendingQuantity ?? 1, range.lowerBound), range.upperBound)
        }
      case .failure(let error):
        ingredients = []
        liquors = []
        status = .failed(error)
      }
      pendingSelectionID = nil
      pendingQuantity = nil
    }
  }

  enum Action: Equatable {
    case onAppear
    case loadFinished(Result<CatalogLoadResult, CatalogError>)
    case select(Recipe.ID)
    case deselect
    case paneCountChanged(twoPanes: Bool)
    /// The view moved the screen reader's focus, as `focusRequest` asked.
    case focusTaken
    case quantityDecreased
    case quantityIncreased
    /// Starts reading and observing the pantry. Sent by the view's `.task`.
    case observePantry
    case ownedChanged(Set<UUID>)
    /// An `owned()` read threw (`PantryFailure`).
    case pantryUnreadable
    /// Starts observing the saved unit and favorites. Sent by the view's `.task`.
    case observePreferences
    case preferencesChanged(favorites: Set<UUID>, unit: DisplayUnit?)
    case unitChosen(DisplayUnit)
    /// The heart, on a card or on the detail.
    case favoriteTapped(Recipe.ID)
    case filtersOpened
    case favoritesChoiceToggled
    case liquorChoiceToggled(String)
    case ingredientChoiceToggled(Ingredient.ID)
    case ingredientQueryChanged(String)
    case choicesCleared
    case showTapped
    /// "Cancel", or the platform's own way of dismissing a sheet.
    case sheetDismissed
    /// "Clear filters" on the list.
    case filtersCleared
    /// The list's search field changed.
    case searchChanged(String)
    case preferencesWriteFinished(PreferenceWrite)
    /// The detail's linked source line.
    case sourceTapped
  }

  @Dependency(\.sharedCatalog) var sharedCatalog
  @Dependency(\.pantry) var pantry
  @Dependency(\.recipePreferences) var recipePreferences
  @Dependency(\.diagnostics) var diagnostics
  @Dependency(\.openURL) var openURL

  var body: some ReducerOf<Self> {
    Reduce { state, action in
      switch action {
      case .onAppear:
        // onAppear fires again whenever the view returns, and can fire twice before the
        // first load finishes; only the first starts work.
        guard !state.hasStartedLoading else { return .none }
        state.hasStartedLoading = true
        // A read that has already finished is applied here, so there is no loading frame.
        // Reporting is the shared load's job, never this screen's (SHL-016).
        if let kept = sharedCatalog.current() {
          state.apply(kept)
          return .none
        }
        return .run { [sharedCatalog] send in
          await send(.loadFinished(await sharedCatalog.outcome()))
        }

      case .observePantry:
        return .run { [pantry] send in
          do { await send(.ownedChanged(try await pantry.owned())) } catch {
            await send(.pantryUnreadable)
          }
          // Still subscribe after a failed read: the first emission recovers the list.
          for await owned in pantry.observe() { await send(.ownedChanged(owned)) }
        }

      case .ownedChanged(let owned):
        state.owned = owned
        state.pantryNotice = false
        return .none

      case .pantryUnreadable:
        state.pantryNotice = true
        return .none

      case .observePreferences, .preferencesChanged, .unitChosen, .favoriteTapped,
        .preferencesWriteFinished:
        return reducePreferences(into: &state, action: action)

      case .filtersOpened, .favoritesChoiceToggled, .liquorChoiceToggled, .ingredientChoiceToggled,
        .ingredientQueryChanged, .choicesCleared, .showTapped, .sheetDismissed, .filtersCleared,
        .searchChanged:
        return reduceFilterSheet(into: &state, action: action)

      case .select(let id):
        // The invariant: only a recipe that loaded can be selected. A skipped recipe is
        // not in the loaded set, so selecting it (or anything unknown) is a no-op.
        guard case .loaded(let recipes) = state.status, recipes[id: id] != nil else {
          return .none
        }
        if id != state.selectedRecipeID {
          state.quantity = 1
          // With one pane the recipe arrives as a new screen, which takes focus by itself.
          state.focusRequest = state.showsTwoPanes ? id : nil
        }
        state.selectedRecipeID = id
        return .none

      case .deselect:
        state.clearSelection()
        return .none

      case .paneCountChanged(let twoPanes):
        // Layout only: the selection and quantity stay. A request not yet taken is dropped on the
        // way to one pane, so no later layout can honour it and move focus.
        state.showsTwoPanes = twoPanes
        if !twoPanes { state.focusRequest = nil }
        return .none

      case .focusTaken:
        state.focusRequest = nil
        return .none

      case .quantityDecreased:
        state.quantity = max(state.quantity - 1, State.quantityRange.lowerBound)
        return .none

      case .quantityIncreased:
        state.quantity = min(state.quantity + 1, State.quantityRange.upperBound)
        return .none

      case .sourceTapped:
        // The address comes from state, not the view. The device's browser loads it, not the app.
        guard let url = state.selectedRecipe?.source?.url else { return .none }
        return .run { [openURL] _ in await openURL(url) }

      case .loadFinished(let outcome):
        state.apply(outcome)
        return .none
      }
    }
  }
}

extension CatalogFeature.State {
  /// The quantities recipe detail offers (REC-044).
  static let quantityRange = 1...4

  enum Status: Equatable {
    case loading
    /// Always non-empty; the reducer routes an empty result to `.empty`.
    case loaded(IdentifiedArrayOf<Recipe>)
    case empty
    case failed(CatalogError)
  }
}
