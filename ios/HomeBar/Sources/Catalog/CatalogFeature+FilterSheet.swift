import ComposableArchitecture

/// The open filter sheet's own values, which the list doesn't see until "Show" (015 FR-014).
struct SheetChoices: Equatable, Sendable {
  var choices: RecipeFilter
  /// The sheet's search of the ingredients, apart from the list's (FR-013).
  var query = ""
}

extension CatalogFeature {
  /// The sheet's events and `Clear filters`. Only `showTapped` and `filtersCleared` reach the list.
  func reduceFilterSheet(into state: inout State, action: Action) -> Effect<Action> {
    switch action {
    case .filtersOpened:
      guard case .loaded = state.status, state.sheet == nil else { break }
      state.sheet = SheetChoices(choices: state.filter)
    case .showTapped:
      guard let shown = state.sheet else { break }
      if shown.choices != state.filter {
        state.closingIfUnlisted { $0.filter = shown.choices }
        state.listTopRequest += 1
      }
      state.sheet = nil
    case .sheetDismissed:
      state.sheet = nil
    case .filtersCleared:
      guard state.filter.isOn else { break }
      state.closingIfUnlisted { $0.filter = RecipeFilter() }
      state.listTopRequest += 1
    default:
      reduceChoices(into: &state.sheet, action: action)
    }
    return .none
  }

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
