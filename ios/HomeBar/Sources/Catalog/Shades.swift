import Dependencies
import Foundation

/// The shades a drink is drawn in, worked out from its one color (CAT-066 to CAT-068 in
/// specs/areas/catalog-format.md). Colors are `0xRRGGBB`. Android works them out the same way, and
/// both match `shade-cases.json`.
///
/// Each shade has a set lightness, so its contrast is about the same for every drink. That is why the
/// color goes through `Lab`: neither hex nor HSL has a lightness that follows what people see. The
/// reasons in full are beside CAT-066.
struct Shades: Equatable, Sendable {
  /// The shades with a value for light and one for dark.
  struct Appearance: Equatable, Sendable {
    let card: UInt32
    let header: UInt32
    let text: UInt32
    let quietText: UInt32
    let strong: UInt32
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
    // The lightness and chroma limits are HomeBar's design choices (CAT-066).
    func shade(lightness: Double, chromaLimit: Double) -> UInt32 {
      own.color(lightness: lightness, chromaLimit: chromaLimit)
    }
    light = Appearance(
      card: shade(lightness: 96, chromaLimit: 12),
      header: shade(lightness: 88, chromaLimit: 35),
      text: shade(lightness: 9, chromaLimit: 20),
      quietText: shade(lightness: 30, chromaLimit: 25),
      strong: shade(lightness: 39, chromaLimit: 60)
    )
    dark = Appearance(
      card: shade(lightness: 9, chromaLimit: 12),
      header: shade(lightness: 26, chromaLimit: 35),
      text: shade(lightness: 93, chromaLimit: 12),
      quietText: shade(lightness: 80, chromaLimit: 18),
      strong: shade(lightness: 76, chromaLimit: 60)
    )
    // 45% of the way from the color's own lightness to white.
    ice = shade(lightness: own.lightness + 0.45 * (100 - own.lightness), chromaLimit: 45)
    stem = shade(lightness: 67, chromaLimit: 35)
  }
}

extension Look {
  var shades: Shades { Shades.of(color) }
}

/// The same color as a hex value, written in CIELAB (D65) as lightness, chroma and hue. The numbers
/// here are the published sRGB and CIELAB ones, not ours (CAT-067).
private struct Lab {
  /// 0 is black and 100 is white, in steps that look even.
  let lightness: Double
  /// How vivid the color is. 0 is grey.
  let chroma: Double
  /// The angle around the color wheel, in radians.
  let hue: Double

  /// D65, the daylight white that sRGB is defined against.
  private static let white = (x: 0.95047, y: 1.0, z: 1.08883)
  /// CIELAB's curve is a cube root above `epsilon` and a straight line of slope `kappa` below it.
  private static let epsilon = 216.0 / 24389.0
  private static let kappa = 24389.0 / 27.0
  /// How far outside 0 to 1 a linear channel may be and still be in sRGB.
  private static let tolerance = 0.0001

  init(_ color: UInt32) {
    // sRGB stores its channels on a curve. This takes one back to an amount of light.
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
    // Linear RGB to XYZ, each against the white.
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
      // Back onto sRGB's curve.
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
    // XYZ to linear RGB.
    return [
      3.2404542 * across - 1.5371385 * height - 0.4985314 * deep,
      -0.9692660 * across + 1.8760108 * height + 0.0415560 * deep,
      0.0556434 * across - 0.2040259 * height + 1.0572252 * deep
    ]
  }
}
