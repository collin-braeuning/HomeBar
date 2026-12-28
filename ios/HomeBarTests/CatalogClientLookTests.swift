import Testing

@testable import HomeBar

/// The look's decoding (CAT-061 to CAT-064).
extension CatalogClientTests {
  @Test("look-fields: four recipes load, the other eleven report every bad key (CAT-063, CAT-064)")
  func lookFields() throws {
    let result = try FixtureLoader.client(fixture: "look-fields.json").load()
    let full = Look(glass: .rocks, garnish: .orange, color: 0xE8412C)
    #expect(
      result.recipes.map(\.look) == [
        full, Look(glass: .flute, garnish: nil, color: 0xF08A2B), .default, full
      ]
    )
    #expect(result.skips.map(\.index) == Array(4...14))
    let all = ["look.color", "look.garnish", "look.glass"]
    #expect(
      result.skips.map(\.field) == [
        ["look"], ["look"], ["look.color", "look.glass"], all, all, all,
        ["look.color"], ["look.color"], ["look.color"], ["look.color"], ["look", "name"]
      ]
    )
    #expect(result.ingredientSkips.isEmpty)
  }
}
