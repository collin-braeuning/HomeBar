import Testing

@testable import HomeBar

/// The look's decoding (CAT-061 to CAT-064).
extension CatalogClientTests {
  @Test("look-fields: fifteen recipes load, the other 24 report every bad key (CAT-063, CAT-064, CAT-069, CAT-070)")
  func lookFields() throws {
    let result = try FixtureLoader.client(fixture: "look-fields.json").load()
    func rocks(_ garnish: Garnish...) -> Look {
      Look(glass: .rocks, garnish: garnish, color: 0xE8412C)
    }
    let orange = Garnish.slice(.orange)
    #expect(
      result.recipes.map(\.look) == [
        rocks(orange), Look(glass: .flute, garnish: [], color: 0xF08A2B), .default, rocks(orange),
        Look(glass: .rocks, garnish: [], color: 0xE8412C, ice: Ice.none),
        Look(glass: .wine, garnish: [], color: 0xE8412C, ice: .cubes),
        Look(glass: .julep, garnish: [], color: 0xE8412C, ice: .large),
        Look(glass: .flute, garnish: [], color: 0xE8412C, ice: .crushed),
        rocks(),
        rocks(.peel(.lemon), .peel(.lime), .peel(.orange)),
        rocks(.slice(.lemon), .slice(.lime), .slice(.grapefruit)),
        rocks(.peel(.grapefruit), orange, Garnish(.passionFruit)),
        rocks(Garnish(.cherry), Garnish(.pineapple), Garnish(.berry)),
        rocks(Garnish(.mint), Garnish(.celery), Garnish(.saltRim)),
        rocks(Garnish(.sugarRim))
      ]
    )
    #expect(result.skips.map(\.index) == Array(4...14) + Array(26...38))
    let all = ["look.color", "look.garnish", "look.glass", "look.ice"]
    let list = ["look.garnish"]
    func items(_ suffixes: String...) -> [String] { suffixes.map { "look.garnish" + $0 } }
    #expect(
      result.skips.map(\.field) == [
        ["look"], ["look"], ["look.color", "look.glass"], all, all, all,
        ["look.color"], ["look.color"], ["look.color"], ["look.color"], ["look", "name"],
        list, list, list,
        items("[0]", "[1]", "[2]"),
        items("[0].shape", "[1].shape", "[2].shape"),
        items("[0].shape"),
        items("[0].fruit", "[1].fruit", "[2].fruit"),
        items("[0].fruit"),
        items("[0].fruit", "[1].fruit"),
        items("[2]"),
        items("[1]"),
        items("[2]"),
        items("[0].fruit", "[1].fruit")
      ]
    )
    #expect(result.ingredientSkips.isEmpty)
    // A look that doesn't say its ice has its glass's own (CAT-069).
    #expect(result.recipes.prefix(4).map(\.look.ice) == [.cubes, Ice.none, Ice.none, .cubes])
  }

  @Test("every garnish shape and fruit has its own wire value (CAT-062, CAT-070)")
  func garnishNames() {
    #expect(
      GarnishShape.allCases.map(\.rawValue)
        == "peel slice cherry pineapple berry mint celery salt-rim sugar-rim passion-fruit"
        .split(separator: " ").map(String.init)
    )
    #expect(Fruit.allCases.map(\.rawValue) == ["lemon", "lime", "orange", "grapefruit"])
    #expect(GarnishShape.allCases.filter(\.takesFruit) == [.peel, .slice])
    #expect(Garnish.all.count == 16)
  }

  @Test("a glass's own ice is cubes in three, crushed in the julep cup and none in the rest (CAT-069)")
  func ownIce() {
    let own: [HomeBar.Glass: Ice] = [.rocks: .cubes, .highball: .cubes, .mug: .cubes, .julep: .crushed]
    for glass in HomeBar.Glass.allCases {
      #expect(glass.ownIce == own[glass] ?? Ice.none, "\(glass)")
    }
  }
}
