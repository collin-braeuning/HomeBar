import SwiftUI
import Testing

@testable import HomeBar

/// REC-086: the three drinks of "Choose a drink" take their colors as any drink does (CAT-066),
/// read from the pixels of the drawing.
@MainActor
struct MessageDrawingTests {
  private static let cocktail = Shades.of(0xD2304A)
  private static let martini = Shades.of(0xEEF3C4)
  private static let rocks = Shades.of(0xD9780F)

  private struct Spot {
    let name: String
    let point: CGPoint
    let color: (ColorScheme) -> UInt32
  }

  private static let spots: [Spot] = [
    Spot(name: "first disc", point: CGPoint(x: 8, y: 92)) {
      $0 == .dark ? cocktail.dark.header : cocktail.light.header
    },
    Spot(name: "middle disc", point: CGPoint(x: 150, y: 8)) {
      $0 == .dark ? martini.dark.header : martini.light.header
    },
    Spot(name: "last disc", point: CGPoint(x: 292, y: 92)) {
      $0 == .dark ? rocks.dark.header : rocks.light.header
    },
    Spot(name: "first liquid", point: CGPoint(x: 58, y: 84)) { _ in 0xD2304A },
    Spot(name: "first stem", point: CGPoint(x: 58, y: 106)) { _ in cocktail.stem },
    Spot(name: "middle liquid", point: CGPoint(x: 150, y: 52)) { _ in 0xEEF3C4 },
    Spot(name: "last liquid", point: CGPoint(x: 225, y: 112)) { _ in 0xD9780F }
  ]

  @Test("the three drinks and their discs follow the shade rule", arguments: ColorScheme.allCases)
  func drinkColors(scheme: ColorScheme) throws {
    let renderer = ImageRenderer(
      content: MessageDrawing(.chooseDrink).environment(\.colorScheme, scheme)
    )
    let image = try #require(renderer.cgImage)
    let width = image.width
    var pixels = [UInt8](repeating: 0, count: width * image.height * 4)
    let space = try #require(CGColorSpace(name: CGColorSpace.sRGB))
    pixels.withUnsafeMutableBytes { buffer in
      CGContext(
        data: buffer.baseAddress, width: width, height: image.height, bitsPerComponent: 8,
        bytesPerRow: width * 4, space: space,
        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
      )?.draw(image, in: CGRect(x: 0, y: 0, width: width, height: image.height))
    }
    for spot in Self.spots {
      let index = (Int(spot.point.y) * width + Int(spot.point.x)) * 4
      let expected = spot.color(scheme)
      for (channel, shift) in [16, 8, 0].enumerated() {
        let value = Int(expected >> shift & 0xFF)
        #expect(abs(Int(pixels[index + channel]) - value) <= 2, "\(spot.name), channel \(channel)")
      }
    }
  }
}
