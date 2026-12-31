import Testing

@testable import HomeBar

/// The shipped drinks' ice and garnishes, as 024's tables state them.
extension ShippedCatalogTests {
  /// 024's table of garnishes.
  private static let garnished = [
    "Americano": "orange slice, lemon peel",
    "Barracuda": "pineapple, cherry, mint",
    "Bloody Mary": "celery, lemon slice",
    "Boulevardier": "orange peel, lemon peel",
    "Bramble": "berry, lemon slice",
    "Brandy Crusta": "sugar-rim, orange peel",
    "Casino": "cherry, lemon peel",
    "Champagne Cocktail": "cherry, orange peel",
    "Don's Special Daiquiri": "passion-fruit",
    "Grand Margarita": "salt-rim, lime slice",
    "IBA Tiki": "pineapple, orange slice, lime slice",
    "John Collins": "lemon slice, cherry",
    "Mai Tai": "mint, pineapple, lime peel",
    "Missionary's Downfall": "mint, pineapple",
    "Mojito": "mint, lime slice",
    "New York Sour": "cherry, lemon peel",
    "Passion Fruit Martini": "passion-fruit",
    "Pi\u{F1}a Colada": "pineapple, cherry",
    "Russian Spring Punch": "berry, lemon slice",
    "Sea Breeze": "cherry, orange peel",
    "Sherry Cobbler": "berry, orange slice, lemon slice",
    "Singapore Sling": "pineapple, cherry",
    "Suffering Bastard": "mint, orange slice",
    "Three Dots and a Dash": "cherry, pineapple",
    "Tuxedo": "cherry, lemon peel",
    "Vieux Carr\u{E9}": "cherry, orange peel"
  ]

  @Test("the 26 drinks show the garnishes of 024, and the Bloody Mary is in a highball (FR-014, FR-020)")
  func garnishes() throws {
    let result = try Self.shipped()
    #expect(Self.garnished.count == 26)
    var shown: [String: String] = [:]
    for name in Self.garnished.keys {
      shown[name] = try recipe(name, in: result).look.garnish
        .map { [$0.fruit?.rawValue, $0.shape.rawValue].compactMap(\.self).joined(separator: " ") }
        .joined(separator: ", ")
    }
    #expect(shown == Self.garnished)
    // Old Fashioned and Whiskey Sour had two before, and the passion fruit drinks have one.
    let several = Set(Self.garnished.keys)
      .subtracting(["Don's Special Daiquiri", "Passion Fruit Martini"])
      .union(["Old Fashioned", "Whiskey Sour"])
    #expect(Set(result.recipes.filter { $0.look.garnish.count > 1 }.map(\.name)) == several)
    let bloodyMary = try recipe("Bloody Mary", in: result).look
    #expect(bloodyMary.glass == .highball && bloodyMary.ice == Ice.none)
    #expect(try recipe("Jungle Bird", in: result).look.garnish == [Garnish(.pineapple)])
  }

  @Test("the 14 drinks have the ice their steps name, and the others their glass's own")
  func ice() throws {
    let changed = try Self.shipped().recipes.filter { $0.look.ice != $0.look.glass.ownIce }
    let none = ["Bloody Mary", "Gin Fizz", "Irish Coffee", "Ramos Fizz", "Sazerac"]
    let crushed = [
      "Bramble", "Caipirinha", "Canchanchara", "Chartreuse Swizzle", "Don's Special Daiquiri", "IBA Tiki",
      "Three Dots and a Dash", "Zombie"
    ]
    var expected: [String: Ice] = ["Spritz": .cubes]
    for name in none { expected[name] = Ice.none }
    for name in crushed { expected[name] = .crushed }
    #expect(Dictionary(uniqueKeysWithValues: changed.map { ($0.name, $0.look.ice) }) == expected)
  }
}
