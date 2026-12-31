import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// What ships (CAT-045 to CAT-051): the catalog itself, its recipes as 010's stories state them,
/// and what a person marked before the update (CAT-049, PAN-049, REC-066).
struct ShippedCatalogTests {
  @Test("105 recipes and 136 ingredients load with no skips (022 SC-001)")
  func counts() throws {
    let result = try Self.shipped()
    #expect(result.recipes.count == 105)
    #expect(result.ingredients.count == 136)
    #expect(result.skips.isEmpty)
    #expect(result.ingredientSkips.isEmpty)
    let gone = ["Gin and Tonic", "Gimlet", "Tom Collins"]
    #expect(!result.recipes.contains { gone.contains($0.name) })
  }

  @Test("every recipe has a look of its own (021 SC-001, CAT-065)")
  func looks() throws {
    for recipe in try Self.shipped().recipes {
      #expect(recipe.look != .default, "\(recipe.name)")
    }
  }

  @Test("every ingredient has a color unless everybody has it, and the juices' differ (CAT-071)")
  func ingredientColors() throws {
    let ingredients = try Self.shipped().ingredients
    let plain = ingredients.filter { $0.color == Look.default.color }.map(\.name)
    #expect(plain == ingredients.filter(\.alwaysOwned).map(\.name))
    let juices = ingredients.filter { $0.category == .juice }
    #expect(juices.count == 8)
    #expect(Set(juices.map(\.color)).count == 8)
  }

  @Test("the 15 carry the IBA's 2026 list and the other 90 its 2023 one, same link (CAT-046)")
  func sources() throws {
    let recipes = try Self.shipped().recipes
    let new = Set(siteDrinks.map(\.name))
    #expect(Set(recipes.map(\.name)).isSuperset(of: new))
    for recipe in recipes {
      let iba = RecipeSource(
        name: "IBA Official Cocktails", edition: new.contains(recipe.name) ? "2026" : "2023",
        collection: nil, url: URL(string: "https://iba-world.com/cocktails/all-cocktails/")
      )
      #expect(recipe.source == iba, "\(recipe.name)")
    }
  }

  @Test("recipes are listed A to Z, ignoring case and accents (FR-007)")
  func order() throws {
    let names = try Self.shipped().recipes.map(\.name)
    let sorted = names.sorted { Self.sortKey($0).lexicographicallyPrecedes(Self.sortKey($1)) }
    #expect(names == sorted)
    // The case the rule is for: by code point alone, ñ would sort after s.
    let pina = try #require(names.firstIndex(of: "Piña Colada"))
    let pisco = try #require(names.firstIndex(of: "Pisco Sour"))
    #expect(pina < pisco)
  }

  @Test("no shipped preparation or step says zest (CAT-048)")
  func noZest() throws {
    let saying = try Self.shipped().recipes.filter { recipe in
      (recipe.ingredients.compactMap(\.preparation) + recipe.steps)
        .contains { $0.range(of: "zest", options: .caseInsensitive) != nil }
    }
    #expect(saying.map(\.name) == [])
  }

  @Test("the app bundle holds the dataset's MIT notice and the non-affiliation line (FR-012, FR-016)")
  func notices() throws {
    // The tests are hosted by the app, so the main bundle is the app's.
    let url = try #require(Bundle.main.url(forResource: "ThirdPartyNotices", withExtension: "txt"))
    let text = try String(contentsOf: url, encoding: .utf8)
    for part in [
      "rasmusab/iba-cocktails",
      "MIT License",
      "Copyright (c) 2023 Rasmus Bååth",
      "Permission is hereby granted, free of charge",
      "The above copyright notice and this permission notice shall be included",
      "THE SOFTWARE IS PROVIDED \"AS IS\"",
      "HomeBar is not affiliated with or endorsed by the International Bartenders Association."
    ] {
      #expect(text.contains(part), "\(part)")
    }
  }

