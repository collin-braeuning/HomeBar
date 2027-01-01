import ComposableArchitecture
import SwiftUI

/// The filter sheet's rows and tiles.
extension FilterSheetView {
  // MARK: - Favorites and liquors

  func favoritesRow(_ sheet: SheetChoices) -> some View {
    let isOn = sheet.choices.favoritesOnly
    let heart = Image(systemName: isOn ? "heart.fill" : "heart").accessibilityHidden(true)
    let name = Text(Copy.Favorites.filter).fontWeight(.semibold)
    // Drawn here, because a switch filled with ink has a white knob, unseen in dark.
    let knob = Capsule()
      .fill(isOn ? Palette.ink : Palette.ring)
      .frame(width: 51, height: 31)
      .overlay(alignment: isOn ? .trailing : .leading) {
        Circle().fill(isOn ? Palette.onInk : .white).padding(2)
      }
    return Button {
      store.send(.favoritesChoiceToggled)
    } label: {
      Group {
        // At a large text size the name takes a line of its own rather than breaking mid-word.
        if dynamicTypeSize.isAccessibilitySize {
          VStack(alignment: .leading, spacing: Self.spacing) {
            HStack {
              heart
              Spacer(minLength: Self.spacing)
              knob
            }
            name
          }
        } else {
          HStack(spacing: 12) {
            heart
            name.frame(maxWidth: .infinity, alignment: .leading)
            knob
          }
        }
      }
      .foregroundStyle(Palette.ink)
      .padding(.horizontal, Self.edge)
      .padding(.vertical, 8)
      .frame(maxWidth: .infinity, minHeight: 52, alignment: .leading)
      .background(Palette.panel, in: RoundedRectangle(cornerRadius: IngredientTileStyle.corner))
    }
    .buttonStyle(.plain)
    .accessibilityRepresentation {
      Toggle(
        Copy.Favorites.filter,
        isOn: Binding(get: { isOn }, set: { _ in store.send(.favoritesChoiceToggled) })
      )
    }
  }

  func liquorGrid(_ sheet: SheetChoices, columns: Int) -> some View {
    VStack(alignment: .leading, spacing: Self.spacing) {
      heading(Copy.Filters.liquors).padding(.top, 12)
      ForEach(rows(store.state.offeredLiquors, columns: columns), id: \.[0].name) { row in
        tileRow(row, columns: columns) { liquorTile($0, sheet: sheet) }
      }
    }
  }

  /// A bottle and a name, pale or, when chosen, stronger and checked (REC-090, PAN-067's shades).
  func liquorTile(_ liquor: Liquor, sheet: SheetChoices) -> some View {
    let chosen = sheet.choices.liquors.contains(liquor.name)
    return tile(color: liquor.color, chosen: chosen, label: Copy.Filters.liquor(liquor.name)) {
      store.send(.liquorChoiceToggled(liquor.name))
    } content: {
      VStack(alignment: .leading, spacing: 4) {
        HStack(alignment: .top, spacing: 4) {
          CategoryIcon(category: .spirit, color: liquor.color, side: 28)
          Spacer(minLength: 0)
          if chosen { mark(chosen: true) }
        }
        Spacer(minLength: 0)
        Text(liquor.name).font(.subheadline.weight(.semibold))
      }
      .padding(8)
      .frame(maxWidth: .infinity, minHeight: 76, maxHeight: .infinity, alignment: .topLeading)
    }
  }

  // MARK: - Ingredients

  func searchField(_ query: String) -> some View {
    HStack(spacing: Self.spacing) {
      Image(systemName: "magnifyingglass").foregroundStyle(Palette.quietInk).accessibilityHidden(true)
      TextField(
        Copy.Filters.searchPrompt,
        text: Binding(get: { query }, set: { store.send(.ingredientQueryChanged($0)) }),
        prompt: Text(Copy.Filters.searchPrompt).foregroundStyle(Palette.quietInk)
      )
      .focused($searching)
      .autocorrectionDisabled()
      .submitLabel(.search)
      if !query.isEmpty {
        Button {
          store.send(.ingredientQueryChanged(""))
        } label: {
          Image(systemName: "xmark.circle.fill")
            .foregroundStyle(Palette.quietInk)
            .frame(minWidth: 44, minHeight: 44)
        }
        .accessibilityLabel("Clear text")
      }
    }
    .padding(.horizontal, 14)
    .frame(minHeight: 44)
    .background(Palette.field, in: Capsule())
    .padding(.bottom, 4)
    // Opaque, so that tiles scrolling under the pinned search do not show through.
    .background(Palette.page)
  }

