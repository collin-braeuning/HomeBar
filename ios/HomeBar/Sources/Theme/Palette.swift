import SwiftUI

/// The app's own colors, each with a light and a dark value (SHL-055). Color beyond black, white
/// and grey means a warning or an ingredient's category. The pairs that carry text or meaning are
/// contrast tested (SHL-056).
enum Palette {
  static let page = Color(light: 0xFFFFFF, dark: 0x000000)
  static let panel = Color(light: 0xF5F5F8, dark: 0x1C1C1F)
  static let field = Color(light: 0xEFEFF2, dark: 0x1C1C1F)
  /// Text, and the fill of a control that is on.
  static let ink = Color(light: 0x17171B, dark: 0xF5F5F7)
  /// What sits on `ink`.
  static let onInk = Color(light: 0xFFFFFF, dark: 0x15160F)
  static let quietInk = Color(light: 0x5B5B63, dark: 0xA8A8B2)
  /// What a suggestion finishes.
  static let controlInk = Color(light: 0x46464F, dark: 0xC4C4CF)
  /// The category's name on its tile.
  static let categoryText = Color(light: 0x3A3A42, dark: 0xE4E4EA)
  /// The picture on a category's square, dark in both appearances.
  static let categoryIcon = Color(light: 0x17171B, dark: 0x17171B)
  /// The empty ring of something not owned.
  static let ring = Color(light: 0x77777F, dark: 0x92929C)

  /// The shapes that stand for a picture or a line of text while a list loads (REC-087, PAN-013).
  static let placeholder = Color(
    uiColor: UIColor {
      $0.userInterfaceStyle == .dark ? UIColor(white: 1, alpha: 0.15) : UIColor(hex: 0xE6E6EB)
    }
  )

  static let warningFill = Color(light: 0xFFF0EA, dark: 0x2B130C)
  static let warningText = Color(light: 0x3A0B00, dark: 0xFFE4DB)
  static let warningMark = Color(light: 0xC23A1C, dark: 0xFF9175)
}
