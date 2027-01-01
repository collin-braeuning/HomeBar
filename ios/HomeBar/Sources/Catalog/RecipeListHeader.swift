import SwiftUI

/// The list's Filter button (015 FR-015). On, it is filled with the text color and shows how many
/// filters are on, which is also its spoken state.
struct FilterButton: View {
  let count: Int
  let open: () -> Void

  var body: some View {
    Group {
      if count > 0 {
        button.buttonStyle(.glassProminent).tint(Palette.ink)
      } else {
        button
      }
    }
    .accessibilityLabel(Copy.Filters.button)
    .accessibilityValue(count > 0 ? Copy.Filters.on(count) : Copy.Filters.noneOn)
  }

  private var button: some View {
    Button(action: open) {
      HStack(spacing: 6) {
        Image(systemName: "line.3.horizontal.decrease")
        Text(Copy.Filters.button).fontWeight(.semibold)
        if count > 0 {
          Text(verbatim: "\(count)")
            .font(.subheadline.weight(.bold))
            .foregroundStyle(Palette.ink)
            .padding(.horizontal, 7)
            .frame(minWidth: 22, minHeight: 22)
            .background(Palette.onInk, in: Capsule())
        }
      }
      .foregroundStyle(count > 0 ? Palette.onInk : Palette.ink)
    }
  }
}

/// "Showing n of m", with the one action that turns every narrowing off (PAN-031, REC-094). Both
/// lists pin it inside their scroll view. Its announcement is posted by the screen.
struct NarrowingLine: View {
  let text: String
  let clear: () -> Void

  var body: some View {
    // Centre-aligned so the count and the button share one baseline band at any height.
    HStack(alignment: .center) {
      Text(text).font(.footnote).foregroundStyle(Palette.quietInk)
      Spacer()
      Button(action: clear) {
        Text(Copy.Controls.clearFilters)
          .font(.footnote)
          // A 44pt-tall target (HIG minimum), tappable across its whole height, with the
          // text centred in it; a little extra width so it is not only as wide as the word.
          .padding(.horizontal, 8)
          .frame(minHeight: 44)
          .contentShape(Rectangle())
      }
      .padding(.trailing, -8)
    }
    .padding(.horizontal)
    .padding(.vertical, 4)
    // Opaque enough that rows scrolling under the pinned header do not show through.
    .background(.bar)
  }
}

/// `Clear filters` under a "nothing found" message.
struct ClearFiltersCapsule: View {
  let clear: () -> Void

  var body: some View {
    Button(action: clear) {
      Text(Copy.Controls.clearFilters)
        .font(.body.weight(.semibold))
        .foregroundStyle(Palette.ink)
        .padding(.horizontal, 20)
        .padding(.vertical, 8)
        .frame(minHeight: 44)
        .background(Palette.field, in: Capsule())
        .contentShape(Capsule())
    }
    .buttonStyle(.plain)
    .padding(.top, MessageStyle.gap)
  }
}

/// Shown where the recipes would be when the filters leave none (REC-025).
struct NoMatchingRecipesView: View {
  var announce: (String) -> Void = { AccessibilityNotification.Announcement($0).post() }
  let clear: () -> Void

  var body: some View {
    VStack(spacing: MessageStyle.spacing) {
      MessageDrawing(.noMatches).padding(.bottom, MessageStyle.gap)
      Text(Copy.Filters.noMatchesHeading)
        .messageHeading()
        .accessibilityAddTraits(.isHeader)
      Text(Copy.Filters.noMatchesBody).messageBody()
      ClearFiltersCapsule(clear: clear)
    }
    .multilineTextAlignment(.center)
    .frame(maxWidth: .infinity)
    .padding(.vertical, 32)
    .onAppear { announce(Copy.Filters.noMatchesAnnouncement) }
  }
}
