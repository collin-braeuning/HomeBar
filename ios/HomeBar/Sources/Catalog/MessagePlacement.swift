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
    // Only an active, vertical crease that crosses the content is a boundary (SHL-023).
    let fold = folds.lazy
      .filter { $0.isActive && $0.frame.height >= $0.frame.width }
      .map(\.frame)
      .first { $0.maxX > 0 && $0.minX < contentWidth }
    guard let fold else { return MessagePlacement(offset: 0, width: contentWidth) }
    // No minimum: a narrow side still beats content under the hinge.
    let leading = fold.minX
    let trailing = contentWidth - fold.maxX
    return leading >= trailing
      ? MessagePlacement(offset: 0, width: leading)
      : MessagePlacement(offset: fold.maxX, width: trailing)
  }
}
