import Dependencies
import Foundation

/// The shades a drink is drawn in, worked out from its one color (CAT-066 to CAT-068 in
/// specs/areas/catalog-format.md). Colors are `0xRRGGBB`. Android works them out the same way, and
/// both match `shade-cases.json`.
struct Shades: Equatable, Sendable {
  /// The shades with a value for light and one for dark.
  struct Appearance: Equatable, Sendable {
    let card: UInt32
    let header: UInt32
    let text: UInt32
    let quietText: UInt32
    let strong: UInt32
    let ownedRow: UInt32
  }

  let light: Appearance
  let dark: Appearance
  /// The same in both appearances.
  let ice: UInt32
  let stem: UInt32

  private static let kept = LockIsolated<[UInt32: Shades]>([:])

  /// Worked out the first time a color is asked for, and kept.
  static func of(_ color: UInt32) -> Shades {
    kept.withValue { kept in
      if let shades = kept[color] { return shades }
      let shades = Shades(working: color)
      kept[color] = shades
      return shades
    }
  }

  private init(working color: UInt32) {
    let own = Lab(color)
    func shade(_ lightness: Double, _ limit: Double) -> UInt32 {
      own.color(lightness: lightness, chromaLimit: limit)
    }
    light = Appearance(
      card: shade(96, 12), header: shade(88, 35), text: shade(9, 20), quietText: shade(30, 25),
      strong: shade(39, 60), ownedRow: shade(92, 20)
    )
    dark = Appearance(
      card: shade(9, 12), header: shade(26, 35), text: shade(93, 12), quietText: shade(80, 18),
      strong: shade(76, 60), ownedRow: shade(20, 22)
    )
    ice = shade(own.lightness + 0.45 * (100 - own.lightness), 45)
    stem = shade(67, 35)
  }
}

extension Look {
  var shades: Shades { Shades.of(color) }
}

/// A color in CIELAB (D65), by lightness, chroma and hue.
private struct Lab {
  let lightness: Double
  let chroma: Double
  let hue: Double

  private static let white = (x: 0.95047, y: 1.0, z: 1.08883)
  private static let epsilon = 216.0 / 24389.0
  private static let kappa = 24389.0 / 27.0
  /// How far outside 0 to 1 a linear channel may be and still be in sRGB.
  private static let tolerance = 0.0001

  init(_ color: UInt32) {
    func linear(_ shift: UInt32) -> Double {
      let value = Double((color >> shift) & 0xFF) / 255
      return value <= 0.04045 ? value / 12.92 : pow((value + 0.055) / 1.055, 2.4)
    }
    func curve(_ value: Double) -> Double {
      value > Self.epsilon ? pow(value, 1.0 / 3.0) : (Self.kappa * value + 16) / 116
    }
    let red = linear(16)
    let green = linear(8)
    let blue = linear(0)
    let fromX = curve((0.4124564 * red + 0.3575761 * green + 0.1804375 * blue) / Self.white.x)
    let fromY = curve((0.2126729 * red + 0.7151522 * green + 0.0721750 * blue) / Self.white.y)
    let fromZ = curve((0.0193339 * red + 0.1191920 * green + 0.9503041 * blue) / Self.white.z)
    lightness = 116 * fromY - 16
    let redGreen = 500 * (fromX - fromY)
    let yellowBlue = 200 * (fromY - fromZ)
    chroma = (redGreen * redGreen + yellowBlue * yellowBlue).squareRoot()
    hue = atan2(yellowBlue, redGreen)
  }

  /// This hue at another lightness, with no more chroma than the limit and no more than sRGB holds.
  func color(lightness: Double, chromaLimit: Double) -> UInt32 {
    let start = min(chroma, chromaLimit)
    var channels = [0.0, 0.0, 0.0]
    // Down in steps of 1% of the starting chroma, to none.
    for step in 0...100 {
      channels = linearChannels(lightness: lightness, chroma: start * Double(100 - step) / 100)
      if channels.allSatisfy({ $0 >= -Self.tolerance && $0 <= 1 + Self.tolerance }) { break }
    }
    return channels.reduce(0) { packed, channel in
      let value = min(1, max(0, channel))
      let encoded = value <= 0.0031308 ? 12.92 * value : 1.055 * pow(value, 1 / 2.4) - 0.055
      // Halves up.
      return packed << 8 | UInt32((encoded * 255 + 0.5).rounded(.down))
    }
  }

  private func linearChannels(lightness: Double, chroma: Double) -> [Double] {
    let fromY = (lightness + 16) / 116
    let fromX = fromY + chroma * cos(hue) / 500
    let fromZ = fromY - chroma * sin(hue) / 200
    func inverse(_ value: Double) -> Double {
      let cubed = value * value * value
      return cubed > Self.epsilon ? cubed : (116 * value - 16) / Self.kappa
    }
    let ratioY = lightness > Self.kappa * Self.epsilon ? fromY * fromY * fromY : lightness / Self.kappa
    let across = inverse(fromX) * Self.white.x
    let height = ratioY * Self.white.y
    let deep = inverse(fromZ) * Self.white.z
    return [
      3.2404542 * across - 1.5371385 * height - 0.4985314 * deep,
      -0.9692660 * across + 1.8760108 * height + 0.0415560 * deep,
      0.0556434 * across - 0.2040259 * height + 1.0572252 * deep
    ]
  }
}