  /// A name and a check, in the ingredient's own shades (REC-090, PAN-067).
  func ingredientTile(_ ingredient: Ingredient, sheet: SheetChoices) -> some View {
    let chosen = sheet.choices.ingredients.contains(ingredient.id)
    let layout =
      dynamicTypeSize.isAccessibilitySize
      ? AnyLayout(VStackLayout(alignment: .leading, spacing: Self.spacing))
      : AnyLayout(HStackLayout(spacing: Self.spacing))
    return tile(
      color: ingredient.color, chosen: chosen, label: Copy.Filters.ingredient(ingredient.name)
    ) {
      store.send(.ingredientChoiceToggled(ingredient.id))
    } content: {
      layout {
        Text(ingredient.name)
          .font(IngredientTileStyle.nameFont)
          .frame(maxWidth: .infinity, alignment: .leading)
        mark(chosen: chosen)
      }
      .padding(.leading, 14)
      .padding(.trailing, 12)
      .padding(.vertical, 8)
      .frame(maxWidth: .infinity, minHeight: 56, maxHeight: .infinity, alignment: .leading)
    }
  }

  /// The sheet's search finds nothing, with no drawing.
  var noIngredients: some View {
    VStack(spacing: MessageStyle.spacing) {
      Text(Copy.Filters.noIngredientsHeading).messageHeading()
      Text(Copy.Filters.noIngredientsBody).messageBody()
    }
    .multilineTextAlignment(.center)
    .frame(maxWidth: .infinity)
    .padding(.vertical, 24)
    .accessibilityElement(children: .combine)
    .announces("\(Copy.Filters.noIngredientsHeading). \(Copy.Filters.noIngredientsBody)", .polite)
  }

  // MARK: - Shared parts

  func heading(_ text: String) -> some View {
    Text(text)
      .font(RecipeCardStyle.headingFont)
      .foregroundStyle(Palette.ink)
      .accessibilityAddTraits(.isHeader)
  }

  /// A filled check or an empty ring, so a choice shows without color (SHL-057).
  func mark(chosen: Bool) -> some View {
    Image(systemName: chosen ? "checkmark.circle.fill" : "circle")
      .font(.title3)
      .symbolRenderingMode(chosen ? .palette : .monochrome)
      .foregroundStyle(chosen ? Palette.onInk : Palette.ring, Palette.ink)
      .accessibilityHidden(true)
  }

  func tile(
    color: UInt32,
    chosen: Bool,
    label: String,
    toggle: @escaping () -> Void,
    @ViewBuilder content: () -> some View
  ) -> some View {
    let shades = Shades.of(color)
    let shape = RoundedRectangle(cornerRadius: IngredientTileStyle.corner)
    return Button(action: toggle) {
      content()
        .foregroundStyle(Palette.ink)
        .multilineTextAlignment(.leading)
        .background(shades.color(chosen ? \.header : \.card), in: shape)
        .contentShape(shape)
    }
    .buttonStyle(.plain)
    .accessibilityLabel(label)
    .accessibilityAddTraits(chosen ? .isSelected : [])
  }

  func rows<Item>(_ items: [Item], columns: Int) -> [[Item]] {
    stride(from: 0, to: items.count, by: columns).map {
      Array(items[$0..<min($0 + columns, items.count)])
    }
  }

  /// Tiles of equal width and, in a row, equal height (PAN-068). A short last row keeps the columns.
  func tileRow<Item>(
    _ items: [Item], columns: Int, @ViewBuilder tile: @escaping (Item) -> some View
  ) -> some View {
    HStack(alignment: .top, spacing: Self.spacing) {
      ForEach(0..<columns, id: \.self) { column in
        if column < items.count {
          tile(items[column])
        } else {
          Color.clear.frame(maxWidth: .infinity, maxHeight: 0)
        }
      }
    }
    .fixedSize(horizontal: false, vertical: true)
  }
}
