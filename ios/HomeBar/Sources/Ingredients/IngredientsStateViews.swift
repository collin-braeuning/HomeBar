import SwiftUI

/// Copy is the Copy section of specs/areas/pantry.md, verbatim.
struct IngredientsEmptyView: View {
  var body: some View {
    CenteredMessage {
      // One element inside the scroll view, so that it is on the same side of a hinge as its text.
      VStack(spacing: MessageStyle.spacing) {
        MessageDrawing(.noIngredients).padding(.bottom, MessageStyle.gap)
        Text(Copy.EmptyCatalog.heading).messageHeading()
        Text(Copy.EmptyCatalog.body).messageBody()
      }
      .accessibilityElement(children: .combine)
      .accessibilityLabel(Copy.EmptyCatalog.announcement)
    }
    .announces(Copy.EmptyCatalog.announcement, .polite)
  }
}

struct IngredientsErrorView: View {
  var body: some View {
    CenteredMessage {
      // One element inside the scroll view, so that it is on the same side of a hinge as its text.
      VStack(spacing: MessageStyle.spacing) {
        MessageDrawing(.unreadable).padding(.bottom, MessageStyle.gap)
        Text(Copy.Unreadable.heading).messageHeading()
        Text(Copy.Unreadable.body).messageBody()
      }
      .accessibilityElement(children: .combine)
      .accessibilityLabel(Copy.Unreadable.announcement)
      .accessibilityAddTraits(.isStaticText)
    }
    .announces(Copy.Unreadable.announcement, .assertive)
  }
}

#Preview("Empty") { IngredientsEmptyView() }
#Preview("Error") { IngredientsErrorView() }

/// Nothing visible because of the filters (PAN-016, PAN-017): either the person owns nothing and asked for
/// owned ingredients, or nothing matched. Two messages, never collapsed into each other or into
/// the empty catalog.
struct IngredientsNothingVisibleView<Header: View>: View {
  let emptiness: IngredientsFeature.State.Emptiness
  @ViewBuilder let header: Header
  let clear: () -> Void

  var body: some View {
    let copy = Copy.nothingVisible(emptiness)
    CenteredMessage {
      header
    } content: {
      MessageDrawing(emptiness == .barIsEmpty ? .emptyBar : .noMatches)
        .padding(.bottom, MessageStyle.gap)
      Text(copy.heading).messageHeading()
      Text(copy.body).messageBody()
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
    .accessibilityElement(children: .contain)
    .accessibilityLabel(copy.announcement)
    .announces(copy.announcement, .polite)
  }
}
