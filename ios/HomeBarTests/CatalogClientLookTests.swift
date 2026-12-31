import Testing

@testable import HomeBar

/// The look's decoding (CAT-061 to CAT-064).
extension CatalogClientTests {
  @Test("look-fields: eight recipes load, the other eleven report every bad key (CAT-063, CAT-064, CAT-069)")
  func lookFields() throws {
    let result = try FixtureLoader.client(fixture: "look-fields.json").load()
    let full = Look(glass: .rocks, garnish: .orange, color: 0xE8412C)
    #expect(
      result.recipes.map(\.look) == [
        full, Look(glass: .flute, garnish: nil, color: 0xF08A2B), .default, full,
        Look(glass: .rocks, garnish: nil, color: 0xE8412C, ice: Ice.none),
        Look(glass: .wine, garnish: nil, color: 0xE8412C, ice: .cubes),
        Look(glass: .julep, garnish: nil, color: 0xE8412C, ice: .large),
        Look(glass: .flute, garnish: nil, color: 0xE8412C, ice: .crushed)
      ]
    )
    #expect(result.skips.map(\.index) == Array(4...14))
    let all = ["look.color", "look.garnish", "look.glass", "look.ice"]
    #expect(
      result.skips.map(\.field) == [
        ["look"], ["look"], ["look.color", "look.glass"], all, all, all,
        ["look.color"], ["look.color"], ["look.color"], ["look.color"], ["look", "name"]
      ]
    )
    #expect(result.ingredientSkips.isEmpty)
    // A look that doesn't say its ice has its glass's own (CAT-069).
    #expect(result.recipes.prefix(4).map(\.look.ice) == [.cubes, Ice.none, Ice.none, .cubes])
  }

  @Test("a glass's own ice is cubes in three, crushed in the julep cup and none in the rest (CAT-069)")
  func ownIce() {
    let own: [HomeBar.Glass: Ice] = [.rocks: .cubes, .highball: .cubes, .mug: .cubes, .julep: .crushed]
    for glass in HomeBar.Glass.allCases {
      #expect(glass.ownIce == own[glass] ?? Ice.none, "\(glass)")
    }
  }
}
