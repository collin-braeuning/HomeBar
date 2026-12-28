import SwiftUI

extension MessagePlacement {
  /// The placement in the area `proxy` measures. `regions` stands in for the reported ones.
  fileprivate static func make(
    in proxy: GeometryProxy, regions: [(frame: CGRect, isActive: Bool)]?
  ) -> Self {
    make(contentWidth: proxy.size.width, folds: regions ?? proxy.hingeRegions)
  }
}

extension EnvironmentValues {
  /// Held in the environment so that a test can give a message a hinge. `nil` asks the window.
  @Entry var messageHingeRegions: [(frame: CGRect, isActive: Bool)]?
}

/// A centred message that scrolls once it stops fitting.
///
/// At the largest accessibility text sizes, or in a short landscape window, the drawing and the
/// wrapped body outgrow the viewport. A centred `VStack` alone would clip whatever overflows
/// with no way to reach it, so these states would be the only screens in the app that fail
/// SHL-032. `CatalogListView` and `RecipeDetailView` already scroll, as does Android's
/// `StateMessage`. At a hinge the whole message is on one side of it (REC-067, PAN-073).
///
/// An optional header sits at the top of the scroll content, inside the scroll view, never beside
/// it: a view beside the scroll view changes the safe area the navigation bar's large title tracks.
struct CenteredMessage<Header: View, Content: View>: View {
  private let header: Header
  private let content: Content
  @State private var headerHeight: CGFloat = 0
  @Environment(\.messageHingeRegions) private var regions

  init(@ViewBuilder header: () -> Header, @ViewBuilder content: () -> Content) {
    self.header = header()
    self.content = content()
  }

  var body: some View {
    GeometryReader { proxy in
      let placement = MessagePlacement.make(in: proxy, regions: regions)
      ScrollView {
        VStack(spacing: 0) {
          header
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { headerHeight = $0 }
          VStack(spacing: MessageStyle.spacing) {
            content
          }
          .multilineTextAlignment(.center)
          .padding()
          // minHeight, not a fixed height: the content centres for as long as it fits in what
          // the header leaves, and grows past it when it does not, which is what makes the
          // ScrollView engage rather than clip.
          .frame(maxWidth: .infinity, minHeight: max(0, proxy.size.height - headerHeight))
        }
        .frame(width: placement.width)
        .padding(.leading, placement.offset)
        .frame(maxWidth: .infinity, alignment: .leading)
      }
    }
  }
}

extension CenteredMessage where Header == EmptyView {
  init(@ViewBuilder content: () -> Content) {
    self.init(header: { EmptyView() }, content: content)
  }
}

/// The spacing and type every message shares, from `design/states` of feature 021.
enum MessageStyle {
  /// Between the heading and the body.
  static let spacing: CGFloat = 6
  /// Added below the drawing and above the button, to make 20.
  static let gap: CGFloat = 14
  static let bodyWidth: CGFloat = 300
}

extension Text {
  func messageHeading() -> some View {
    font(.title2.weight(.bold)).foregroundStyle(Palette.ink)
  }

  func messageBody() -> some View {
    font(.body).foregroundStyle(Palette.quietInk).frame(maxWidth: MessageStyle.bodyWidth)
  }
}
