import SwiftUI

extension MessagePlacement {
  /// The placement in the area `proxy` measures.
  fileprivate static func make(in proxy: GeometryProxy) -> Self {
    make(contentWidth: proxy.size.width, folds: proxy.hingeRegions)
  }
}

/// A centred message that scrolls once it stops fitting.
///
/// At the largest accessibility text sizes, or in a short landscape window, the icon and the
/// wrapped body outgrow the viewport. A centred `VStack` alone would clip whatever overflows
/// with no way to reach it, so these states would be the only screens in the app that fail
/// SHL-032. `CatalogListView` and `RecipeDetailView` already scroll, as does Android's
/// `StateMessage`. At a hinge the whole message is on one side of it (REC-067).
private struct CenteredMessage<Content: View>: View {
  private let content: Content

  init(@ViewBuilder content: () -> Content) {
    self.content = content()
  }

  var body: some View {
    GeometryReader { proxy in
      let placement = MessagePlacement.make(in: proxy)
      ScrollView {
        VStack(spacing: 12) {
          content
        }
        .multilineTextAlignment(.center)
        .padding()
        // minHeight, not a fixed height: the content centres for as long as it fits, and
        // grows past the viewport when it does not, which is what makes the ScrollView
        // engage rather than clip.
        .frame(width: placement.width)
        .frame(minHeight: proxy.size.height)
        .padding(.leading, placement.offset)
        .frame(maxWidth: .infinity, alignment: .leading)
      }
    }
  }
}

/// The wait for the catalog, on one side of a hinge like the other states (REC-067).
struct CatalogLoadingView: View {
  var body: some View {
    GeometryReader { proxy in
      let placement = MessagePlacement.make(in: proxy)
      // Labelled so VoiceOver announces the wait. A bare ProgressView reads as
      // nothing at all, which is indistinguishable from an empty screen.
      ProgressView()
        .accessibilityLabel("Loading recipes")
        .frame(width: placement.width, height: proxy.size.height)
        .padding(.leading, placement.offset)
    }
  }
}

/// The recipe pane with nothing selected. Not an error, and it announces nothing by itself.
struct CatalogPromptView: View {
  /// True when this replaces a recipe that held the screen reader's focus.
  var takesFocus = false
  var focusTaken: () -> Void = {}

  @AccessibilityFocusState private var isFocused: Bool

  var body: some View {
    CenteredMessage {
      // One element inside the scroll view, so that it can still be scrolled.
      VStack(spacing: 12) {
        Text(Copy.Prompt.heading)
          .font(.title2.weight(.semibold))
        Text(Copy.Prompt.body)
          .font(.body)
          .foregroundStyle(Palette.quietInk)
      }
      .accessibilityElement(children: .ignore)
      .accessibilityLabel(Copy.Prompt.announcement)
      .accessibilityFocused($isFocused)
    }
    .task(id: takesFocus) {
      guard takesFocus else { return }
      isFocused = true
      focusTaken()
    }
  }
}

/// A valid catalog that contains no recipes (REC-002). Calm, nothing is wrong.
struct CatalogEmptyView: View {
  private static let announcement = "No recipes yet. The catalog is empty."

  var body: some View {
    CenteredMessage {
      Image(systemName: "wineglass")
        .font(.largeTitle)
        .foregroundStyle(Palette.quietInk)
        .accessibilityHidden(true)
      Text("No recipes yet")
        .font(.title2.weight(.semibold))
      Text("The catalog is empty. Recipes will appear here once some are added.")
        .font(.body)
        .foregroundStyle(Palette.quietInk)
    }
    .accessibilityElement(children: .combine)
    .accessibilityLabel(Self.announcement)
    .announces(Self.announcement, .polite)
  }
}

/// The catalog as a whole could not be read (REC-003). Never shown for an empty catalog.
struct CatalogErrorView: View {
  private static let announcement =
    "Error. Couldn't load recipes. Something went wrong reading the catalog."

  var body: some View {
    CenteredMessage {
      Image(systemName: "exclamationmark.triangle")
        .font(.largeTitle)
        .foregroundStyle(Palette.warningMark)
        .accessibilityHidden(true)
      Text("Couldn't load recipes")
        .font(.title2.weight(.semibold))
      Text("Something went wrong reading the recipe catalog. Try closing and reopening the app.")
        .font(.body)
        .foregroundStyle(Palette.quietInk)
    }
    .accessibilityElement(children: .combine)
    .accessibilityLabel(Self.announcement)
    .accessibilityAddTraits(.isStaticText)
    .announces(Self.announcement, .assertive)
  }
}

