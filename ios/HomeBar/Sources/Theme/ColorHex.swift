import SwiftUI
import UIKit

extension Color {
  /// A color that is the same in both appearances, from `0xRRGGBB`.
  init(hex: UInt32) {
    self.init(uiColor: UIColor(hex: hex))
  }

  /// A color with a value for each appearance, each as `0xRRGGBB`.
  init(light: UInt32, dark: UInt32) {
    self.init(
      uiColor: UIColor { $0.userInterfaceStyle == .dark ? UIColor(hex: dark) : UIColor(hex: light) }
    )
  }
}

extension UIColor {
  /// An opaque color from `0xRRGGBB`.
  convenience init(hex: UInt32) {
    self.init(
      red: CGFloat(hex >> 16 & 0xFF) / 255, green: CGFloat(hex >> 8 & 0xFF) / 255,
      blue: CGFloat(hex & 0xFF) / 255, alpha: 1
    )
  }
}
