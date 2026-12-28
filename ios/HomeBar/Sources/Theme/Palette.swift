import SwiftUI
import UIKit

/// The app's own colors, each with a light and a dark value (SHL-055). Color beyond black, white
/// and grey means a warning. The pairs that carry text or meaning are contrast tested (SHL-056).
enum Palette {
  static let page = color(light: 0xFFFFFF, dark: 0x000000)
  static let panel = color(light: 0xF5F5F8, dark: 0x1C1C1F)
  static let field = color(light: 0xEFEFF2, dark: 0x1C1C1F)
  /// Text, and the fill of a control that is on.
  static let ink = color(light: 0x17171B, dark: 0xF5F5F7)
  /// What sits on `ink`.
  static let onInk = color(light: 0xFFFFFF, dark: 0x15160F)
  static let quietInk = color(light: 0x5B5B63, dark: 0xA8A8B2)
  /// The empty ring of something not owned.
  static let ring = color(light: 0x77777F, dark: 0x92929C)

  static let warningFill = color(light: 0xFFF0EA, dark: 0x2B130C)
  static let warningText = color(light: 0x3A0B00, dark: 0xFFE4DB)
  static let warningMark = color(light: 0xC23A1C, dark: 0xFF9175)

  private static func color(light: UInt32, dark: UInt32) -> Color {
    Color(
      uiColor: UIColor { traits in
        let rgb = traits.userInterfaceStyle == .dark ? dark : light
        return UIColor(
          red: CGFloat((rgb >> 16) & 0xFF) / 255,
          green: CGFloat((rgb >> 8) & 0xFF) / 255,
          blue: CGFloat(rgb & 0xFF) / 255,
          alpha: 1
        )
      }
    )
  }
}