#Preview("Prompt") { CatalogPromptView() }
#Preview("Loading") { CatalogLoadingView() }
#Preview("Empty") { CatalogEmptyView() }
#Preview("Error") { CatalogErrorView() }

/// The notes about the pantry above the list: a hint to mark ingredients (REC-012), or a warning
/// that the bar can't be read (REC-013, REC-014), which carries a mark and announces itself.
struct PantryNotice: View {
  enum Kind: CaseIterable {
    case nothingMarked, unreadable, stale
  }

  let kind: Kind

  var body: some View {
    let isWarning = kind != .nothingMarked
    HStack(spacing: RecipeCardStyle.noticeGap) {
      Image(systemName: isWarning ? "exclamationmark.triangle" : "list.bullet")
        .font(.title3)
        .foregroundStyle(isWarning ? Palette.warningMark : Palette.ink)
        .frame(minWidth: RecipeCardStyle.noticeIconSide)
        .accessibilityHidden(true)
      Text(text)
        .font(RecipeCardStyle.noticeFont)
        .foregroundStyle(isWarning ? Palette.warningText : Palette.ink)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
    .padding(RecipeCardStyle.noticeInset)
    .frame(minHeight: RecipeCardStyle.noticeMinHeight)
    .background(
      isWarning ? Palette.warningFill : Palette.panel,
      in: RoundedRectangle(cornerRadius: RecipeCardStyle.noticeCorner)
    )
    .onAppear {
      if let announcement { AccessibilityNotification.Announcement(announcement).post() }
    }
  }

  private var text: String {
    switch kind {
    case .nothingMarked: Copy.Match.emptyPantryNote
    case .unreadable: Copy.Match.pantryUnreadable
    case .stale: Copy.Match.pantryStale
    }
  }

  private var announcement: String? {
    switch kind {
    case .nothingMarked: nil
    case .unreadable: Copy.Match.pantryUnreadableAnnouncement
    case .stale: Copy.Match.pantryStaleAnnouncement
    }
  }
}

/// "Worth buying next": each suggestion in its category's color (REC-076). Tiles side by side,
/// three to the width however many there are; rows where the list is too narrow for them and at
/// an accessibility text size (REC-077).
struct BuySuggestions: View {
  struct Suggestion: Identifiable {
    let ingredient: Ingredient
    let finishes: Int
    var id: Ingredient.ID { ingredient.id }
  }

  enum Arrangement {
    case tiles, rows, largeRows
  }

  let suggestions: [Suggestion]
  /// The list's width less its edges.
  let contentWidth: CGFloat

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize
  @Environment(\.colorScheme) private var colorScheme

  static func arrangement(contentWidth: CGFloat, size: DynamicTypeSize) -> Arrangement {
    if size.isAccessibilitySize {
      .largeRows
    } else if contentWidth < RecipeCardStyle.buyTilesMinWidth {
      .rows
    } else {
      .tiles
    }
  }

  /// The engine never suggests more (REC-011).
  private static let columns = 3

  var body: some View {
    let arrangement = Self.arrangement(contentWidth: contentWidth, size: dynamicTypeSize)
    if arrangement == .tiles {
      HStack(alignment: .top, spacing: RecipeCardStyle.buyGap) {
        ForEach(suggestions) { tile($0) }
        // Empty places, so that one or two tiles are no wider than three.
        ForEach(suggestions.count..<max(Self.columns, suggestions.count), id: \.self) { _ in
          Color.clear.frame(maxWidth: .infinity, maxHeight: 0).accessibilityHidden(true)
        }
      }
      .fixedSize(horizontal: false, vertical: true)
    } else {
      VStack(spacing: RecipeCardStyle.buyRowGap) {
        ForEach(suggestions) { suggestion in
          if arrangement == .rows { row(suggestion) } else { largeRow(suggestion) }
        }
      }
    }
  }

