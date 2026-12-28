import SwiftUI

/// Same scrolling centred message as the catalog's states, for the same reason (PAN-019). An optional
/// header sits at the top of the scroll content, inside the scroll view, never beside it: a view
/// beside the scroll view changes the safe area the navigation bar's large title tracks.
private struct CenteredMessage<Header: View, Content: View>: View {
  private let header: Header
  private let content: Content
  @State private var headerHeight: CGFloat = 0

  init(@ViewBuilder header: () -> Header, @ViewBuilder content: () -> Content) {
    self.header = header()
    self.content = content()
  }

  var body: some View {
    GeometryReader { proxy in
      ScrollView {
        VStack(spacing: 0) {
          header
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { headerHeight = $0 }
          VStack(spacing: 12) {
            content
          }
          .multilineTextAlignment(.center)
          .padding()
          // The message stays centred in what the header leaves, so the screen does not scroll
          // by the header's height. The header's height does not depend on this frame.
          .frame(maxWidth: .infinity, minHeight: max(0, proxy.size.height - headerHeight))
        }
      }
    }
  }
}

extension CenteredMessage where Header == EmptyView {
  init(@ViewBuilder content: () -> Content) {
    self.init(header: { EmptyView() }, content: content)
  }
}

/// Copy is the Copy section of specs/areas/pantry.md, verbatim.
struct IngredientsEmptyView: View {
  var body: some View {
    CenteredMessage {
      Image(systemName: "list.bullet")
        .font(.largeTitle)
        .foregroundStyle(Palette.quietInk)
        .accessibilityHidden(true)
      Text(Copy.EmptyCatalog.heading)
        .font(.title2.weight(.semibold))
      Text(Copy.EmptyCatalog.body)
        .font(.body)
        .foregroundStyle(Palette.quietInk)
    }
    .accessibilityElement(children: .combine)
    .accessibilityLabel(Copy.EmptyCatalog.announcement)
    .announces(Copy.EmptyCatalog.announcement, .polite)
  }
}

struct IngredientsErrorView: View {
  var body: some View {
    CenteredMessage {
      Image(systemName: "exclamationmark.triangle")
        .font(.largeTitle)
        .foregroundStyle(Palette.warningMark)
        .accessibilityHidden(true)
      Text(Copy.Unreadable.heading)
        .font(.title2.weight(.semibold))
      Text(Copy.Unreadable.body)
        .font(.body)
        .foregroundStyle(Palette.quietInk)
    }
    .accessibilityElement(children: .combine)
    .accessibilityLabel(Copy.Unreadable.announcement)
    .accessibilityAddTraits(.isStaticText)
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
      Image(systemName: emptiness == .barIsEmpty ? "wineglass" : "magnifyingglass")
        .font(.largeTitle).foregroundStyle(Palette.quietInk)
        .accessibilityHidden(true)
      Text(copy.heading).font(.title2.weight(.semibold))
      Text(copy.body).font(.body).foregroundStyle(Palette.quietInk)
      Button(Copy.Controls.clearFilters, action: clear).buttonStyle(.bordered)
    }
    .accessibilityElement(children: .contain)
    .accessibilityLabel(copy.announcement)
    .announces(copy.announcement, .polite)
  }
}
