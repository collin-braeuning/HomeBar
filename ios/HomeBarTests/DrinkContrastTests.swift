import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// SHL-056 for the colors a drink brings: every "drink" pair of 021's design contract, in light and
/// dark, for every shipped look and every color in the shades fixture.
extension ContrastTests {
  private static func drinkPairs(_ shades: Shades, _ style: UIUserInterfaceStyle) -> [Pair] {
    let drink = style == .dark ? shades.dark : shades.light
    let card = Color(light: drink.card, dark: drink.card)
    let header = Color(light: drink.header, dark: drink.header)
    let text = Color(light: drink.text, dark: drink.text)
    let quiet = Color(light: drink.quietText, dark: drink.quietText)
    let strong = Color(light: drink.strong, dark: drink.strong)
    let ownedRow = Color(light: drink.ownedRow, dark: drink.ownedRow)
    return [
      Pair("text on header", text, on: header, 4.5),
      Pair("text on card", text, on: card, 4.5),
      Pair("quietText on header", quiet, on: header, 4.5),
      Pair("quietText on card", quiet, on: card, 4.5),
      Pair("strong on card", strong, on: card, 4.5),
      Pair("onInk on strong", Palette.onInk, on: strong, 4.5),
      Pair("strong outline on page", strong, on: Palette.page, 3),
      Pair("ink on ownedRow", Palette.ink, on: ownedRow, 4.5),
      Pair("quietInk on ownedRow", Palette.quietInk, on: ownedRow, 4.5),
      Pair("quietInk on card", Palette.quietInk, on: card, 4.5),
      Pair("strong check on ownedRow", strong, on: ownedRow, 3),
      Pair("ring on card", Palette.ring, on: card, 3)
    ]
  }

  @Test("every drink pair meets its minimum", arguments: [UIUserInterfaceStyle.light, .dark])
  func drinkPairsMeetMinimum(style: UIUserInterfaceStyle) throws {
    let shipped = try CatalogClient.decoding(loadCatalogData: {
      try Data(contentsOf: FixtureLoader.shippedCatalog)
    }).load().recipes.map { ($0.name, $0.look.color) }
    let fixture = try ShadeCase.file().cases.map { ($0.name, try ShadeCase.rgb($0.color)) }
    #expect(shipped.count == 90)
    for (name, color) in shipped + fixture {
      for pair in Self.drinkPairs(Shades.of(color), style) {
        let ratio = Self.contrast(Self.resolve(pair.front, style), Self.resolve(pair.back, style))
        #expect(ratio >= pair.minimum, "\(name) #\(String(color, radix: 16)) \(pair.testDescription): \(ratio)")
      }
    }
  }
}
