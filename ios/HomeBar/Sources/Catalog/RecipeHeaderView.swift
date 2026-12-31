import SwiftUI

/// The name, descriptor and match status on the drink's header shade, with its drawing
/// (REC-080 to REC-082). The color runs on upward, behind the top bar and past an overscroll; the
/// words and the drawing start below the bar, so neither button ever sits over the drawing.
struct RecipeHeaderView: View {
  let recipe: Recipe
  /// `nil` while the owned set is unread, and then nothing is kept for it (REC-081).
  var status: String?
  /// Beside the list, where the status sits inside the header.
  var inPane = false
  /// A wide pane, with the larger name and drawing.
  var wide = false
  /// How far the color runs past each side of the words' area.
  var colorOutset = EdgeInsets()
  var takesFocus = false
  var focusTaken: () -> Void = {}

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize
  @ScaledMetric(relativeTo: .largeTitle) private var nameSize = RecipeDetailStyle.nameSize
  @ScaledMetric(relativeTo: .largeTitle) private var wideNameSize = RecipeDetailStyle.wideNameSize

  var body: some View {
    let shades = recipe.look.shades
    let header = shades.color(\.header)
    /// With one pane the status follows the header's content, across its bottom edge.
    let below = inPane ? nil : status
    VStack(spacing: 0) {
      content(shades)
        .padding(.horizontal, RecipeDetailLayout.padding)
        .padding(.top, RecipeDetailStyle.headerTopGap)
        .padding(
          .bottom, below == nil ? RecipeDetailStyle.headerBottomGap : RecipeDetailStyle.statusGap
        )
        .frame(maxWidth: .infinity, alignment: .leading)
        // Far past the top, so that the color reaches the screen's edge.
        .background {
          header.padding(.top, -1000).modifier(Outset(sides: colorOutset))
        }
      if let below {
        if dynamicTypeSize.isAccessibilitySize {
          boxedBelow(below, shades)
        } else {
          // The box is for a status too long for one line.
          ViewThatFits(in: .horizontal) {
            pill(below, shades)
              .fixedSize()
              .padding(.horizontal, RecipeDetailLayout.padding)
              .frame(maxWidth: .infinity, alignment: .leading)
              // The header's color behind the top half only.
              .background {
                VStack(spacing: 0) {
                  header
                  Color.clear
                }
                .modifier(Outset(sides: colorOutset))
              }
            boxedBelow(below, shades)
          }
        }
      }
    }
  }

  @ViewBuilder
  private func content(_ shades: Shades) -> some View {
    let words = words(shades)
    // REC-077: at an accessibility text size the drawing gives way to the words.
    if Self.showsDrawing(at: dynamicTypeSize) {
      let width = RecipeDetailStyle.drawingWidth(inPane: inPane, wide: wide)
      HeaderLayout(preferred: width) {
        words
        DrinkDrawing(look: recipe.look)
          // Room above for a leaf tip.
          .padding(.top, width * DrinkDrawing.headroom / DrinkDrawing.grid.width)
        // Measured, never seen: the name's longest word, which the drawing must leave room for.
        Text(longestWord)
          .font(nameFont)
          .fixedSize()
          .hidden()
          .accessibilityHidden(true)
      }
      // A wide drawing's slice passes its side by more than the header's padding (DRW-011).
      .padding(.trailing, wide ? RecipeDetailStyle.wideDrawingSideRoom : 0)
    } else {
      words.frame(maxWidth: .infinity, alignment: .leading)
    }
  }

  static func showsDrawing(at size: DynamicTypeSize) -> Bool { !size.isAccessibilitySize }

  private var nameFont: Font {
    .system(size: wide ? wideNameSize : nameSize, weight: .heavy)
  }

  private var longestWord: String {
    let words = recipe.name.components(separatedBy: " ")
    return words.max { $0.count < $1.count } ?? recipe.name
  }

  private func words(_ shades: Shades) -> some View {
    VStack(alignment: .leading, spacing: RecipeDetailStyle.descriptorGap) {
      // Deliberately not combined. Merging these would fold the descriptor into the
      // heading element, so VoiceOver's Headings rotor would read the descriptor as part
      // of the heading. Android keeps `heading()` on the name alone for the same reason.
      RecipeName(name: recipe.name, font: nameFont, takesFocus: takesFocus, focusTaken: focusTaken)
        .foregroundStyle(shades.color(\.text))
      Text(recipe.descriptor)
        .font(RecipeDetailStyle.descriptorFont)
        .foregroundStyle(shades.color(\.quietText))
      if inPane, let status {
        ViewThatFits(in: .horizontal) {
          pill(status, shades).fixedSize()
          box(status, shades)
        }
        .padding(.top, RecipeDetailStyle.statusGap)
      }
    }
  }

  private func pill(_ status: String, _ shades: Shades) -> some View {
    Text(status)
      .font(RecipeDetailStyle.pillFont)
      .foregroundStyle(Palette.onInk)
      .padding(.horizontal, RecipeDetailStyle.pillHorizontal)
      .padding(.vertical, RecipeDetailStyle.pillVertical)
      .background(shades.color(\.strong), in: Capsule())
  }

  private func box(_ status: String, _ shades: Shades) -> some View {
    Text(status)
      .font(RecipeDetailStyle.pillFont)
      .foregroundStyle(Palette.onInk)
      .padding(.horizontal, RecipeDetailStyle.pillHorizontal)
      .padding(.vertical, RecipeDetailStyle.pillVertical)
      .frame(maxWidth: .infinity, alignment: .leading)
      .background(
        shades.color(\.strong),
        in: RoundedRectangle(cornerRadius: RecipeDetailStyle.statusBoxCorner)
      )
  }