  @Test("the plurals the shipped catalog makes are exactly the approved ones (UNT-031)")
  func approvedPlurals() throws {
    let result = try Self.shipped()
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    var plurals: Set<String> = []
    for line in result.recipes.flatMap(\.ingredients)
    where line.unit == nil && line.amountQuarters != nil {
      let name = try #require(ingredients[id: line.ingredientId]?.name)
      let written = [name, line.preparation].compactMap { $0 }.joined(separator: " ")
      for quantity in 1...2 {
        let text = line.displayText(in: ingredients, unit: .ounces, base: nil, quantity: quantity)
        // The line without its number.
        let words = text.split(separator: " ").dropFirst().joined(separator: " ")
        if words != written { plurals.insert(words) }
      }
    }
    let url = FixtureLoader.fixturesDirectory.appendingPathComponent("units/shipped-plurals.json")
    let approved = try JSONDecoder().decode([String: [String]].self, from: Data(contentsOf: url))
    #expect(plurals.sorted() == approved["plurals"])
  }

  private static func sortKey(_ name: String) -> [UInt32] {
    name.decomposedStringWithCanonicalMapping.unicodeScalars
      .filter { $0.properties.generalCategory != .nonspacingMark }
      .reduce(into: "") { $0.unicodeScalars.append($1) }
      .folding(options: .caseInsensitive, locale: nil)
      .unicodeScalars.map(\.value)
  }

  static func shipped() throws -> CatalogLoadResult {
    try CatalogClient.decoding(loadCatalogData: {
      try Data(contentsOf: FixtureLoader.shippedCatalog)
    }).load()
  }
}

// MARK: - Recipes as user story 1 states them

extension ShippedCatalogTests {
  func recipe(_ name: String, in result: CatalogLoadResult) throws -> Recipe {
    try #require(result.recipes.first { $0.name == name })
  }

  /// The recipe's lines as detail shows them in `unit`.
  func lines(_ name: String, _ unit: DisplayUnit) throws -> [String] {
    let result = try Self.shipped()
    let lines = try recipe(name, in: result).ingredients
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    let base = MeasureFormatter.base(lines: lines)
    return lines.map { $0.displayText(in: ingredients, unit: unit, base: base) }
  }

  @Test("the Old Fashioned: its lines, its optional garnishes, rye in the steps, and its source")
  func oldFashioned() throws {
    let oldFashioned = try recipe("Old Fashioned", in: try Self.shipped())
    #expect(
      try lines("Old Fashioned", .milliliters) == [
        "45 ml Bourbon or Rye whiskey", "1 Sugar cube", "2 dashes Angostura bitters", "2 dashes Water", "Orange slice",
        "Cocktail cherry"
      ]
    )
    #expect(oldFashioned.ingredients.map(\.optional) == [false, false, false, false, true, true])
    #expect(oldFashioned.steps.contains { $0.contains("rye") })
    #expect(oldFashioned.source?.displayText == "Source: IBA Official Cocktails (2023)")
  }

  @Test(
    "the Espresso Martini ends with 3 optional coffee beans, the same in every unit",
    arguments: DisplayUnit.allCases
  )
  func espressoMartini(unit: DisplayUnit) throws {
    let drink = try recipe("Espresso Martini", in: try Self.shipped())
    #expect(try lines("Espresso Martini", unit).last == "3 Coffee beans")
    #expect(drink.ingredients.map(\.optional) == [false, false, false, false, true])
  }

  @Test("the Suffering Bastard lists Cognac and names brandy in a step (FR-008)")
  func sufferingBastard() throws {
    let result = try Self.shipped()
    let cognac = try #require(result.ingredients.first { $0.name == "Cognac" }).id
    let drink = try recipe("Suffering Bastard", in: result)
    #expect(drink.ingredients.contains { $0.ingredientId == cognac })
    #expect(drink.steps.contains { $0.contains("brandy") })
  }

  @Test("the Last Word's four 22.5 ml lines are ¾ oz each, and one part each")
  func lastWord() throws {
    let names = ["Gin", "Green Chartreuse", "Maraschino liqueur", "Lime juice"]
    #expect(try lines("Last Word", .milliliters) == names.map { "22.5 ml \($0)" })
    #expect(try lines("Last Word", .ounces) == names.map { "¾ oz \($0)" })
    #expect(try lines("Last Word", .parts) == names.map { "1 part \($0)" })
  }

  @Test("the Tuxedo's barspoons read the same in every unit", arguments: DisplayUnit.allCases)
  func tuxedo(unit: DisplayUnit) throws {
    let shown = try lines("Tuxedo", unit)
    #expect(shown.contains("½ barspoon Maraschino liqueur"))
    #expect(shown.contains("¼ barspoon Absinthe"))
  }

  @Test("the Mojito tops with soda in every unit", arguments: DisplayUnit.allCases)
  func mojito(unit: DisplayUnit) throws {
    #expect(try lines("Mojito", unit).contains("Top with Soda water"))
  }
}

