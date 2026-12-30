import SwiftUI

/// The glass's color, the one color of a drawing that is neither the drink's nor in `drawings.json`
/// (DRW-004).
enum DrawingColors {
  /// The glass is white. In dark it is the opaque mix of white at 46% over the drink's dark header
  /// shade, so a garnish behind the glass doesn't show through it (021 O27).
  static func glass(darkHeader: UInt32) -> Color {
    Color(light: 0xFFFFFF, dark: darkGlass(over: darkHeader))
  }

  /// White at 46% over `header`, each channel rounded to the nearest whole value.
  static func darkGlass(over header: UInt32) -> UInt32 {
    [16, 8, 0].reduce(0) { mixed, shift in
      let channel = Double(header >> shift & 0xFF)
      return mixed | UInt32((channel + 0.46 * (255 - channel)).rounded()) << shift
    }
  }
}
