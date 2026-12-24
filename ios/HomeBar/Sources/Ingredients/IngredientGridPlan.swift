import CoreGraphics

/// The layout decision, separated from the geometry that feeds it so it can be asserted
/// (contracts/layout.md). Given the width and the reported folds, how many columns and where.
struct IngredientGridPlan: Equatable {
  /// One fixed-width column run per side of a fold; a single entry when there is no fold.
  struct Fold: Equatable {
    var minX: CGFloat
    var maxX: CGFloat
  }

  static let minimumColumnWidth: CGFloat = 280
  static let spacing: CGFloat = 12

  /// `nil` when no fold applies: the view uses an adaptive grid across the full width.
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
  /// gutter + rightWidth` — the content width (contracts/layout.md, "The fold decision"). A side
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

  /// A fold is honoured only when active and it actually crosses the content, and only a
  /// vertical crease (taller than wide) splits columns. The split comes from the reported
  /// `frame`, never from the middle of the window.
  static func make(
    width: CGFloat, folds: [(frame: CGRect, isActive: Bool)]
  ) -> IngredientGridPlan? {
    let applicable = folds.filter {
      $0.isActive && $0.frame.height >= $0.frame.width && $0.frame.maxX > 0
        && $0.frame.minX < width
    }
    guard let fold = applicable.first else { return nil }
    let minX = max(0, fold.frame.minX)
    let maxX = min(width, fold.frame.maxX)
    let left = minX
    let right = width - maxX
    return IngredientGridPlan(
      leftColumns: foldSideColumns(in: left), rightColumns: foldSideColumns(in: right),
      leftWidth: left, rightWidth: right, gutter: maxX - minX
    )
  }

  /// The fold path's rule: a side narrower than one cell legitimately yields zero columns.
  static func foldSideColumns(in width: CGFloat) -> Int {
    max(0, rawColumns(in: width))
  }

  /// The ordinary adaptive grid's rule (contracts/layout.md): never fewer than one column,
  /// even in a window narrower than one cell.
  static func adaptiveColumns(in width: CGFloat) -> Int {
    max(1, rawColumns(in: width))
  }

  private static func rawColumns(in width: CGFloat) -> Int {
    Int(((width + spacing) / (minimumColumnWidth + spacing)).rounded(.down))
  }
}
