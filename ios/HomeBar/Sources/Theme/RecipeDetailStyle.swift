import SwiftUI

/// The recipe screen's header, rows and controls: type, sizes, corners and spacing at the default
/// text size. Larger text makes each of them taller.
enum RecipeDetailStyle {
  // Header
  static let headerTopGap: CGFloat = 8
  static let headerBottomGap: CGFloat = 20
  static let descriptorGap: CGFloat = 10
  static let drawingGap: CGFloat = 12
  /// Kept at the trailing side of a wide header, past its padding (DRW-011).
  static let wideDrawingSideRoom: CGFloat = 8
  /// The least a drawing shrinks to beside a long name, before it moves below the words.
  static let drawingFloor: CGFloat = 80
  /// The recipe pane from which the name and drawing take their wide sizes, as on an iPad.
  static let widePane: CGFloat = 680
  static func drawingWidth(inPane: Bool, wide: Bool) -> CGFloat { wide ? 240 : inPane ? 142 : 150 }
  static let nameSize: CGFloat = 40
  static let wideNameSize: CGFloat = 64
  static let descriptorFont = Font.body.weight(.medium)

  // Match status
  static let pillFont = Font.subheadline.weight(.semibold)
  static let pillHorizontal: CGFloat = 14
  static let pillVertical: CGFloat = 8
  /// Between the words and the status.
  static let statusGap: CGFloat = 8
  static let statusBoxCorner: CGFloat = 22
  static let statusBoxBottomGap: CGFloat = 16

  // Ingredient rows
  static let headingFont = Font.title2.weight(.bold)
  static let headingGap: CGFloat = 10
  static let lineFont = Font.body.weight(.medium)
  static let measureFont = Font.body.weight(.bold)
  /// A line's suggested brand, smaller than the line it sits under (REC-089).
  static let brandFont = Font.footnote
  static let measureGap: CGFloat = 12
  static let rowGap: CGFloat = 4
  static let rowCorner: CGFloat = 14
  static let rowLeading: CGFloat = 14
  static let rowTrailing: CGFloat = 12
  static let rowVertical: CGFloat = 10
  static let rowMinHeight: CGFloat = 42
  static let markFont = Font.title3

  // Steps
  static let stepNumberSide: CGFloat = 26
  static let stepNumberFont = Font.subheadline.weight(.bold)
  static let stepGap: CGFloat = 10
  static let stepSpacing: CGFloat = 12

  // Controls
  static let minTouch: CGFloat = 44
  static let controlsGap: CGFloat = 8
  static let unitInset: CGFloat = 12
  static let unitVertical: CGFloat = 6
  static let unitMinWidth: CGFloat = 60
  /// Between the chosen unit's fill and the edge of the control.
  static let unitFillInset: CGFloat = 2
}
