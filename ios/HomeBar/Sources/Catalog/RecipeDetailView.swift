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
  /// Beside the list, where the status sits inside the header (REC-081).
  var inPane = false

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize
  @State private var headerSize = CGSize.zero
  @ScaledMetric(relativeTo: .title) private var stepNumberSide = RecipeDetailStyle.stepNumberSide

  var body: some View {
    GeometryReader { proxy in
      scroll(
        RecipeDetailLayout.make(
          areaWidth: proxy.size.width, folds: proxy.hingeRegions, hasSteps: !recipe.steps.isEmpty
        ),
        wide: inPane && proxy.size.width >= RecipeDetailStyle.widePane,
        sides: proxy.safeAreaInsets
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
  func scroll(
    _ layout: RecipeDetailLayout, wide: Bool = false, sides: EdgeInsets = EdgeInsets()
  ) -> some View {
    // At a hinge the header and the lines below the columns stop where the leading column does.
    var limit: CGFloat?
    if case .split(let leading, _, _, atHinge: true) = layout { limit = leading }
    return ScrollView {
      VStack(alignment: .leading, spacing: 0) {
        RecipeHeaderView(
          recipe: recipe, status: match.map { Copy.Match.status(for: $0.group) }, inPane: inPane,
          wide: wide,
          // The color fills the pane's side insets too, as under the iPhone Duo's side bar. Not
          // the leading one beside the list, which is the list's own room, nor past a hinge.
          colorOutset: EdgeInsets(
            top: 0, leading: inPane ? 0 : sides.leading, bottom: 0,
            trailing: limit == nil ? sides.trailing : 0
          ),
          takesFocus: takesFocus, focusTaken: focusTaken
        )
        .frame(maxWidth: limit.map { $0 + RecipeDetailLayout.padding }, alignment: .leading)
        .onGeometryChange(for: CGSize.self, of: \.size) { headerSize = $0 }

        VStack(alignment: .leading, spacing: 24) {
          columns(layout)

          // Last on the screen, after the ingredients when there are no steps. No source, no view,
          // so the stack adds no spacing for it either.
          if let source = recipe.source {
            sourceLine(source)
              .frame(maxWidth: limit, alignment: .leading)
          }
        }
        // Inside the scroll view, so the area the folds are reported in is not inset by it.
        .padding(.horizontal, RecipeDetailLayout.padding)
        .padding(.top, 20)
        .padding(.bottom)
      }
      // Anchored to the leading edge, so a column beside a hinge stays beside it.
      .frame(maxWidth: .infinity, alignment: .leading)
    }
    .modifier(
      HeaderTopBand(
        color: recipe.look.shades.color(\.header), headerHeight: headerSize.height,
        width: inPane && limit == nil ? headerSize.width + sides.trailing : nil
      )
    )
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
          shades: recipe.look.shades,
          showsUnit: MeasureFormatter.hasVolume(lines: recipe.ingredients),
          showsQuantity: true, unit: unit, quantity: quantity,
          decrease: decreaseQuantity, increase: increaseQuantity
        )
      }
      VStack(spacing: RecipeDetailStyle.rowGap) {
        ForEach(Array(recipe.ingredients.enumerated()), id: \.offset) { _, line in
          lineView(line)
        }
      }
    }
  }

  /// A build-in-glass drink has no steps: the header is omitted with the body, so the screen
  /// never shows a title over nothing.
  private var stepsSection: some View {
    section("Steps") {
      VStack(alignment: .leading, spacing: RecipeDetailStyle.stepSpacing) {
        ForEach(Array(recipe.steps.enumerated()), id: \.offset) { index, step in
          stepView(index + 1, step)
        }
      }
    }
  }

  private func stepView(_ number: Int, _ step: String) -> some View {
    let shades = recipe.look.shades
    // At an accessibility text size the words take the full width, under their number.
    let layout =
      dynamicTypeSize.isAccessibilitySize
      ? AnyLayout(VStackLayout(alignment: .leading, spacing: RecipeDetailStyle.stepGap))
      : AnyLayout(HStackLayout(alignment: .top, spacing: RecipeDetailStyle.stepGap))
    return layout {
      Text(String(number))
        .font(RecipeDetailStyle.stepNumberFont)
        .foregroundStyle(shades.color(\.text))
        .frame(minWidth: stepNumberSide, minHeight: stepNumberSide)
        .background(shades.color(\.header), in: Circle())
      Text(step).font(.body)
        .padding(.top, dynamicTypeSize.isAccessibilitySize ? 0 : 2)
    }
    .frame(maxWidth: .infinity, alignment: .leading)
    .accessibilityElement(children: .ignore)
    .accessibilityLabel("Step \(number). \(step)")
  }

  @ViewBuilder
  private func sourceLine(_ source: RecipeSource) -> some View {
    let text = Text(source.displayText).font(.footnote)
    if source.url == nil {
      text
        .foregroundStyle(Palette.quietInk)
        .frame(maxWidth: .infinity, alignment: .leading)
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityLabel(source.spokenText)
    } else {
      // Underlined, as color alone would not mark a link (SHL-057).
      Button(action: tapSource) {
        text
          .underline()
          .foregroundStyle(Palette.ink)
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

  private func lineView(_ line: RecipeIngredientLine) -> some View {
    let base = MeasureFormatter.base(lines: recipe.ingredients)
    let spoken = line.spokenText(
      in: ingredients, unit: unit.wrappedValue, base: base, quantity: quantity
    )
    // Ownership needs the pantry; optional is the catalog's, so it shows either way.
    let isOwned = owned.map {
      MatchPolicy.isSettled(line, owned: $0, alwaysOwned: ingredients.alwaysOwnedIds)
    }
    let isOptional = MatchPolicy.isOptional(line)
    let suggested = line.brandSuggestion
    let mark = LineMark(owned: isOwned)
    let shades = recipe.look.shades
    return HStack(spacing: RecipeDetailStyle.measureGap) {
      lineText(line, base: base, isOptional: isOptional)
        .frame(maxWidth: .infinity, alignment: .leading)
      switch mark {
      case .owned:
        Image(systemName: "checkmark.circle.fill")
          .symbolRenderingMode(.palette)
          .foregroundStyle(Palette.onInk, shades.color(\.strong))
          .font(RecipeDetailStyle.markFont)
      case .notOwned:
        Image(systemName: "circle")
          .foregroundStyle(Palette.ring)
          .font(RecipeDetailStyle.markFont)
      case .unread:
        EmptyView()
      }
    }
    .foregroundStyle(Palette.ink)
    .padding(.leading, RecipeDetailStyle.rowLeading)
    .padding(.trailing, RecipeDetailStyle.rowTrailing)
    .padding(.vertical, RecipeDetailStyle.rowVertical)
    .frame(maxWidth: .infinity, minHeight: RecipeDetailStyle.rowMinHeight, alignment: .leading)
    .background(
      shades.color(mark == .owned ? \.header : \.card),
      in: RoundedRectangle(cornerRadius: RecipeDetailStyle.rowCorner)
    )
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(
      [
        spoken, suggested, isOptional ? Copy.Match.optionalLine : nil,
        isOwned.map { $0 ? Copy.Match.lineOwned : Copy.Match.lineNotOwned }
      ]
        .compactMap { $0 }.joined(separator: ", ")
    )
  }

  private func section<Content: View>(
    _ title: String, @ViewBuilder content: () -> Content
  ) -> some View {
    VStack(alignment: .leading, spacing: RecipeDetailStyle.headingGap) {
      Text(title)
        .font(RecipeDetailStyle.headingFont)
        .accessibilityAddTraits(.isHeader)
      content()
    }
  }
}

extension RecipeDetailView {
  /// The measure first, in a column as wide as the recipe's widest, then the rest of the line. At
  /// an accessibility text size the measure is above it. A line with no measure starts at the edge.
  @ViewBuilder
  private func lineText(_ line: RecipeIngredientLine, base: Int?, isOptional: Bool) -> some View {
    let text = line.displayText(
      in: ingredients, unit: unit.wrappedValue, base: base, quantity: quantity
    )
    let measure = MeasureFormatter.text(
      line: line, unit: unit.wrappedValue, base: base, quantity: quantity
    )
    let rest = measure.map { String(text.dropFirst($0.count).drop(while: \.isWhitespace)) } ?? text
    let name =
      isOptional
      ? Text("\(Text(rest)) \(Text(Copy.Match.optionalLineShown).foregroundStyle(Palette.quietInk))")
      : Text(rest)
    // The line's words, with any suggested brand under them (REC-089).
    let words = VStack(alignment: .leading, spacing: 0) {
      name.font(RecipeDetailStyle.lineFont)
      if let suggested = line.brandSuggestion {
        Text(suggested).font(RecipeDetailStyle.brandFont).foregroundStyle(Palette.quietInk)
      }
    }

    if let measure {
      let measureText = Text(measure).font(RecipeDetailStyle.measureFont)
      if dynamicTypeSize.isAccessibilitySize {
        VStack(alignment: .leading, spacing: 0) {
          measureText
          words
        }
      } else {
        HStack(alignment: .firstTextBaseline, spacing: RecipeDetailStyle.measureGap) {
          ZStack(alignment: .leading) {
            ForEach(Array(measures(base: base).enumerated()), id: \.offset) { _, other in
              Text(other).font(RecipeDetailStyle.measureFont).hidden()
            }
            measureText
          }
          .fixedSize()
          words
        }
      }
    } else {
      words
    }
  }

  private func measures(base: Int?) -> [String] {
    recipe.ingredients.compactMap {
      MeasureFormatter.text(line: $0, unit: unit.wrappedValue, base: base, quantity: quantity)
    }
  }
}

/// What a line shows of the pantry (REC-084).
enum LineMark: Equatable {
  case owned, notOwned
  /// The owned set isn't read yet: no mark.
  case unread

  init(owned: Bool?) {
    switch owned {
    case true: self = .owned
    case false: self = .notOwned
    case nil: self = .unread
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
