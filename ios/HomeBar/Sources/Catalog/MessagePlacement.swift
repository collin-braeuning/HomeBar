import CoreGraphics

/// Where a full-screen recipe message goes: the whole content, or one side of a hinge (REC-067 in
/// specs/areas/recipes.md). A pure function of the reported geometry, so the shared fixture can
/// assert it.
struct MessagePlacement: Equatable {
  /// From the content's leading edge.
  var offset: CGFloat
  var width: CGFloat

  /// - Parameters:
  ///   - contentWidth: the width the message is given.
  ///   - folds: the reported regions, in the content's coordinates.
  static func make(
    contentWidth: CGFloat, folds: [(frame: CGRect, isActive: Bool)]
  ) -> Self {
    guard let fold = HingeBoundary.first(in: folds, contentWidth: contentWidth) else {
      return MessagePlacement(offset: 0, width: contentWidth)
    }
    // No minimum: a narrow side still beats content under the hinge.
    // A fold can cover an edge of the content, or all of it, and no side is narrower than nothing.
    let leading = max(0, fold.minX)
    let trailing = max(0, contentWidth - fold.maxX)
    return leading >= trailing
      ? MessagePlacement(offset: 0, width: leading)
      : MessagePlacement(offset: fold.maxX, width: trailing)
  }
}
