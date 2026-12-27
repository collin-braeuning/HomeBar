import ComposableArchitecture
import SwiftUI

/// One recipe in full. Text wraps with Dynamic Type; nothing here has a fixed height.
///
/// VoiceOver reads: the name (as a heading), the descriptor, the Ingredients heading, the unit
/// control and the quantity control (a group of two buttons, each with the quantity as its value,
/// "2 drinks"), then each ingredient as one element (shown "60 ml Gin", spoken "60 milliliters
/// Gin"), then each step as one element
/// ("Step 1. ..."), then the source, if the recipe has one, as one element ("Source, HomeBar"),
/// which is a link when the source has a web address. Decorative numerals are folded into the
/// step's label rather than read as separate elements.
///
/// On a wide or folding area the ingredients and the steps sit side by side
/// (`RecipeDetailLayout`), and the whole ingredients column is read before the steps.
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
  /// Only a linked source line calls this; the state layer opens the address (REC-058).
  var tapSource: () -> Void = {}
  /// How many drinks the measures are for. The state layer keeps it in bounds.
  var quantity = 1
  var decreaseQuantity: () -> Void = {}
  var increaseQuantity: () -> Void = {}
  /// The state layer asks for the screen reader's focus on the name, and is told once it moved.
  var takesFocus = false
  var focusTaken: () -> Void = {}

  var body: some View {
    GeometryReader { proxy in
      // As the ingredient grid reads them: a hinge division and a hardware occlusion.
      let folds = (proxy.reservedRegions(kind: .division) + proxy.reservedRegions(kind: .occlusion))
        .map { (frame: $0.frame, isActive: $0.isActive) }
      scroll(
        RecipeDetailLayout.make(
          areaWidth: proxy.size.width, folds: folds, hasSteps: !recipe.steps.isEmpty
        )
      )
    }
    .navigationBarTitleDisplayMode(.inline)
    // The bar holds the heart, and on an iPhone Duo hides on scroll. Left to, it stays hidden when
    // another recipe replaces a scrolled one beside the list.
    .toolbarMinimizationBehavior(.never, for: .navigationBar)
    .toolbar {
      ToolbarItem(placement: .topBarTrailing) {
        DetailFavoriteButton(isFavorite: isFavorite, tap: tapFavorite)
      }
    }
  }

  /// The screen for a given layout. Not private so that a test can give it a hinge, which no
  /// hosted view reports.
  func scroll(_ layout: RecipeDetailLayout) -> some View {
    // At a hinge the lines above and below the columns stop where the leading column does.
    var limit: CGFloat?
    if case .split(let leading, _, _, atHinge: true) = layout { limit = leading }
    return ScrollView {
      VStack(alignment: .leading, spacing: 24) {
        VStack(alignment: .leading, spacing: 4) {
          RecipeName(name: recipe.name, takesFocus: takesFocus, focusTaken: focusTaken)
          Text(recipe.descriptor)
            .font(.title3)
            .foregroundStyle(.secondary)
        }
        .frame(maxWidth: limit, alignment: .leading)
        // Deliberately not combined. Merging these would fold the descriptor into the
        // heading element, so VoiceOver's Headings rotor would read the descriptor as part
        // of the heading. Android keeps `heading()` on the name alone for the same reason.

        if let match {
          Text(Copy.Match.status(for: match.group))
            .font(.headline)
            .frame(maxWidth: limit, alignment: .leading)
        }

        columns(layout)

        // Last on the screen, after the ingredients when there are no steps. No source, no view,
        // so the stack adds no spacing for it either.
        if let source = recipe.source {
          sourceLine(source)
            .frame(maxWidth: limit, alignment: .leading)
        }
      }
      // Anchored to the leading edge, so a column beside a hinge stays beside it.
      .frame(maxWidth: .infinity, alignment: .leading)
      // Inside the scroll view, so the area the folds are reported in is not inset by it.
      .padding(.horizontal, RecipeDetailLayout.padding)
      .padding(.vertical)
    }
  }

  /// One column, or ingredients and steps side by side, each read through before the next.
  @ViewBuilder
  private func columns(_ layout: RecipeDetailLayout) -> some View {
    switch layout {
    case .single:
      ingredientsSection
      if !recipe.steps.isEmpty { stepsSection }
    case .split(let leading, let gutter, let trailing, _):
      HStack(alignment: .top, spacing: 0) {
        ingredientsSection
          .frame(width: leading, alignment: .leading)
          .accessibilityElement(children: .contain)
        Color.clear.frame(width: gutter, height: 0)
        // With no steps the trailing column is empty space (REC-053).
        if recipe.steps.isEmpty {
          Color.clear.frame(width: trailing, height: 0)
        } else {
          stepsSection
            .frame(width: trailing, alignment: .leading)
            .accessibilityElement(children: .contain)
        }
      }
    }
  }

  private var ingredientsSection: some View {
    section("Ingredients") {
      // A volume is an amount, so with no amount there is neither control.
      if MeasureFormatter.hasAmount(lines: recipe.ingredients) {
        RecipeDetailControlsRow(
          showsUnit: MeasureFormatter.hasVolume(lines: recipe.ingredients),
          showsQuantity: true, unit: unit, quantity: quantity,
          decrease: decreaseQuantity, increase: increaseQuantity
        )
      }
      ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
        lineView(line)
      }
    }
  }

  /// A build-in-glass drink has no steps: the header is omitted with the body, so the screen
  /// never shows a title over nothing.
  private var stepsSection: some View {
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

  @ViewBuilder
  private func lineView(_ line: RecipeIngredientLine) -> some View {
    let base = MeasureFormatter.base(lines: recipe.ingredients)
    let text = line.displayText(
      in: ingredients, unit: unit.wrappedValue, base: base, quantity: quantity
    )
    let spoken = line.spokenText(
      in: ingredients, unit: unit.wrappedValue, base: base, quantity: quantity
    )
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

/// The recipe's name, which takes the screen reader's focus when asked. A view of its own, so that
/// the focus binding is read in a body even when a test builds the screen around it.
private struct RecipeName: View {
  let name: String
  let takesFocus: Bool
  let focusTaken: () -> Void

  @AccessibilityFocusState private var isFocused: Bool

  var body: some View {
    Text(name)
      .font(.largeTitle.weight(.bold))
      .accessibilityAddTraits(.isHeader)
      .accessibilityFocused($isFocused)
      // A task, so that the name is on screen before focus is moved to it.
      .task(id: takesFocus) {
        guard takesFocus else { return }
        isFocused = true
        focusTaken()
      }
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
