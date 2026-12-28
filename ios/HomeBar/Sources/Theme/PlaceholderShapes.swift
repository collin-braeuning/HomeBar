import SwiftUI
import UIKit

// What stands for a picture or a line of text while a list loads (021 design.md, Placeholder).
// Still, with no shimmer, and nothing for assistive technology: the list that holds them is the one
// element (SHL-030).

/// A bar for one line of `font`. It takes the height that line will take, at any text size, and is
/// as tall in it as the font's size (PAN-074).
struct PlaceholderBar: View {
  let font: Font
  /// The text style `font` is built on, which gives its size.
  let style: UIFont.TextStyle
  /// Less where there is less room.
  let width: CGFloat

  @Environment(\.dynamicTypeSize) private var dynamicTypeSize

  var body: some View {
    let traits = UITraitCollection(
      preferredContentSizeCategory: UIContentSizeCategory(dynamicTypeSize)
    )
    let height = UIFont.preferredFont(forTextStyle: style, compatibleWith: traits).pointSize
    Text(verbatim: " ")
      .font(font)
      .hidden()
      .frame(maxWidth: width)
      .overlay { Capsule().fill(Palette.placeholder).frame(height: height) }
  }
}

extension View {
  /// For a list of placeholders: it runs under the bars at the bottom as a list does, and is one
  /// element the size of the list, with the screen's loading label. The label is on a layer over
  /// it, since an element made of the shapes is only as large as they reach.
  ///
  /// Not a scroll view: a screen whose first content is one opens with its search field away, and
  /// the loaded list would inherit that.
  func loadingPlaceholders(label: String) -> some View {
    accessibilityHidden(true)
      .overlay {
        Color.clear
          .accessibilityElement()
          .accessibilityLabel(label)
      }
      .ignoresSafeArea(edges: .bottom)
  }
}