// MARK: - What matching and the person's marks make of it (user story 2)

extension ShippedCatalogTests {
  func ids(_ names: [String], in result: CatalogLoadResult) throws -> Set<UUID> {
    Set(try names.map { name in try #require(result.ingredients.first { $0.name == name }).id })
  }

  func match(_ recipeID: UUID, _ result: CatalogLoadResult, owned: Set<UUID>) throws
    -> (group: MatchGroup, result: MatchResult) {
    let outcome = MatchEngine.match(
      ingredients: result.ingredients, recipes: result.recipes, owned: owned
    )
    let found = MatchGroup.allCases.flatMap { group in
      outcome.results(in: group).map { (group, $0) }
    }
    return try #require(found.first { $0.1.recipeId == recipeID })
  }

  @Test("Bourbon, Sugar and Angostura bitters make the Old Fashioned ready")
  func oldFashionedIsReady() throws {
    let result = try Self.shipped()
    let owned = try ids(["Bourbon", "Sugar", "Angostura bitters"], in: result)
    let found = try match(try recipe("Old Fashioned", in: result).id, result, owned: owned)
    #expect(found.group == .ready)
  }

  @Test(
    "owning Triple sec counts that line as owned",
    arguments: ["Margarita", "White Lady", "Sidecar"]
  )
  func tripleSec(name: String) throws {
    let result = try Self.shipped()
    let tripleSec = try #require(try ids(["Triple sec"], in: result).first)
    let drink = try recipe(name, in: result)
    #expect(drink.ingredients.contains { $0.ingredientId == tripleSec && !$0.optional })

    let without = try match(drink.id, result, owned: []).result.missing
    let with = try match(drink.id, result, owned: [tripleSec]).result.missing
    let settled = without.filter { $0.contains(tripleSec) }
    #expect(settled.count == 1)
    #expect(with == without.filter { !settled.contains($0) })
  }

  @Test("Triple sec settles the Cosmopolitan's Cointreau line")
  func tripleSecSettlesCointreau() throws {
    let result = try Self.shipped()
    let tripleSec = try ids(["Triple sec"], in: result)
    let cointreau = try ["Cointreau", "Triple sec"].map { try #require(try ids([$0], in: result).first) }
    let drink = try recipe("Cosmopolitan", in: result)

    let without = try match(drink.id, result, owned: []).result.missing
    let with = try match(drink.id, result, owned: tripleSec).result.missing
    #expect(without.contains(cointreau))
    #expect(with == without.filter { $0 != cointreau })
  }

  @Test("69 carried-over marks show, Tonic water's is hidden, kept and reported once (SC-003)")
  @MainActor
  func pantryCarriesOver() async throws {
    let owner = UUID()
    let carried = Set(try carriedOverIDs.map { try #require(UUID(uuidString: $0)) })
    let tonic = try #require(UUID(uuidString: tonicWaterID))
    #expect(carried.count == 69)
    let pantry = PantryStore(modelContainer: try PantryStore.container())
    for id in carried.union([tonic]) {
      _ = try await pantry.setOwned(id, owned: true, owner: owner, now: Date())
    }

    let catalog = try Self.shipped()
    let orphans = LockIsolated<[Int]>([])
    let store = TestStore(initialState: IngredientsFeature.State()) {
      IngredientsFeature()
    } withDependencies: {
      var diagnostics = FixtureLoader.silentDiagnostics
      diagnostics.recordOrphanedPantry = { count in orphans.withValue { $0.append(count) } }
      $0.diagnostics = diagnostics
    }
    store.exhaustivity = .off
    await store.send(.ownedChanged(try await pantry.owned(owner: owner)))
    await store.send(.loadFinished(.success(catalog.ingredients)))
    await store.finish()
    #expect(orphans.value == [1])
    #expect(store.state.visible.count == 134)
    #expect(Set(store.state.visible.map(\.id)).intersection(store.state.owned) == carried)

    await store.send(.ownedOnlyChanged(true))
    #expect(Set(store.state.visible.map(\.id)) == carried)
    #expect(try await pantry.owned(owner: owner) == carried.union([tonic]))
  }

  @Test("the Daiquiri's favorite still shows; the Gimlet's is ignored and kept (FR-014)")
  @MainActor
  func favoritesCarryOver() async throws {
    let owner = UUID()
    let daiquiri = try #require(UUID(uuidString: "a120cb1f-fbef-5ba3-b501-b31bb9d74e35"))
    let gimlet = try #require(UUID(uuidString: "e2affdef-611c-572b-b967-d9eacca704ab"))
    let preferences = RecipePreferencesStore(modelContainer: try RecipePreferencesStore.container())
    for id in [daiquiri, gimlet] {
      _ = try await preferences.setFavorite(id, favorite: true, owner: owner, now: Date())
    }

    var state = CatalogFeature.State()
    state.apply(.success(try Self.shipped()))
    let store = TestStore(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
    store.exhaustivity = .off
    await store.send(
      .preferencesChanged(favorites: try await preferences.favorites(owner: owner), unit: nil)
    )
    await store.send(.favoritesFilterToggled)
    #expect(store.state.listedRecipes.map(\.name) == ["Daiquiri"])

    let records = try await preferences.favoriteRecords(owner: owner)
    #expect(Set(records.map(\.recipeID)) == [daiquiri, gimlet])
    #expect(records.allSatisfy { $0.deletedAt == nil })
  }
}

/// The ids of the 76-ingredient catalog that shipped before this one which are still in it,
/// written out so a changed id fails here rather than silently dropping someone's mark.
private let carriedOverIDs = [
  "f939fb8f-42d6-482e-9e08-7e54649983a2",  // Absinthe
  "d8d0c100-960d-4d8f-88d2-6b61544aa080",  // Agave nectar
  "f684c4f6-f496-4a50-9af2-8fa09c9cb981",  // Aged rum
  "f64c17c8-79ae-46fb-be22-e19faa5b6783",  // Amaretto
  "05f59dd6-534e-4e41-9244-64fe5fd97720",  // Amaro Nonino
  "60344cbd-2857-4d4b-ae7c-4e3397b55dc1",  // Angostura bitters
  "770be849-b429-4082-9d03-ff5e6a19c39c",  // Aperol
  "21db647b-6e67-420a-a939-2e5f5ec7350b",  // Blended Scotch
  "4fbae725-76a6-445e-bdc1-9a0db7955b12",  // Bourbon
  "92ddc671-3fbc-4c27-bb0a-901e4f9dd0c0",  // Bénédictine
  "a588f78b-cb2c-4b34-ae00-22f3b6a8f0c7",  // Cachaça
  "3e09cb42-d7bc-4fb0-a925-0f5e1f50ffed",  // Campari
  "e99dd788-14d1-41cf-8ec6-7e56ae4c066c",  // Candied ginger
  "8f22b791-f484-4215-aa77-b752e42de9d6",  // Champagne
  "e34a1744-6309-49f2-af12-acfd6f406581",  // Cocktail cherry
  "6e4a37bf-ef05-4d49-ad84-9fe904fd3146",  // Coconut cream
  "bb2ca551-9dfa-4c38-973a-d4078662a590",  // Coffee beans
  "ca2a67ca-57b6-419e-aa1e-3013cc7cf245",  // Coffee liqueur
  "43fc9bfe-4340-499f-a5f1-f0818da77b79",  // Cognac
  "c1b12eab-5b79-47ce-95d2-732474b0d901",  // Cola
  "b93a5f6f-a1a5-4084-b953-85801e34c713",  // Cranberry juice
  "c1b4109a-580e-4299-ae82-76a339510fbf",  // Crème de cassis
  "69d64f88-8755-487d-b8f8-2ff42a874f10",  // Dark rum
  "b92cd406-4038-4029-bfee-8fa3e578c73f",  // Dry vermouth
  "a68a8c91-c7bc-48a9-9608-9213e8a513a3",  // Egg white
  "b8154d49-8520-4d10-9577-027dc6a6f1b6",  // Espresso
  "4322ecb0-fd68-4ca3-aa02-96f541c89533",  // Fernet-Branca
  "53d507a1-cdef-4a04-a562-6172337bd457",  // Gin
  "30e57998-bbed-4ab3-92f2-6eaeade1c8ba",  // Ginger ale
  "07710100-5a7f-4243-9741-9ce0d6acac68",  // Ginger beer
  "3452dc17-a7c5-4b7e-a612-402a8999f0d2",  // Grapefruit juice
  "9cffa8dc-8576-4a04-9640-cc0df96eeb2f",  // Green Chartreuse
  "42265c14-e734-433a-af4a-645cb8e83e74",  // Grenadine
  "9c74f9b1-0679-4995-83cb-b94d2115e2f3",  // Heavy cream
  "209dabf8-9a94-4ba3-9174-0d0950f87e04",  // Honey
  "648f751c-7253-451c-afad-653f3b0c5a4d",  // Irish whiskey
  "47c83174-0e4e-41fe-9c60-399a1bb3358a",  // Islay Scotch
  "2ff6743c-5765-4791-b586-18976a455b7f",  // Lemon
  "e95ef1e0-8a0f-438b-80d3-79f912a1aa67",  // Lemon juice
  "1bc8732c-5a2a-4bb2-8be0-37852da9e5fc",  // Lime
  "b7835c30-799d-45a6-b569-f11b31578a7f",  // Lime juice
  "e282a167-cc8d-4cbb-a120-7757be445eed",  // Maraschino liqueur
  "4f4b8e8a-eea8-4677-b5ea-fdea63835e7b",  // Mezcal
  "dc4519c0-404a-41fb-a07b-0fc1f32c5550",  // Mint
  "41230f9b-61be-4ce5-9b38-2e0c48331eab",  // Nutmeg
  "c7b8362a-a185-4520-ba01-aa5d6cee84f5",  // Orange
  "383414fc-281a-4b7a-bc0e-ab22a5f7b14b",  // Orange bitters
  "35ae99f8-cebd-4863-b8b0-9bee7070da78",  // Orange curaçao
  "016a2a9e-c522-4ae9-a1f9-4c065e936770",  // Orange juice
  "6846a473-2711-4c0e-87e2-c9ad8a8a4a74",  // Orgeat
  "6ec2f7ae-5dbb-462f-af77-7014274ebaf1",  // Overproof rum
  "711ff4fb-503d-4a15-87f1-00342d6fcf1e",  // Peychaud's bitters
  "da09b8c5-563c-4bac-8eb8-620ce5e1e766",  // Pineapple juice
  "a5ab1f3c-15aa-4ac8-ae05-5f2dc4f565dd",  // Pisco
  "880b2dcf-6729-421f-968b-12b548d73586",  // Prosecco
  "1c848b47-e16f-4dd7-ae6f-e08f0d958528",  // Rye whiskey
  "ef292b7d-8f9d-4852-87f3-04d0bd600b33",  // Salt
  "a0da79f5-65ca-4411-8921-c5945855f7e6",  // Simple syrup
  "7cac63c6-72ed-4ead-ac1b-daba1089c0c7",  // Soda water
  "a253e190-e39a-49b1-a4e1-5663f1ccbea2",  // Sugar
  "007b8303-18c9-4eac-ba05-c46dde25d2f0",  // Sweet vermouth
  "f288333e-54ce-4634-b9ff-c11215ea6d53",  // Tequila blanco
  "686dc046-18f0-4d38-acb5-6ebe3a51bae9",  // Tequila reposado
  "125db636-67d2-42dc-a1fe-54f8ca84305d",  // Tomato juice
  "c6322f52-12f6-403e-aeb3-a889437750eb",  // Triple sec
  "637120a6-3026-4e36-bfa3-705e21ace3c7",  // Vodka
  "d383ff19-44cf-4c44-918d-8cd32e43e57a",  // Vodka citron
  "86059626-55b4-4073-b9ff-6f5790324323",  // White rum
  "15c79864-2a75-4c12-835c-fd0f4307aa16"  // Yellow Chartreuse
]

/// Left the catalog: no IBA recipe uses it.
private let tonicWaterID = "7df30b64-c50f-4a0b-8efb-9bdeeaa24076"
