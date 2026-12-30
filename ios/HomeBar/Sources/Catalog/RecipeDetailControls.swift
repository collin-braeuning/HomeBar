import SwiftUI

/// The unit control and the quantity control, on one line when both fit and on two when they
/// don't (REC-049, REC-050 in specs/areas/recipes.md).
struct RecipeDetailControlsRow: View {
  let shades: Shades
  let showsUnit: Bool
  let showsQuantity: Bool
  @Binding var unit: DisplayUnit
  let quantity: Int
  let decrease: () -> Void
  let increase: () -> Void

  var body: some View {
    ViewThatFits(in: .horizontal) {
      HStack(spacing: 0) {
        unitControl
        // At least this far apart, or the quantity takes its own line (REC-050).
        if showsUnit && showsQuantity { Spacer(minLength: RecipeDetailStyle.controlsGap) }
        quantityControl
      }
      VStack(alignment: .leading, spacing: RecipeDetailStyle.controlsGap) {
        unitControl
        quantityControl
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
  }

  @ViewBuilder private var unitControl: some View {
    if showsUnit {
      UnitControl(shades: shades, unit: $unit)
        .accessibilityElement(children: .contain)
        .accessibilityLabel(Copy.Units.control)
    }
  }

  @ViewBuilder private var quantityControl: some View {
    if showsQuantity {
      QuantityControl(shades: shades, quantity: quantity, decrease: decrease, increase: increase)
    }
  }
}

/// Minus, the number of drinks, plus. The number is not read on its own: each button carries it
/// as its value, so activating one announces the new quantity.
struct QuantityControl: View {
  let shades: Shades
  let quantity: Int
  let decrease: () -> Void
  let increase: () -> Void

  var body: some View {
    HStack(spacing: 0) {
      button(
        "minus", label: Copy.Quantity.decrease,
        atBound: quantity <= CatalogFeature.State.quantityRange.lowerBound, action: decrease
      )
      Text(String(quantity))
        .font(.body.weight(.bold))
        .monospacedDigit()
        .frame(minWidth: 24)
        .accessibilityHidden(true)
      button(
        "plus", label: Copy.Quantity.increase,
        atBound: quantity >= CatalogFeature.State.quantityRange.upperBound, action: increase
      )
    }
    .foregroundStyle(shades.color(\.text))
    .background(shades.color(\.card), in: Capsule())
    .accessibilityElement(children: .contain)
    .accessibilityLabel(Copy.Quantity.control)
    .accessibilityValue(Copy.Quantity.value(quantity))
  }

  private func button(
    _ symbol: String, label: String, atBound: Bool, action: @escaping () -> Void
  ) -> some View {
    Button(action: action) {
      Image(systemName: symbol)
        .fontWeight(.semibold)
        .frame(minWidth: RecipeDetailStyle.minTouch, minHeight: RecipeDetailStyle.minTouch)
        .contentShape(Rectangle())
        // A plain button doesn't dim a label with its own color.
        .opacity(atBound ? 0.4 : 1)
    }
    .buttonStyle(.plain)
    .disabled(atBound)
    .accessibilityLabel(label)
    .accessibilityValue(Copy.Quantity.value(quantity))
  }
}

/// The units side by side, with a fill that slides to the chosen one. Drawn here because UIKit's
/// segmented control lays its own grey over the drink's shade, and loses its selected fill when that
/// grey is taken away.
private struct UnitControl: View {
  let shades: Shades
  @Binding var unit: DisplayUnit
  @Namespace private var segments
  @Environment(\.accessibilityReduceMotion) private var reduceMotion

  var body: some View {
    // As wide as its options need, never more than it is offered (REC-043).
    HStack(spacing: 0) {
      ForEach(DisplayUnit.allCases, id: \.self) { option in
        segment(option)
          .matchedGeometryEffect(id: option, in: segments)
      }
    }
    .background {
      Capsule()
        .fill(shades.color(\.strong))
        .padding(RecipeDetailStyle.unitFillInset)
        .matchedGeometryEffect(id: unit, in: segments, isSource: false)
    }
    .background(shades.color(\.card), in: Capsule())
    .animation(reduceMotion ? nil : .snappy, value: unit)
  }

  private func segment(_ option: DisplayUnit) -> some View {
    let isChosen = option == unit
    let label = Copy.Units.label(for: option)
    return Button {
      unit = option
    } label: {
      // The bold label holds the width, so that choosing a unit moves nothing.
      Text(label)
        .fontWeight(.bold)
        .hidden()
        .overlay { Text(label).fontWeight(isChosen ? .bold : .regular) }
        .font(.body)
        .lineLimit(1)
        .minimumScaleFactor(0.5)
        .padding(.horizontal, RecipeDetailStyle.unitInset)
        .padding(.vertical, RecipeDetailStyle.unitVertical)
        .frame(minWidth: RecipeDetailStyle.unitMinWidth, minHeight: RecipeDetailStyle.minTouch)
        .foregroundStyle(isChosen ? Palette.onInk : shades.color(\.text))
        .contentShape(Rectangle())
    }
    .buttonStyle(.plain)
    // The button speaks the whole word; the abbreviation is only drawn (REC-041).
    .accessibilityLabel(Copy.Units.spoken(for: option))
    .accessibilityAddTraits(isChosen ? .isSelected : [])
  }
}
