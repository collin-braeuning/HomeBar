import ComposableArchitecture
import SwiftUI

/// One recipe in full. Text wraps with Dynamic Type; nothing here has a fixed height.
///
/// VoiceOver reads: the name (as a heading), the descriptor, then each ingredient as one
/// element (shown "60 ml Gin", spoken "60 milliliters Gin"), then each step as one element
/// ("Step 1. ..."), then the source, if the recipe has one, as one element ("Source, HomeBar"),
/// which is a link when the source has a web address. Decorative numerals are folded into the
/// step's label rather than read as separate elements.
struct RecipeDetailView: View {
  let recipe: Recipe
  let ingredients: IdentifiedArrayOf<Ingredient>
  /// `nil` while the pantry is unread: the detail then shows no ownership at all.
  var owned: Set<UUID>?
  var match: (group: MatchGroup, result: MatchResult)?
  /// The person's unit for every recipe; setting it is choosing it.
  var unit: Binding<DisplayUnit> = .constant(.standard)
  var isFavorite = false
  var tapFavorite: () -> Void = {}
  /// Only a linked source line calls this; the state layer opens the address (009 FR-009).
  var tapSource: () -> Void = {}

  var body: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 24) {
        VStack(alignment: .leading, spacing: 4) {
          Text(recipe.name)
            .font(.largeTitle.weight(.bold))
            .accessibilityAddTraits(.isHeader)
          Text(recipe.descriptor)
            .font(.title3)
            .foregroundStyle(.secondary)
        }
        // Deliberately not combined. Merging these would fold the descriptor into the
        // heading element, so VoiceOver's Headings rotor would read the descriptor as part
        // of the heading. Android keeps `heading()` on the name alone for the same reason.

        if let match {
          Text(Copy.Match.status(for: match.group))
            .font(.headline)
        }

        section("Ingredients") {
          if MeasureFormatter.hasVolume(lines: recipe.ingredients) {
            unitControl
          }
          ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
            lineView(line)
          }
        }

        // A build-in-glass drink has no steps: omit the header with the body, so the
        // screen never shows a title over nothing.
        if !recipe.steps.isEmpty {
          section("Steps") {
            ForEach(Array(recipe.steps.enumerated()), id: \.offset) { index, step in
              HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text("\(index + 1).")
                  .font(.body.weight(.semibold))
                  .foregroundStyle(.secondary)
                Text(step).font(.body)
              }
              .frame(maxWidth: .infinity, alignment: .leading)
              .accessibilityElement(children: .ignore)
              .accessibilityLabel("Step \(index + 1). \(step)")
            }
          }
        }

        // Last on the screen, after the ingredients when there are no steps. No source, no view,
        // so the stack adds no spacing for it either.
        if let source = recipe.source {
          sourceLine(source)
        }
      }
      .padding()
    }
    .navigationBarTitleDisplayMode(.inline)
    .toolbar {
      ToolbarItem(placement: .topBarTrailing) {
        DetailFavoriteButton(isFavorite: isFavorite, tap: tapFavorite)
      }
    }
  }

  @ViewBuilder
  private func sourceLine(_ source: RecipeSource) -> some View {
    let text = Text(source.displayText).font(.footnote)
    if source.url == nil {
      text
        .foregroundStyle(.secondary)
        .frame(maxWidth: .infinity, alignment: .leading)
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityLabel(source.spokenText)
    } else {
      // Underlined as well as tinted, so color is not the only mark of a link.
      Button(action: tapSource) {
        text
          .underline()
          .foregroundStyle(.tint)
          .multilineTextAlignment(.leading)
          .fixedSize(horizontal: false, vertical: true)
          .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
          .contentShape(Rectangle())
      }
      .buttonStyle(.plain)
      .accessibilityLabel(source.spokenText)
      // It leaves the app, so VoiceOver calls it a link, not a button.
      .accessibilityRemoveTraits(.isButton)
      .accessibilityAddTraits(.isLink)
    }
  }

  private var unitControl: some View {
    UnitControl(unit: unit)
      .accessibilityElement(children: .contain)
      .accessibilityLabel(Copy.Units.control)
  }

  @ViewBuilder
  private func lineView(_ line: RecipeIngredientLine) -> some View {
    let base = MeasureFormatter.base(lines: recipe.ingredients)
    let text = line.displayText(in: ingredients, unit: unit.wrappedValue, base: base)
    let spoken = line.spokenText(in: ingredients, unit: unit.wrappedValue, base: base)
    // Ownership needs the pantry; optional is the catalog's, so it shows either way.
    let isOwned = owned?.contains(line.ingredientId)
    let isOptional = MatchPolicy.isOptional(line)
    HStack(alignment: .firstTextBaseline, spacing: 8) {
      if let isOwned {
        Image(systemName: isOwned ? "checkmark.circle.fill" : "circle")
          .foregroundStyle(isOwned ? Color.green : Color.secondary)
          .accessibilityHidden(true)
      }
      Text(text).font(.body)
      if isOptional {
        Text(Copy.Match.optionalLineShown).font(.body).foregroundStyle(.secondary)
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(
      [
        spoken, isOptional ? Copy.Match.optionalLine : nil,
        isOwned.map { $0 ? Copy.Match.lineOwned : Copy.Match.lineNotOwned }
      ]
        .compactMap { $0 }.joined(separator: ", ")
    )
  }

  private func section<Content: View>(
    _ title: String, @ViewBuilder content: () -> Content
  ) -> some View {
    VStack(alignment: .leading, spacing: 8) {
      Text(title)
        .font(.title2.weight(.semibold))
        .accessibilityAddTraits(.isHeader)
      content()
    }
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
    return CGSize(
      width: proposal.width ?? intrinsic.width,
      height: max(intrinsic.height, titleFont(for: control).lineHeight.rounded(.up) + 12)
    )
  }

  private func titleFont(for control: UISegmentedControl) -> UIFont {
    UIFont.preferredFont(forTextStyle: .body, compatibleWith: control.traitCollection)
  }
}

private enum PreviewData {
  static let tequila = Ingredient(id: UUID(), name: "Tequila", category: .spirit)
  static let lime = Ingredient(id: UUID(), name: "Lime", category: .garnish)
  static let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
  static let all: IdentifiedArrayOf<Ingredient> = [tequila, lime, gin]
}

#Preview("With steps") {
  NavigationStack {
    RecipeDetailView(
      recipe: Recipe(
        id: UUID(), name: "Margarita", descriptor: "Bright and salty",
        source: RecipeSource(name: "HomeBar", edition: nil, collection: nil),
        ingredients: [
          RecipeIngredientLine(
            ingredientId: PreviewData.tequila.id, amountQuarters: 240, unit: .milliliters, preparation: nil,
            optional: false
          ),
          RecipeIngredientLine(
            ingredientId: PreviewData.lime.id, amountQuarters: nil, unit: nil, preparation: "wheel",
            optional: true
          )
        ],
        steps: ["Shake with ice.", "Strain into a salted glass."],
        updatedAt: .distantPast, deletedAt: nil, ownerId: nil
      ),
      ingredients: PreviewData.all
    )
  }
}

#Preview("Build in glass") {
  NavigationStack {
    RecipeDetailView(
      recipe: Recipe(
        id: UUID(), name: "Negroni", descriptor: "Bitter and bold",
        source: RecipeSource(name: "HomeBar", edition: nil, collection: nil),
        ingredients: [
          RecipeIngredientLine(
            ingredientId: PreviewData.gin.id, amountQuarters: 120, unit: .milliliters, preparation: nil,
            optional: false
          )
        ],
        steps: [], updatedAt: .distantPast, deletedAt: nil, ownerId: nil
      ),
      ingredients: PreviewData.all
    )
  }
}
