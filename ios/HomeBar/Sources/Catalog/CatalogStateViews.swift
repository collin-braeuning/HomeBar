import SwiftUI

/// The recipe pane with nothing selected. Not an error, and it announces nothing by itself.
struct CatalogPromptView: View {
  /// True when this replaces a recipe that held the screen reader's focus.
  var takesFocus = false
  var focusTaken: () -> Void = {}
  /// Beside the list, where the pane has the panel color (REC-086).
  var inPane = false

  /// The pane's width out to the screen's edge.
  @State private var paneWidth: CGFloat = 0

  @AccessibilityFocusState private var isFocused: Bool

  var body: some View {
    CenteredMessage {
      // One element inside the scroll view, so that it can still be scrolled.
      VStack(spacing: MessageStyle.spacing) {
        MessageDrawing(.chooseDrink).padding(.bottom, MessageStyle.gap)
        Text(Copy.Prompt.heading).messageHeading()
        Text(Copy.Prompt.body).messageBody()
      }
      .accessibilityElement(children: .ignore)
      .accessibilityLabel(Copy.Prompt.announcement)
      .accessibilityFocused($isFocused)
    }
    .onGeometryChange(for: CGFloat.self) {
      $0.size.width + $0.safeAreaInsets.trailing
    } action: {
      paneWidth = $0
    }
    // The column's own background, and the strip above it (see `PaneBackdrop`).
    .containerBackground(inPane ? Palette.panel : Palette.page, for: .navigation)
    .modifier(PaneBackdrop(color: Palette.panel, width: inPane ? paneWidth : nil))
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
      MessageDrawing(.noRecipes).padding(.bottom, MessageStyle.gap)
      Text("No recipes yet").messageHeading()
      Text("The catalog is empty. Recipes will appear here once some are added.").messageBody()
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
      MessageDrawing(.unreadable).padding(.bottom, MessageStyle.gap)
      Text("Couldn't load recipes").messageHeading()
      Text("Something went wrong reading the recipe catalog. Try closing and reopening the app.")
        .messageBody()
    }
    .accessibilityElement(children: .combine)
    .accessibilityLabel(Self.announcement)
    .accessibilityAddTraits(.isStaticText)
    .announces(Self.announcement, .assertive)
  }
}

#Preview("Prompt") { CatalogPromptView() }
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

  static func arrangement(contentWidth: CGFloat, size: DynamicTypeSize) -> Arrangement {
    if size.isAccessibilitySize {
      .largeRows
    } else if contentWidth < RecipeCardStyle.buyTilesMinWidth {
      .rows
    } else {
      .tiles
    }
  }

  var body: some View {
    SuggestionGroup(
      items: suggestions,
      arrangement: Self.arrangement(contentWidth: contentWidth, size: dynamicTypeSize)
    ) { suggestion, arrangement in
      switch arrangement {
      case .tiles: tile(suggestion)
      case .rows: row(suggestion)
      case .largeRows: largeRow(suggestion)
      }
    }
  }

  private func tile(_ suggestion: Suggestion) -> some View {
    SuggestionTile {
      let ingredient = suggestion.ingredient
      CategoryIcon(category: ingredient.category, color: ingredient.color, side: RecipeCardStyle.buyIconSide)
    } words: {
      words(suggestion, name: RecipeCardStyle.buyNameFont, note: RecipeCardStyle.buyNoteFont)
    }
    .modifier(SuggestionFill(color: suggestion.ingredient.color))
  }

  private func row(_ suggestion: Suggestion) -> some View {
    let ingredient = suggestion.ingredient
    return SuggestionRow {
      CategoryIcon(
        category: ingredient.category, color: ingredient.color, side: RecipeCardStyle.buyBareIconSide,
        bareOn: Shades.of(ingredient.color).color(\.card)
      )
    } name: {
      Text(suggestion.ingredient.name)
        .font(RecipeCardStyle.buyRowNameFont)
        .foregroundStyle(Palette.ink)
    } note: {
      Text(Copy.Match.finishes(suggestion.finishes))
        .font(RecipeCardStyle.buyRowNoteFont)
        .foregroundStyle(Palette.controlInk)
    }
    .modifier(SuggestionFill(color: ingredient.color))
  }

  private func largeRow(_ suggestion: Suggestion) -> some View {
    SuggestionLargeRow {
      CategoryIcon(
        category: suggestion.ingredient.category, color: suggestion.ingredient.color,
        side: RecipeCardStyle.buyLargeIconSide
      )
    } words: {
      words(suggestion, name: RecipeCardStyle.buyNameFont, note: RecipeCardStyle.buyNoteFont)
    }
    .modifier(SuggestionFill(color: suggestion.ingredient.color))
  }

  private func words(_ suggestion: Suggestion, name: Font, note: Font) -> some View {
    VStack(alignment: .leading, spacing: 0) {
      Text(suggestion.ingredient.name).font(name).foregroundStyle(Palette.ink)
      Text(Copy.Match.finishes(suggestion.finishes)).font(note).foregroundStyle(Palette.controlInk)
    }
  }
}

