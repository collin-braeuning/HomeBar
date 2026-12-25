import SwiftUI

/// The unit control and the quantity control, on one line when both fit and on two when they
/// don't (`specs/014-recipe-quantity/contracts/detail-layout.md`, "The controls row").
struct RecipeDetailControlsRow: View {
  let showsUnit: Bool
  let showsQuantity: Bool
  @Binding var unit: DisplayUnit
  let quantity: Int
  let decrease: () -> Void
  let increase: () -> Void

  var body: some View {
    ViewThatFits(in: .horizontal) {
      HStack(spacing: 16) { controls }
      VStack(alignment: .leading, spacing: 8) { controls }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
  }

  @ViewBuilder private var controls: some View {
    if showsUnit {
      UnitControl(unit: $unit)
        .accessibilityElement(children: .contain)
        .accessibilityLabel(Copy.Units.control)
    }
    if showsQuantity {
      QuantityControl(quantity: quantity, decrease: decrease, increase: increase)
    }
  }
}

/// Minus, the number of drinks, plus. The number is not read on its own: each button carries it
/// as its value, so activating one announces the new quantity.
struct QuantityControl: View {
  let quantity: Int
  let decrease: () -> Void
  let increase: () -> Void

  var body: some View {
    HStack(spacing: 8) {
      button(
        "minus", label: Copy.Quantity.decrease,
        atBound: quantity <= CatalogFeature.State.quantityRange.lowerBound, action: decrease
      )
      Text(String(quantity))
        .font(.body)
        .monospacedDigit()
        .accessibilityHidden(true)
      button(
        "plus", label: Copy.Quantity.increase,
        atBound: quantity >= CatalogFeature.State.quantityRange.upperBound, action: increase
      )
    }
    .accessibilityElement(children: .contain)
    .accessibilityLabel(Copy.Quantity.control)
    .accessibilityValue(Copy.Quantity.value(quantity))
  }

  private func button(
    _ symbol: String, label: String, atBound: Bool, action: @escaping () -> Void
  ) -> some View {
    Button(action: action) {
      Image(systemName: symbol)
        .frame(minWidth: 44, minHeight: 44)
        .contentShape(Rectangle())
    }
    .disabled(atBound)
    .accessibilityLabel(label)
    .accessibilityValue(Copy.Quantity.value(quantity))
  }
}

/// The segmented control, from UIKit: a SwiftUI segmented `Picker` does not reliably give its
/// segments the spoken names (they were read as `ml`, `oz`, `parts`). UIKit takes each name from
/// the item itself.
private struct UnitControl: UIViewRepresentable {
  @Binding var unit: DisplayUnit

  final class Coordinator {
    var unit: Binding<DisplayUnit>
    init(unit: Binding<DisplayUnit>) { self.unit = unit }
  }

  func makeCoordinator() -> Coordinator { Coordinator(unit: $unit) }

  func makeUIView(context: Context) -> UISegmentedControl {
    let items = DisplayUnit.allCases.map { option in
      let item = NSString(string: Copy.Units.label(for: option))
      item.accessibilityLabel = Copy.Units.spoken(for: option)
      return item
    }
    let control = UISegmentedControl(items: items)
    control.setContentHuggingPriority(.defaultLow, for: .horizontal)
    control.addAction(
      UIAction { [coordinator = context.coordinator] action in
        guard let control = action.sender as? UISegmentedControl else { return }
        coordinator.unit.wrappedValue = DisplayUnit.allCases[control.selectedSegmentIndex]
      },
      for: .valueChanged
    )
    return control
  }

  func updateUIView(_ control: UISegmentedControl, context: Context) {
    context.coordinator.unit = $unit
    control.selectedSegmentIndex =
      DisplayUnit.allCases.firstIndex(of: unit) ?? UISegmentedControl.noSegment
    // A segmented control's titles don't follow Dynamic Type on their own. Reading the size from
    // the environment is what runs this again when it changes.
    let size = context.environment.dynamicTypeSize
    let font = titleFont(for: control)
    control.setTitleTextAttributes([.font: font], for: .normal)
    control.setTitleTextAttributes([.font: font], for: .selected)
    control.apportionsSegmentWidthsByContent = size.isAccessibilitySize
  }

  /// Nor does it grow taller for larger titles, which would clip them.
  func sizeThatFits(
    _ proposal: ProposedViewSize, uiView control: UISegmentedControl, context: Context
  ) -> CGSize? {
    let intrinsic = control.intrinsicContentSize
    // As wide as its options need, never more than it is offered (014 FR-010).
    return CGSize(
      width: min(proposal.width ?? intrinsic.width, intrinsic.width),
      height: max(intrinsic.height, titleFont(for: control).lineHeight.rounded(.up) + 12)
    )
  }

  private func titleFont(for control: UISegmentedControl) -> UIFont {
    UIFont.preferredFont(forTextStyle: .body, compatibleWith: control.traitCollection)
  }
}
