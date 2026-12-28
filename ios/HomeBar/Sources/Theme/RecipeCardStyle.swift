import SwiftUI

/// The recipe card, buy suggestion and notice: type, sizes, corners and spacing at the default
/// text size. Larger text makes each of them taller.
enum RecipeCardStyle {
  static let corner: CGFloat = 22
  static let inset: CGFloat = 14
  static let screenEdge: CGFloat = 16
  /// Between the cards, headings and tiles of the list.
  static let listGap: CGFloat = 10
  static let headingFont = Font.title3.weight(.bold)
  static let headingTopGap: CGFloat = 8

  /// The block of the header color behind the drawing, on a phone and beside a recipe.
  static func sideWidth(inPane: Bool) -> CGFloat { inPane ? 70 : 92 }
  /// The drawing's width as a part of the block's.
  static let drawingRatio: CGFloat = 0.816

  static func titleFont(inPane: Bool) -> Font {
    inPane ? .headline.weight(.bold) : .title3.weight(.bold)
  }
  static let descriptorFont = Font.subheadline.weight(.medium)
  static let needsFont = Font.subheadline.weight(.bold)
  static let lineFont = Font.subheadline.weight(.medium)
  static let measureFont = Font.subheadline.weight(.bold)

  static let descriptorGap: CGFloat = 2
  static let needsGap: CGFloat = 5
  static let linesGap: CGFloat = 8

  static let outlineWidth: CGFloat = 3
  /// The heart's distance from the card's trailing and top edges at an accessibility text size,
  /// where it has a row of its own.
  static let largeTextHeartInset: CGFloat = 8
  static let heartTrailing: CGFloat = 1

  /// The narrowest content width that takes three tiles side by side (REC-076).
  static let buyTilesMinWidth: CGFloat = 340
  static let buyCorner: CGFloat = 20
  static let buyGap: CGFloat = 8
  static let buyRowGap: CGFloat = 3
  static let buyTileMinHeight: CGFloat = 102
  static let buyInset: CGFloat = 12
  static let buyIconSide: CGFloat = 32
  static let buyLargeIconSide: CGFloat = 56
  static let buyBareIconSide: CGFloat = 20
  static let buyIconGap: CGFloat = 10
  static let buyNameFont = Font.subheadline.weight(.semibold)
  static let buyNoteFont = Font.caption.weight(.medium)
  static let buyRowNameFont = Font.callout.weight(.semibold)
  static let buyRowNoteFont = Font.footnote.weight(.medium)

  static let noticeCorner: CGFloat = 20
  static let noticeMinHeight: CGFloat = 64
  static let noticeInset: CGFloat = 14
  static let noticeGap: CGFloat = 12
  static let noticeIconSide: CGFloat = 32
  static let noticeFont = Font.subheadline.weight(.medium)
}