// The suggestions' layouts, which a loading list's placeholders take too (REC-087).

/// Tiles side by side, or rows.
struct SuggestionGroup<Item: Identifiable, Content: View>: View {
  let items: [Item]
  let arrangement: BuySuggestions.Arrangement
  @ViewBuilder let content: (Item, BuySuggestions.Arrangement) -> Content

  /// The engine never suggests more (REC-011).
  private static var columns: Int { 3 }

  var body: some View {
    if arrangement == .tiles {
      HStack(alignment: .top, spacing: RecipeCardStyle.buyGap) {
        ForEach(items) { content($0, arrangement) }
        // Empty places, so that one or two tiles are no wider than three.
        ForEach(items.count..<max(Self.columns, items.count), id: \.self) { _ in
          Color.clear.frame(maxWidth: .infinity, maxHeight: 0).accessibilityHidden(true)
        }
      }
      .fixedSize(horizontal: false, vertical: true)
    } else {
      VStack(spacing: RecipeCardStyle.buyRowGap) {
        ForEach(items) { content($0, arrangement) }
      }
    }
  }
}

struct SuggestionTile<Icon: View, Words: View>: View {
  @ViewBuilder let icon: Icon
  @ViewBuilder let words: Words

  var body: some View {
    VStack(alignment: .leading, spacing: RecipeCardStyle.buyGap) {
      icon
      Spacer(minLength: 0)
      words
    }
    .padding(RecipeCardStyle.buyInset)
    .frame(
      maxWidth: .infinity, minHeight: RecipeCardStyle.buyTileMinHeight, maxHeight: .infinity,
      alignment: .topLeading
    )
  }
}

struct SuggestionRow<Icon: View, Name: View, Note: View>: View {
  @ViewBuilder let icon: Icon
  @ViewBuilder let name: Name
  @ViewBuilder let note: Note

  var body: some View {
    HStack(spacing: RecipeCardStyle.buyIconGap) {
      icon
      name
      Spacer(minLength: RecipeCardStyle.buyGap)
      note
    }
    .padding(RecipeCardStyle.buyInset)
  }
}

/// A row at an accessibility text size.
struct SuggestionLargeRow<Icon: View, Words: View>: View {
  @ViewBuilder let icon: Icon
  @ViewBuilder let words: Words

  var body: some View {
    HStack(spacing: RecipeCardStyle.buyInset) {
      icon
      words
      Spacer(minLength: 0)
    }
    .padding(RecipeCardStyle.inset)
  }
}

/// A suggestion's fill and corners, and the one element it speaks as (REC-011).
private struct SuggestionFill: ViewModifier {
  /// The ingredient's color (REC-076).
  let color: UInt32

  func body(content: Content) -> some View {
    content
      .background(
        Shades.of(color).color(\.card),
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
    ("Lemon juice", IngredientCategory.juice, 0xFFE75C), ("White rum", .spirit, 0x5BBDEB),
    ("Soda water", .mixer, 0x5CC0FA)
  ].map { name, category, color in
    BuySuggestions.Suggestion(
      ingredient: Ingredient(id: UUID(), name: name, category: category, color: UInt32(color)), finishes: 1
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
