import SwiftUI

/// What is drawn with an ingredient's own color: the picture on the color's shape, and the shape's
/// edge (PAN-076). Colors are `0xRRGGBB`. The tile and the suggestion take the color's shades
/// (`Shades`).
struct IngredientIconColors: Equatable, Sendable {
  let picture: UInt32
  let edge: UInt32

  private static let nearBlack: UInt32 = 0x17171B
  private static let white: UInt32 = 0xFFFFFF
  /// How much of the picture's color the edge takes.
  private static let edgeMix = 0.3

  init(_ color: UInt32) {
    let under = Self.luminance(color)
    let onBlack = (under + 0.05) / (Self.luminance(Self.nearBlack) + 0.05)
    let onWhite = 1.05 / (under + 0.05)
    let picture = onBlack >= onWhite ? Self.nearBlack : Self.white
    self.picture = picture
    edge = [16, 8, 0].reduce(0) { packed, shift in
      let own = Double(color >> shift & 0xFF)
      let other = Double(picture >> shift & 0xFF)
      return packed << 8 | UInt32((own + Self.edgeMix * (other - own)).rounded())
    }
  }

  /// WCAG's relative luminance.
  private static func luminance(_ color: UInt32) -> Double {
    func linear(_ shift: UInt32) -> Double {
      let value = Double(color >> shift & 0xFF) / 255
      return value <= 0.04045 ? value / 12.92 : pow((value + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
  }

  /// The picture where it has no shape behind it: near-black in light and the color's `strong`
  /// shade in dark (REC-076).
  static func bare(_ color: UInt32) -> Color {
    Color(light: nearBlack, dark: Shades.of(color).dark.strong)
  }
}
