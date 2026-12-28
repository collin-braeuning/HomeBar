import SwiftUI

/// The heart as drawn on a card: at least 44 × 44, growing with the text size.
struct FavoriteGlyph: View {
  let isFavorite: Bool

  var body: some View {
    Image(systemName: isFavorite ? "heart.fill" : "heart")
      .font(.title3)
      .frame(minWidth: 44, minHeight: 44)
      .contentShape(Rectangle())
  }
}

/// A card's heart. It names its recipe, so a list of them can be told apart.
struct RowFavoriteButton: View {
  let recipeName: String
  let isFavorite: Bool
  /// The card's drink, which colors the heart.
  let shades: Shades
  let tap: () -> Void

  var body: some View {
    Button(action: tap) {
      FavoriteGlyph(isFavorite: isFavorite)
        .foregroundStyle(shades.color(isFavorite ? \.strong : \.text))
    }
      .buttonStyle(.borderless)
      .accessibilityLabel(
        isFavorite ? Copy.Favorites.remove(recipeName) : Copy.Favorites.add(recipeName)
      )
      .accessibilityAddTraits(isFavorite ? .isSelected : [])
  }
}

/// The detail's heart, in the navigation bar.
struct DetailFavoriteButton: View {
  let isFavorite: Bool
  let tap: () -> Void

  var body: some View {
    // Not a toggle: the navigation bar fills one that is on, leaving a plain heart on the fill.
    Button(action: tap) {
      Label(
        isFavorite ? Copy.Favorites.remove : Copy.Favorites.add,
        systemImage: isFavorite ? "heart.fill" : "heart"
      )
      .labelStyle(.iconOnly)
      .foregroundStyle(Palette.ink)
    }
    .buttonStyle(BarHeartStyle())
    .accessibilityAddTraits(isFavorite ? .isSelected : [])
  }
}

/// A style of its own, because the navigation bar drops the selected trait of a standard button.
private struct BarHeartStyle: ButtonStyle {
  func makeBody(configuration: Configuration) -> some View {
    configuration.label
      .contentShape(Rectangle())
      .opacity(configuration.isPressed ? 0.5 : 1)
  }
}

struct FavoritesFilterToggle: View {
  let isOn: Bool
  let toggle: () -> Void

  var body: some View {
    // No toggle style: the navigation bar draws the button, and `.button` adds a second shape.
    // On, the bar fills it with the tint, which is ink, so the word is in onInk (SHL-055).
    Toggle(isOn: Binding(get: { isOn }, set: { _ in toggle() })) {
      Text(Copy.Favorites.filter)
        .foregroundStyle(isOn ? Palette.onInk : Palette.ink)
    }
      .accessibilityValue(isOn ? Copy.Favorites.filterOn : Copy.Favorites.filterOff)
  }
}

/// Shown where the recipes would be when the filter leaves none.
struct EmptyFavoritesView: View {
  var announce: (String) -> Void = { AccessibilityNotification.Announcement($0).post() }

  var body: some View {
    VStack(spacing: MessageStyle.spacing) {
      MessageDrawing(.noFavorites).padding(.bottom, MessageStyle.gap)
      Text(Copy.Favorites.emptyTitle)
        .messageHeading()
        .accessibilityAddTraits(.isHeader)
      Text(Copy.Favorites.emptyBody).messageBody()
    }
    .multilineTextAlignment(.center)
    .frame(maxWidth: .infinity)
    .padding(.vertical, 32)
    .onAppear { announce("\(Copy.Favorites.emptyTitle). \(Copy.Favorites.emptyBody)") }
  }
}