  private func boxedBelow(_ status: String, _ shades: Shades) -> some View {
    box(status, shades)
      .padding(.horizontal, RecipeDetailLayout.padding)
      .padding(.bottom, RecipeDetailStyle.statusBoxBottomGap)
      .background { shades.color(\.header).modifier(Outset(sides: colorOutset)) }
  }
}

/// Lets a background run past its view at the sides.
private struct Outset: ViewModifier {
  let sides: EdgeInsets

  func body(content: Content) -> some View {
    content.padding(.leading, -sides.leading).padding(.trailing, -sides.trailing)
  }
}

/// The page behind a split view, with a band of `color` of `width` from the trailing edge, top to
/// bottom, so that the recipe's pane beside the list can be colored to the top of the screen. An
/// iPad's split view starts its columns below the status bar, so only its container background
/// reaches there.
struct PaneBackdrop: ViewModifier {
  let color: Color
  /// `nil` for no band.
  let width: CGFloat?

  func body(content: Content) -> some View {
    content.containerBackground(for: .navigationSplitView) {
      ZStack(alignment: .topTrailing) {
        Palette.page
        if let width {
          color.frame(width: width)
        }
      }
      .ignoresSafeArea()
    }
  }
}

/// Carries the header's color up past the recipe's pane beside the list (REC-080).
struct HeaderTopBand: ViewModifier {
  let color: Color
  let headerHeight: CGFloat
  /// From the trailing edge, or `nil` for no band.
  let width: CGFloat?

  /// The scroll view's offset. It starts below the status bar, so the header has left the strip
  /// above the column once this reaches its height.
  @State private var scrolled: CGFloat = 0

  func body(content: Content) -> some View {
    content
      // Compared in the body, as the header is measured after the first of these.
      .onScrollGeometryChange(for: CGFloat.self) {
        $0.contentOffset.y
      } action: {
        scrolled = $1
      }
      // Gone once the header has scrolled away.
      .modifier(PaneBackdrop(color: color, width: scrolled < headerHeight ? width : nil))
  }
}

/// The words with the drawing at their trailing side. The drawing shrinks so that no word of the
/// name is broken, and moves below the words when it would get too small to do that.
private struct HeaderLayout: Layout {
  let preferred: CGFloat

  /// The drawing's width beside the words, or `nil` when it goes below them.
  private func beside(width: CGFloat, subviews: Subviews) -> CGFloat? {
    let word = subviews[2].sizeThatFits(.unspecified).width.rounded(.up)
    let room = min(preferred, width - RecipeDetailStyle.drawingGap - word)
    return room >= RecipeDetailStyle.drawingFloor ? room : nil
  }

  private func sizes(width: CGFloat, subviews: Subviews) -> (words: CGSize, drawing: CGSize) {
    let beside = beside(width: width, subviews: subviews)
    let drawing = subviews[1].sizeThatFits(
      ProposedViewSize(width: beside ?? min(preferred, width), height: nil)
    )
    let wordsWidth = beside.map { width - RecipeDetailStyle.drawingGap - $0 } ?? width
    let words = subviews[0].sizeThatFits(ProposedViewSize(width: wordsWidth, height: nil))
    return (CGSize(width: wordsWidth, height: words.height), drawing)
  }

  func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
    let width = proposal.replacingUnspecifiedDimensions().width
    let (words, drawing) = sizes(width: width, subviews: subviews)
    let isBeside = beside(width: width, subviews: subviews) != nil
    let height =
      isBeside ? max(words.height, drawing.height) : words.height + drawing.height
    return CGSize(width: width, height: height)
  }

  func placeSubviews(
    in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()
  ) {
    let (words, drawing) = sizes(width: bounds.width, subviews: subviews)
    let isBeside = beside(width: bounds.width, subviews: subviews) != nil
    subviews[0].place(at: bounds.origin, proposal: ProposedViewSize(width: words.width, height: nil))
    subviews[1].place(
      at: CGPoint(x: bounds.maxX, y: isBeside ? bounds.minY : bounds.minY + words.height),
      anchor: .topTrailing, proposal: ProposedViewSize(drawing)
    )
    subviews[2].place(at: bounds.origin, proposal: .unspecified)
  }
}

/// The recipe's name, which takes the screen reader's focus when asked. A view of its own, so that
/// the focus binding is read in a body even when a test builds the screen around it.
private struct RecipeName: View {
  let name: String
  let font: Font
  let takesFocus: Bool
  let focusTaken: () -> Void

  @AccessibilityFocusState private var isFocused: Bool

  var body: some View {
    Text(name)
      .font(font)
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

private struct RecipeHeaderPreview: View {
  private let catalog = try? CatalogClient.liveValue.load()

  var body: some View {
    ScrollView {
      VStack(spacing: 24) {
        ForEach(["Dry Martini", "Mojito", "Canchanchara"], id: \.self) { name in
          if let recipe = catalog?.recipes.first(where: { $0.name == name }) {
            RecipeHeaderView(recipe: recipe, status: Copy.Match.status(for: .oneAway))
            RecipeHeaderView(recipe: recipe, status: Copy.Match.status(for: .ready), inPane: true)
          }
        }
      }
    }
    .background(Palette.page)
  }
}

#Preview("Header, light") { RecipeHeaderPreview().preferredColorScheme(.light) }
#Preview("Header, dark") { RecipeHeaderPreview().preferredColorScheme(.dark) }
#Preview("Header, largest text") {
  RecipeHeaderPreview().environment(\.dynamicTypeSize, .accessibility5)
}
