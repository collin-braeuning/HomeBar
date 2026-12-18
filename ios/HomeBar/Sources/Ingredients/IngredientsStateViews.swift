import SwiftUI

/// Same scrolling centred message as the catalog's states, for the same FR-014 reason.
private struct CenteredMessage<Content: View>: View {
  private let content: Content

  init(@ViewBuilder content: () -> Content) {
    self.content = content()
  }

  var body: some View {
    GeometryReader { proxy in
      ScrollView {
        VStack(spacing: 12) {
          content
        }
        .multilineTextAlignment(.center)
        .padding()
        .frame(maxWidth: .infinity, minHeight: proxy.size.height)
      }
    }
  }
}

/// Copy is `specs/002-ingredient-pantry/contracts/copy.md`, verbatim.
struct IngredientsEmptyView: View {
  var body: some View {
    CenteredMessage {
      Image(systemName: "list.bullet")
        .font(.largeTitle)
        .foregroundStyle(.secondary)
        .accessibilityHidden(true)
      Text(Copy.EmptyCatalog.heading)
        .font(.title2.weight(.semibold))
      Text(Copy.EmptyCatalog.body)
        .font(.body)
        .foregroundStyle(.secondary)
    }
    .accessibilityElement(children: .combine)
    .accessibilityLabel(Copy.EmptyCatalog.announcement)
  }
}

struct IngredientsErrorView: View {
  var body: some View {
    CenteredMessage {
      Image(systemName: "exclamationmark.triangle")
        .font(.largeTitle)
        .foregroundStyle(.orange)
        .accessibilityHidden(true)
      Text(Copy.Unreadable.heading)
        .font(.title2.weight(.semibold))
      Text(Copy.Unreadable.body)
        .font(.body)
        .foregroundStyle(.secondary)
    }
    .accessibilityElement(children: .combine)
    .accessibilityLabel(Copy.Unreadable.announcement)
    .accessibilityAddTraits(.isStaticText)
  }
}

#Preview("Empty") { IngredientsEmptyView() }
#Preview("Error") { IngredientsErrorView() }

/// Nothing visible because of the filters (FR-010): either the person owns nothing and asked for
/// owned ingredients, or nothing matched. Two messages, never collapsed into each other or into
/// the empty catalog.
struct IngredientsNothingVisibleView: View {
  let emptiness: IngredientsFeature.State.Emptiness
  let clear: () -> Void

  var body: some View {
    CenteredMessage {
      switch emptiness {
      case .barIsEmpty:
        Image(systemName: "wineglass").font(.largeTitle).foregroundStyle(.secondary)
          .accessibilityHidden(true)
        Text(Copy.EmptyPantry.heading).font(.title2.weight(.semibold))
        Text(Copy.EmptyPantry.body).font(.body).foregroundStyle(.secondary)
      case .noMatches:
        Image(systemName: "magnifyingglass").font(.largeTitle).foregroundStyle(.secondary)
          .accessibilityHidden(true)
        Text(Copy.NoMatches.heading).font(.title2.weight(.semibold))
        Text(Copy.NoMatches.body).font(.body).foregroundStyle(.secondary)
      }
      Button(Copy.Controls.clearFilters, action: clear).buttonStyle(.bordered)
    }
    .accessibilityElement(children: .contain)
    .accessibilityLabel(
      emptiness == .barIsEmpty ? Copy.EmptyPantry.announcement : Copy.NoMatches.announcement)
  }
}
