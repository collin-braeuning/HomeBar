import CoreGraphics

/// Whether recipe detail is one column or two, and where they end
/// (`specs/014-recipe-quantity/contracts/detail-layout.md`). A pure function of the reported
/// geometry, so the shared fixture can assert it.
enum RecipeDetailLayout: Equatable {
  case single
  /// `atHinge`: the gutter is a fold's, not the width rule's, so the text above and below the
  /// columns stays within the leading one too.
  case split(leading: CGFloat, gutter: CGFloat, trailing: CGFloat, atHinge: Bool)

  /// The window size class compact/medium boundary.
  static let breakpoint: CGFloat = 600
  /// Between columns when no hinge separates them.
  static let gap: CGFloat = 24
  /// The least a hinge may leave on a side and still be split at.
  static let minSide = IngredientGridPlan.minimumColumnWidth
  /// On each side of the detail's content.
  static let padding: CGFloat = 16

  /// - Parameters:
  ///   - areaWidth: the width the detail is given, padding included.
  ///   - folds: the reported regions, in the area's coordinates.
  ///   - hasSteps: never changes the widths; a recipe with no steps keeps the leading column and
  ///     the view leaves the trailing one empty (FR-014).
  static func make(
    areaWidth: CGFloat,
    folds: [(frame: CGRect, isActive: Bool)],
    hasSteps: Bool,
    padding: CGFloat = padding
  ) -> Self {
    let contentWidth = areaWidth - 2 * padding
    // Only an active, vertical crease (taller than wide) that crosses the content splits columns.
    let fold = folds.lazy
      .filter { $0.isActive && $0.frame.height >= $0.frame.width }
      .map { $0.frame.offsetBy(dx: -padding, dy: 0) }
      .first { $0.maxX > 0 && $0.minX < contentWidth }
    if let fold, fold.minX >= minSide, contentWidth - fold.maxX >= minSide {
      return .split(
        leading: fold.minX, gutter: fold.width, trailing: contentWidth - fold.maxX, atHinge: true
      )
    }
    guard areaWidth >= breakpoint else { return .single }
    let column = (contentWidth - gap) / 2
    return .split(leading: column, gutter: gap, trailing: column, atHinge: false)
  }
}
