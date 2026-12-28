import Foundation
import Testing

@testable import HomeBar

/// `shade-cases.json`: the shades both apps work out from a color (CAT-066 to CAT-068).
struct ShadeCase: Decodable, Sendable {
  struct Appearance: Decodable, Sendable {
    let card, header, text, quietText, strong, ownedRow: String
  }

  let name: String
  let color: String
  let light: Appearance
  let dark: Appearance
  let ice: String
  let stem: String

  struct File: Decodable {
    let defaultColor: String
    let cases: [ShadeCase]
  }

  static func file() throws -> File {
    let data = try Data(contentsOf: FixtureLoader.fixtureURL("shade-cases.json"))
    return try JSONDecoder().decode(File.self, from: data)
  }

  static func rgb(_ hex: String) throws -> UInt32 {
    try #require(UInt32(hex.dropFirst(), radix: 16), "\(hex)")
  }
}

struct ShadesTests {
  private struct Checked {
    let shade: String
    let got: UInt32
    let hex: String

    init(_ shade: String, _ got: UInt32, _ hex: String) {
      self.shade = shade
      self.got = got
      self.hex = hex
    }
  }

  @Test("every fixture color gives its shades, each channel to within 1")
  func fixtureCases() throws {
    let cases = try ShadeCase.file().cases
    #expect(!cases.isEmpty)
    for expected in cases {
      let made = Shades.of(try ShadeCase.rgb(expected.color))
      var pairs = [
        Checked("ice", made.ice, expected.ice), Checked("stem", made.stem, expected.stem)
      ]
      for (mode, shades, wanted) in [("light", made.light, expected.light), ("dark", made.dark, expected.dark)] {
        pairs += [
          Checked("\(mode) card", shades.card, wanted.card),
          Checked("\(mode) header", shades.header, wanted.header),
          Checked("\(mode) text", shades.text, wanted.text),
          Checked("\(mode) quietText", shades.quietText, wanted.quietText),
          Checked("\(mode) strong", shades.strong, wanted.strong),
          Checked("\(mode) ownedRow", shades.ownedRow, wanted.ownedRow)
        ]
      }
      for checked in pairs {
        let want = try ShadeCase.rgb(checked.hex)
        let apart = [16, 8, 0].map { abs(Int((checked.got >> $0) & 0xFF) - Int((want >> $0) & 0xFF)) }
        #expect(
          (apart.max() ?? 0) <= 1,
          "\(expected.name) \(checked.shade): \(String(checked.got, radix: 16)) for \(checked.hex)"
        )
      }
    }
  }

  @Test("the fixture's default color is the default look's (CAT-064)")
  func defaultColor() throws {
    #expect(try ShadeCase.rgb(ShadeCase.file().defaultColor) == Look.default.color)
  }

  @Test("a look's shades are its color's")
  func lookShades() {
    #expect(Look.default.shades == Shades.of(Look.default.color))
  }
}
