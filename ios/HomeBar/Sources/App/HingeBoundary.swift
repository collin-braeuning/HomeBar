import SwiftUI

/// Which reported region, if any, is a hinge the layout has to respect. A pure function of the
/// reported geometry, shared by every layout that avoids a hinge.
enum HingeBoundary {
  /// The first region that is a boundary (SHL-023): active, a vertical crease (at least as tall as
  /// wide) and crossing the content.
  ///
  /// - Parameters:
  ///   - folds: the reported regions.
  ///   - contentWidth: the width of the content the region has to cross.
  ///   - inset: how far the content starts in from the edge `folds` are measured from. The frame
  ///     returned is in the content's coordinates.
  static func first(
    in folds: [(frame: CGRect, isActive: Bool)], contentWidth: CGFloat, inset: CGFloat = 0
  ) -> CGRect? {
    folds.lazy
      .filter { $0.isActive && $0.frame.height >= $0.frame.width }
      .map { $0.frame.offsetBy(dx: -inset, dy: 0) }
      .first { $0.maxX > 0 && $0.minX < contentWidth }
  }
}

extension GeometryProxy {
  /// Hinge divisions, then hardware occlusions (SHL-024). One that is not a vertical crease splits
  /// nothing and is kept clear by the safe area.
  var hingeRegions: [(frame: CGRect, isActive: Bool)] {
    (reservedRegions(kind: .division) + reservedRegions(kind: .occlusion))
      .map { (frame: $0.frame, isActive: $0.isActive) }
  }
}
