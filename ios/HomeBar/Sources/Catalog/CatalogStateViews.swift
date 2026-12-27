import SwiftUI

extension MessagePlacement {
  /// The placement in the area `proxy` measures, reading the regions the recipe screen reads: a
  /// hinge division and a hardware occlusion.
  fileprivate static func make(in proxy: GeometryProxy) -> Self {
    let folds = (proxy.reservedRegions(kind: .division) + proxy.reservedRegions(kind: .occlusion))
      .map { (frame: $0.frame, isActive: $0.isActive) }
    return make(contentWidth: proxy.size.width, folds: folds)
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
          .foregroundStyle(.secondary)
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
        .foregroundStyle(.secondary)
        .accessibilityHidden(true)
      Text("No recipes yet")
        .font(.title2.weight(.semibold))
      Text("The catalog is empty. Recipes will appear here once some are added.")
        .font(.body)
        .foregroundStyle(.secondary)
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
        .foregroundStyle(.orange)
        .accessibilityHidden(true)
      Text("Couldn't load recipes")
        .font(.title2.weight(.semibold))
      Text("Something went wrong reading the recipe catalog. Try closing and reopening the app.")
        .font(.body)
        .foregroundStyle(.secondary)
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
