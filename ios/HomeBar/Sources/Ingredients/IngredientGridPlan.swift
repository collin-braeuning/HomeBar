import CoreGraphics

/// The layout decision, separated from the geometry that feeds it so it can be asserted
/// (PAN-038 to PAN-043). Given the width and the reported folds, how many columns and where.
struct IngredientGridPlan: Equatable {
  /// One fixed-width column run per side of a fold; a single entry when there is no fold.
  struct Fold: Equatable {
    var minX: CGFloat
    var maxX: CGFloat
  }

  /// The narrowest side of a fold that holds a column (PAN-040).
  static let minimumSideWidth: CGFloat = 240
  /// The narrowest width that holds two columns (PAN-065).
  static let twoColumnWidth: CGFloat = 296
  /// What each column past the second needs, without its spacing (PAN-065).
  static let columnWidth: CGFloat = 240
  static let spacing = IngredientTileStyle.gridGap

  /// `make` gives `nil` when no fold applies: the view then has `columnCount` across the full width.
  var leftColumns: Int
  var rightColumns: Int
  var leftWidth: CGFloat
  var rightWidth: CGFloat
  var gutter: CGFloat

  /// One concrete grid column: its width, and the spacing between it and the next column.
  struct Column: Equatable {
    var width: CGFloat
    var spacingAfter: CGFloat
  }

  /// The columns to hand the grid, left run, gutter, right run. Spacing falls only *within* a
  /// run, never beside the gutter, so the widths plus the spacings sum to exactly `leftWidth +
  /// gutter + rightWidth` — the content width (PAN-039). A side
  /// with no columns is not dropped: its width is folded into the gutter column so the gutter
  /// stays over the hinge instead of sliding to the edge.
  var columns: [Column] {
    func run(_ side: CGFloat, _ count: Int) -> [Column] {
      guard count > 0 else { return [] }
      let width = (side - CGFloat(count - 1) * Self.spacing) / CGFloat(count)
      return (0..<count).map { Column(width: width, spacingAfter: $0 == count - 1 ? 0 : Self.spacing) }
    }
    let gutterColumn = Column(
      width: gutter + (leftColumns == 0 ? leftWidth : 0) + (rightColumns == 0 ? rightWidth : 0),
      spacingAfter: 0
    )
    return run(leftWidth, leftColumns) + [gutterColumn] + run(rightWidth, rightColumns)
  }

  /// The split comes from the reported `frame`, never from the middle of the window. `width` is
  /// the content's, and `inset` how far the content starts from the frame's origin.
  static func make(
    width: CGFloat,
    folds: [(frame: CGRect, isActive: Bool)],
    inset: CGFloat = 0,
    accessibilitySize: Bool = false
  ) -> IngredientGridPlan? {
    guard let fold = HingeBoundary.first(in: folds, contentWidth: width, inset: inset) else { return nil }
    let minX = max(0, fold.minX)
    let maxX = min(width, fold.maxX)
    let left = minX
    let right = width - maxX
    return IngredientGridPlan(
      leftColumns: sideColumns(in: left, accessibilitySize: accessibilitySize),
      rightColumns: sideColumns(in: right, accessibilitySize: accessibilitySize),
      leftWidth: left, rightWidth: right, gutter: maxX - minX
    )
  }

  /// PAN-065: the columns across `width`, never under one. An accessibility text size halves them.
  static func columnCount(in width: CGFloat, accessibilitySize: Bool) -> Int {
    guard width >= twoColumnWidth else { return 1 }
    let count = max(2, Int(((width + spacing) / (columnWidth + spacing)).rounded(.down)))
    return accessibilitySize ? max(1, count / 2) : count
  }

  /// PAN-040: PAN-065 for one side of a fold, except that a narrow side has no column.
  static func sideColumns(in width: CGFloat, accessibilitySize: Bool) -> Int {
    width < minimumSideWidth ? 0 : columnCount(in: width, accessibilitySize: accessibilitySize)
  }
}
