import SwiftUI

/// The ingredient tile's type, sizes, corners and spacing, at the default text size. A wrapped
/// name or larger text makes it taller than `minHeight`.
enum IngredientTileStyle {
  static let nameFont = Font.callout.weight(.semibold)
  static let categoryFont = Font.footnote.weight(.medium)

  /// Between tiles, across and down.
  static let gridGap: CGFloat = 8
  /// Between the grid and each side of the screen.
  static let screenEdge: CGFloat = 16

  static let minHeight: CGFloat = 94
  static let corner: CGFloat = 20
  static let insets = EdgeInsets(top: 10, leading: 12, bottom: 10, trailing: 10)
  /// The least room between the icon and the name at an accessibility text size. Below those, the
  /// text's own line spacing is enough, and any more makes the tile taller than `minHeight`.
  static let largeTextGap: CGFloat = 8

  /// The square behind the icon, and the mark, grow with the text up to a largest size.
  static let iconSide: CGFloat = 34
  static let largestIconSide: CGFloat = 56
  static let markSide: CGFloat = 24
  static let largestMarkSide: CGFloat = 38
  /// The square's corner and the picture on it, as parts of its side.
  static let iconCornerRatio: CGFloat = 10.0 / 34
  static let pictureRatio: CGFloat = 20.0 / 34
  /// The square's edge, drawn inside it at every size (PAN-076).
  static let iconEdge: CGFloat = 1.5
}