  private func tile(_ suggestion: Suggestion) -> some View {
    VStack(alignment: .leading, spacing: RecipeCardStyle.buyGap) {
      CategoryIcon(category: suggestion.ingredient.category, side: RecipeCardStyle.buyIconSide)
      Spacer(minLength: 0)
      words(suggestion, name: RecipeCardStyle.buyNameFont, note: RecipeCardStyle.buyNoteFont)
    }
    .padding(RecipeCardStyle.buyInset)
    .frame(
      maxWidth: .infinity, minHeight: RecipeCardStyle.buyTileMinHeight, maxHeight: .infinity,
      alignment: .topLeading
    )
    .modifier(SuggestionFill(category: suggestion.ingredient.category))
  }

  private func row(_ suggestion: Suggestion) -> some View {
    let category = suggestion.ingredient.category
    return HStack(spacing: RecipeCardStyle.buyIconGap) {
      CategoryIcon(
        category: category, side: RecipeCardStyle.buyBareIconSide,
        bare: (IngredientColors.of(category).suggestion, colorScheme)
      )
      Text(suggestion.ingredient.name)
        .font(RecipeCardStyle.buyRowNameFont)
        .foregroundStyle(Palette.ink)
      Spacer(minLength: RecipeCardStyle.buyGap)
      Text(Copy.Match.finishes(suggestion.finishes))
        .font(RecipeCardStyle.buyRowNoteFont)
        .foregroundStyle(Palette.controlInk)
    }
    .padding(RecipeCardStyle.buyInset)
    .modifier(SuggestionFill(category: category))
  }

  private func largeRow(_ suggestion: Suggestion) -> some View {
    HStack(spacing: RecipeCardStyle.buyInset) {
      CategoryIcon(
        category: suggestion.ingredient.category, side: RecipeCardStyle.buyLargeIconSide
      )
      words(suggestion, name: RecipeCardStyle.buyNameFont, note: RecipeCardStyle.buyNoteFont)
      Spacer(minLength: 0)
    }
    .padding(RecipeCardStyle.inset)
    .modifier(SuggestionFill(category: suggestion.ingredient.category))
  }

  private func words(_ suggestion: Suggestion, name: Font, note: Font) -> some View {
    VStack(alignment: .leading, spacing: 0) {
      Text(suggestion.ingredient.name).font(name).foregroundStyle(Palette.ink)
      Text(Copy.Match.finishes(suggestion.finishes)).font(note).foregroundStyle(Palette.controlInk)
    }
  }
}

/// A suggestion's fill and corners, and the one element it speaks as (REC-011).
private struct SuggestionFill: ViewModifier {
  let category: IngredientCategory

  func body(content: Content) -> some View {
    content
      .background(
        IngredientColors.of(category).suggestion,
        in: RoundedRectangle(cornerRadius: RecipeCardStyle.buyCorner)
      )
      .accessibilityElement(children: .combine)
  }
}

private struct PantryNoticePreview: View {
  var body: some View {
    VStack(spacing: RecipeCardStyle.listGap) {
      ForEach(PantryNotice.Kind.allCases, id: \.self) { PantryNotice(kind: $0) }
    }
    .padding()
    .background(Palette.page)
  }
}

private struct BuySuggestionsPreview: View {
  private let suggestions = [
    ("Lemon juice", IngredientCategory.juice), ("White rum", .spirit), ("Soda water", .mixer)
  ].map { name, category in
    BuySuggestions.Suggestion(
      ingredient: Ingredient(id: UUID(), name: name, category: category), finishes: 1
    )
  }

  var body: some View {
    VStack(spacing: RecipeCardStyle.listGap) {
      BuySuggestions(suggestions: suggestions, contentWidth: 370)
      BuySuggestions(suggestions: suggestions, contentWidth: 288)
      BuySuggestions(suggestions: suggestions, contentWidth: 370)
        .environment(\.dynamicTypeSize, .accessibility3)
    }
    .padding()
    .background(Palette.page)
  }
}

#Preview("Notices, light") { PantryNoticePreview().preferredColorScheme(.light) }
#Preview("Notices, dark") { PantryNoticePreview().preferredColorScheme(.dark) }
#Preview("Suggestions, light") { BuySuggestionsPreview().preferredColorScheme(.light) }
#Preview("Suggestions, dark") { BuySuggestionsPreview().preferredColorScheme(.dark) }
