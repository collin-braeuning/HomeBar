import SwiftUI

/// The drawings' colors that don't come from the drink, the same in light and dark except where
/// there are two (`design/starting-values/drawings.json` in feature 021).
enum DrawingColors {
  /// The glass is white, and white at 46% in dark.
  static let glass = Color(
    uiColor: UIColor { $0.userInterfaceStyle == .dark ? UIColor(white: 1, alpha: 0.46) : .white }
  )

  static let lemon = fixed(0xF2B600)
  static let lemonFlesh = fixed(0xFBE58A)
  static let lime = fixed(0x5DA83A)
  static let limeFlesh = fixed(0xD3EDA6)
  static let orange = fixed(0xFF8A1C)
  static let orangeFlesh = fixed(0xFFD08A)
  static let orangePeel = fixed(0xFF9F1C)
  static let cherry = fixed(0xC2183C)
  static let cherryStem = Color(light: 0x7A2A2A, dark: 0xC46A5C)
  static let pineapple = fixed(0xF4C430)
  static let pineappleStripe = fixed(0xC98F12)
  static let leaf = fixed(0x3F9B57)
  static let berry = fixed(0x8E2456)
  static let berryStick = fixed(0xB8892F)
  static let mint = fixed(0x2F9E5B)
  static let mintLight = fixed(0x4DBB77)
  static let celery = fixed(0x8CC152)
  static let celeryVein = fixed(0xC3E08F)
  static let salt = fixed(0xDCE3EC)
  static let saltShade = fixed(0x8492A6)
  static let sugar = fixed(0xEDBE7E)
  static let sugarGrain = fixed(0xFFF1D2)

  private static func fixed(_ hex: UInt32) -> Color {
    Color(light: hex, dark: hex)
  }
}
