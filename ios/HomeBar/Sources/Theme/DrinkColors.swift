import SwiftUI

extension Shades {
  /// One of the shades as a color with its light and dark values (CAT-066).
  func color(_ shade: KeyPath<Appearance, UInt32>) -> Color {
    Color(light: light[keyPath: shade], dark: dark[keyPath: shade])
  }
}
