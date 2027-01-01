import CoreGraphics

/// The filter sheet's sides and columns (REC-090 and REC-093, why: 015 research R6 and R7), in content
/// coordinates. Pure, so both apps assert `filter-sheet-cases.json`.
struct FilterSheetLayout: Equatable {
  /// A strip of the sheet's content from `x`, `width` wide.
  struct Side: Equatable {
    // swiftlint:disable:next identifier_name
    var x: CGFloat
    var width: CGFloat
  }

  /// Favorites and Liquors are on `leading`, Ingredients on `trailing`, or all on `leading` alone.
  var leading: Side
  var trailing: Side?
  var liquorColumns: Int
  var ingredientColumns: Int

  /// SHL-027: the narrowest side a hinge may leave.
  static let minimumHingeSide: CGFloat = 280
  static let minimumWidthForTwoSides: CGFloat = 800
  static let sideGap: CGFloat = 24
  static let spacing: CGFloat = 8
  static let minimumLiquorWidth: CGFloat = 84
  static let maximumLiquorColumns = 5

  /// `hinge` is a boundary by SHL-023, in the content's coordinates.
  static func make(width: CGFloat, hinge: CGRect?, accessibilitySize: Bool) -> FilterSheetLayout {
    let sides = sides(width: width, hinge: hinge)
    let leading = sides[0]
    let trailing = sides.count > 1 ? sides[1] : nil
    let fitting = Int(((leading.width + spacing) / (minimumLiquorWidth + spacing)).rounded(.down))
    return FilterSheetLayout(
      leading: leading,
      trailing: trailing,
      liquorColumns: accessibilitySize
        ? IngredientGridPlan.columnCount(in: leading.width, accessibilitySize: true)
        : min(maximumLiquorColumns, max(1, fitting)),
      ingredientColumns: IngredientGridPlan.columnCount(
        in: (trailing ?? leading).width, accessibilitySize: accessibilitySize
      )
    )
  }

  private static func sides(width: CGFloat, hinge: CGRect?) -> [Side] {
    if let hinge, hinge.maxX > 0, hinge.minX < width {
      let left = Side(x: 0, width: hinge.minX)
      let right = Side(x: hinge.maxX, width: width - hinge.maxX)
      if left.width >= minimumHingeSide, right.width >= minimumHingeSide { return [left, right] }
      return [left.width >= right.width ? left : right]
    }
    guard width >= minimumWidthForTwoSides else { return [Side(x: 0, width: width)] }
    let half = (width - sideGap) / 2
    return [Side(x: 0, width: half), Side(x: half + sideGap, width: half)]
  }
}
