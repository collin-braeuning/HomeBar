import ComposableArchitecture

/// The open filter sheet's own values, which the list doesn't see until "Show" (015 FR-014).
struct SheetChoices: Equatable, Sendable {
  var choices: RecipeFilter
  /// The sheet's search of the ingredients, apart from the list's (FR-013).
  var query = ""
}

extension CatalogFeature {
  /// The sheet's events, the list's search and `Clear filters`. Of the sheet's, only `showTapped`
  /// reaches the list.
  func reduceFilterSheet(into state: inout State, action: Action) -> Effect<Action> {
    switch action {
    case .filtersOpened:
      guard case .loaded = state.status, state.sheet == nil else { break }
      state.sheet = SheetChoices(choices: state.filter)
    case .showTapped:
      state.applyChoices()
    case .sheetDismissed:
      state.sheet = nil
    case .filtersCleared:
      guard state.filter.isOn || !state.search.isEmpty else { break }
      // Takes nothing off the list, so the open recipe stays.
      state.filter = RecipeFilter()
      state.search = ""
      state.listTopRequest += 1
    case .searchChanged(let text):
      guard text != state.search else { break }
      state.closingIfUnlisted { $0.search = text }
      state.listTopRequest += 1
    default:
      reduceChoices(into: &state.sheet, action: action)
    }
    return .none
  }
}

/// "Show": the sheet's choices become the list's, and the sheet closes.
extension CatalogFeature.State {
  fileprivate mutating func applyChoices() {
    guard let shown = sheet else { return }
    if shown.choices != filter {
      closingIfUnlisted { $0.filter = shown.choices }
      listTopRequest += 1
    }
    sheet = nil
  }
}

extension CatalogFeature {
  /// The changes within the open sheet; each does nothing while it is closed.
  private func reduceChoices(into sheet: inout SheetChoices?, action: Action) {
    switch action {
    case .favoritesChoiceToggled:
      sheet?.choices.favoritesOnly.toggle()
    case .liquorChoiceToggled(let name):
      sheet?.choices.liquors.formSymmetricDifference([name])
    case .ingredientChoiceToggled(let id):
      sheet?.choices.ingredients.formSymmetricDifference([id])
    case .ingredientQueryChanged(let query):
      sheet?.query = query
    case .choicesCleared:
      sheet?.choices = RecipeFilter()
    default:
      break
    }
  }
}
