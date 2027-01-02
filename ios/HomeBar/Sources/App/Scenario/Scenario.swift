#if DEBUG
  import Foundation

  /// Types for `specs/contracts/screenshots/scenarios.json` (SCI-006 to SCI-014 in
  /// specs/areas/screenshots-and-ci.md). Debug builds only. Decoding is strict on purpose: a schema
  /// version other than 8 and any key the contract does not name fail the load (SCI-007,
  /// SCI-008), so a misspelt key cannot silently render the default.
  enum ScenarioError: Error, Equatable, CustomStringConvertible {
    case unsupportedSchemaVersion(Int?)
    case invalid(String)
    case unknownPantry(scenario: String, name: String)
    case unknownFixture(scenario: String, file: String)
    case unsatisfiable(scenario: String, reason: String)

    var description: String {
      switch self {
      case .unsupportedSchemaVersion(let version):
        return "scenarios.json schemaVersion \(version.map(String.init) ?? "missing") is not 8"
      case .invalid(let reason): return "scenarios.json: \(reason)"
      case .unknownPantry(let scenario, let name):
        return "scenario '\(scenario)': no pantry named '\(name)'"
      case .unknownFixture(let scenario, let file):
        return "scenario '\(scenario)': fixture '\(file)' does not exist"
      case .unsatisfiable(let scenario, let reason): return "scenario '\(scenario)': \(reason)"
      }
    }
  }

  /// The six size classes. iOS renders only the first two (SCI-009).
  enum SizeClass: String, CaseIterable, Decodable, Sendable {
    case compact, expanded
    case tabletWide = "tablet-wide"
    case foldableSquare = "foldable-square"
    case foldableWide = "foldable-wide"
    case foldableClosed = "foldable-closed"

    /// A scenario's sizes when it names none.
    static let standard: [SizeClass] = [.compact, .expanded]

    var isAndroidOnly: Bool { !Self.standard.contains(self) }
  }

  enum ScenarioScreen: String, Decodable, Sendable {
    case recipeList = "recipe-list"
    case recipeDetail = "recipe-detail"
    case ingredientList = "ingredient-list"
    case settings
  }
  enum ScenarioHorizontalSizeClass: String, Decodable, Sendable { case compact, regular }

  struct ScenarioCatalog: Equatable, Sendable, Decodable {
    enum Source: Equatable, Sendable {
      case bundled
      case fixture(String)
      case pending
    }
    var source: Source

    init(source: Source) { self.source = source }

    init(from decoder: Decoder) throws {
      if let text = try? decoder.singleValueContainer().decode(String.self) {
        switch text {
        case "bundled": source = .bundled
        case "pending": source = .pending
        default: throw ScenarioError.invalid("unknown catalog '\(text)'")
        }
        return
      }
      try decoder.requireKeys(["fixture"])
      let container = try decoder.container(keyedBy: AnyKey.self)
      source = .fixture(try container.decode(String.self, forKey: AnyKey("fixture")))
    }
  }

  struct ScenarioFilters: Equatable, Sendable, Decodable {
    var query = ""
    var categories: [IngredientCategory] = []
    var ownedOnly = false

    init(from decoder: Decoder) throws {
      try decoder.requireKeys(["query", "categories", "ownedOnly"])
      let container = try decoder.container(keyedBy: AnyKey.self)
      query = try container.decodeIfPresent(String.self, forKey: AnyKey("query")) ?? ""
      let raw =
        try container.decodeIfPresent([String].self, forKey: AnyKey("categories")) ?? []
      categories = try raw.map {
        guard let category = IngredientCategory(rawValue: $0) else {
          throw ScenarioError.invalid("unknown category '\($0)'")
        }
        return category
      }
      ownedOnly = try container.decodeIfPresent(Bool.self, forKey: AnyKey("ownedOnly")) ?? false
    }

    var criteria: FilterCriteria {
      FilterCriteria(query: query, categories: Set(categories), ownedOnly: ownedOnly)
    }
  }

  /// The recipe list's filters and search a scenario starts with.
  struct ScenarioRecipeFilter: Equatable, Sendable, Decodable {
    var favoritesOnly = false
    var liquors: [String] = []
    var ingredients: [UUID] = []
    var search = ""

    init() {}

    init(from decoder: Decoder) throws {
      try decoder.requireKeys(["favoritesOnly", "liquors", "ingredients", "search"])
      let container = try decoder.container(keyedBy: AnyKey.self)
      // A `null` is a wrong type, not an absence.
      if container.contains(AnyKey("favoritesOnly")) {
        favoritesOnly = try container.decode(Bool.self, forKey: AnyKey("favoritesOnly"))
      }
      if container.contains(AnyKey("liquors")) {
        liquors = try container.decode([String].self, forKey: AnyKey("liquors"))
      }
      if container.contains(AnyKey("ingredients")) {
        ingredients = try container.decode([UUID].self, forKey: AnyKey("ingredients"))
      }
      if container.contains(AnyKey("search")) {
        search = try container.decode(String.self, forKey: AnyKey("search"))
      }
    }

    var filter: RecipeFilter {
      RecipeFilter(favoritesOnly: favoritesOnly, liquors: Set(liquors), ingredients: Set(ingredients))
    }
  }

  /// An open filter sheet, with this search of its ingredients.
  struct ScenarioFilterSheet: Equatable, Sendable, Decodable {
    var query = ""

    init(from decoder: Decoder) throws {
      try decoder.requireKeys(["query"])
      let container = try decoder.container(keyedBy: AnyKey.self)
      if container.contains(AnyKey("query")) {
        query = try container.decode(String.self, forKey: AnyKey("query"))
      }
    }
  }

  /// Whether a scenario's filters are part of the initial state or sent after the screen loads.
  enum FiltersApplied: String, Decodable, Sendable { case initially, afterLoad }

  /// The appearance a render is made in (SCI-027).
  enum ScenarioAppearance: String, Decodable, Sendable { case light, dark }

  struct Scenario: Equatable, Sendable, Decodable {
    var id: String
    var screen: ScenarioScreen
    var variant: String?
    var destination: RootFeature.Destination
    var catalog: ScenarioCatalog
    var pantry: String?
    var filters: ScenarioFilters?
    var filtersApplied: FiltersApplied
    var openRecipe: UUID?
    /// The detail's quantity when it opens, 1 to 4 (`nil`: the default, 1). Needs `openRecipe`.
    var quantity: Int?
    /// The in-memory preferences store's favorites, in file order, and its unit (`nil`: none
    /// chosen).
    var favorites: [UUID]
    var unit: DisplayUnit?
    /// The list's filters at the start.
    var recipeFilter: ScenarioRecipeFilter
    var filterSheet: ScenarioFilterSheet?
    var appearance: ScenarioAppearance
    var sizes: [SizeClass]

    init(from decoder: Decoder) throws {
      try decoder.requireKeys([
        "id", "screen", "variant", "destination", "catalog", "pantry", "filters",
        "filtersApplied", "openRecipe", "quantity", "favorites", "unit", "recipeFilter", "filterSheet",
        "appearance", "sizes"
      ])
      let container = try decoder.container(keyedBy: AnyKey.self)
      id = try container.decode(String.self, forKey: AnyKey("id"))
      screen = try container.decode(ScenarioScreen.self, forKey: AnyKey("screen"))
      variant = try container.decodeIfPresent(String.self, forKey: AnyKey("variant"))
      destination = try Self.destination(in: container, scenario: id)
      catalog =
        try container.decodeIfPresent(ScenarioCatalog.self, forKey: AnyKey("catalog"))
        ?? ScenarioCatalog(source: .bundled)
      pantry = try container.decodeIfPresent(String.self, forKey: AnyKey("pantry"))
      filters = try container.decodeIfPresent(ScenarioFilters.self, forKey: AnyKey("filters"))
      filtersApplied =
        try container.decodeIfPresent(FiltersApplied.self, forKey: AnyKey("filtersApplied")) ?? .initially
      openRecipe = try container.decodeIfPresent(UUID.self, forKey: AnyKey("openRecipe"))
      quantity = try Self.quantity(in: container, scenario: id)
      if quantity != nil, openRecipe == nil {
        throw ScenarioError.invalid("scenario '\(id)': 'quantity' needs openRecipe")
      }
      let preferenceKeys = ["favorites", "unit", "recipeFilter", "filterSheet"].filter {
        container.contains(AnyKey($0))
      }
      if self.destination != .recipes, let key = preferenceKeys.first {
        throw ScenarioError.invalid("scenario '\(id)': '\(key)' needs destination recipes")
      }
      favorites = try Self.favorites(in: container, scenario: id)
      unit = try Self.unit(in: container, scenario: id)
      // `decode`, not `decodeIfPresent`, here and above: a `null` is a wrong type, not an absence.
      recipeFilter =
        container.contains(AnyKey("recipeFilter"))
        ? try container.decode(ScenarioRecipeFilter.self, forKey: AnyKey("recipeFilter"))
        : ScenarioRecipeFilter()
      filterSheet =
        container.contains(AnyKey("filterSheet"))
        ? try container.decode(ScenarioFilterSheet.self, forKey: AnyKey("filterSheet")) : nil
      if filterSheet != nil, openRecipe != nil {
        throw ScenarioError.invalid("scenario '\(id)': 'filterSheet' can't have openRecipe")
      }
      appearance =
        container.contains(AnyKey("appearance"))
        ? try container.decode(ScenarioAppearance.self, forKey: AnyKey("appearance")) : .light
      sizes =
        try container.decodeIfPresent([SizeClass].self, forKey: AnyKey("sizes")) ?? SizeClass.standard
    }

    private static func destination(
      in container: KeyedDecodingContainer<AnyKey>, scenario: String
    ) throws -> RootFeature.Destination {
      let raw = try container.decode(String.self, forKey: AnyKey("destination"))
      switch raw {
      case "recipes": return .recipes
      case "ingredients": return .ingredients
      case "settings": return .settings
      default: throw ScenarioError.invalid("scenario '\(scenario)': unknown destination '\(raw)'")
      }
    }

    private static func favorites(
      in container: KeyedDecodingContainer<AnyKey>, scenario: String
    ) throws -> [UUID] {
      guard container.contains(AnyKey("favorites")) else { return [] }
      let ids = try container.decode([UUID].self, forKey: AnyKey("favorites"))
      guard Set(ids).count == ids.count else {
        throw ScenarioError.invalid("scenario '\(scenario)': duplicate favorites")
      }
      return ids
    }

    private static func quantity(
      in container: KeyedDecodingContainer<AnyKey>, scenario: String
    ) throws -> Int? {
      guard container.contains(AnyKey("quantity")) else { return nil }
      let quantity = try container.decode(Int.self, forKey: AnyKey("quantity"))
      guard CatalogFeature.State.quantityRange.contains(quantity) else {
        throw ScenarioError.invalid("scenario '\(scenario)': quantity \(quantity) is not 1 to 4")
      }
      return quantity
    }

    private static func unit(
      in container: KeyedDecodingContainer<AnyKey>, scenario: String
    ) throws -> DisplayUnit? {
      guard container.contains(AnyKey("unit")) else { return nil }
      let raw = try container.decode(String.self, forKey: AnyKey("unit"))
      guard let unit = DisplayUnit(rawValue: raw) else {
        throw ScenarioError.invalid("scenario '\(scenario)': unknown unit '\(raw)'")
      }
      return unit
    }
  }

  /// The iOS half of one size class. The Android half is read for strictness and ignored.
  struct ScenarioSize: Equatable, Sendable, Decodable {
    var width: Double
    var height: Double
    var scale: Double
    var horizontalSizeClass: ScenarioHorizontalSizeClass
    var device: String

    init(from decoder: Decoder) throws {
      try decoder.requireKeys(["width", "height", "scale", "horizontalSizeClass", "device"])
      let container = try decoder.container(keyedBy: AnyKey.self)
      width = try container.decode(Double.self, forKey: AnyKey("width"))
      height = try container.decode(Double.self, forKey: AnyKey("height"))
      scale = try container.decode(Double.self, forKey: AnyKey("scale"))
      horizontalSizeClass = try container.decode(
        ScenarioHorizontalSizeClass.self, forKey: AnyKey("horizontalSizeClass")
      )
      device = try container.decode(String.self, forKey: AnyKey("device"))
    }
  }

  private struct AndroidSize: Decodable {
    init(from decoder: Decoder) throws {
      try decoder.requireKeys(["width", "height", "density", "device"])
    }
  }

  private struct SizeEntry: Decodable {
    var ios: ScenarioSize?
    init(from decoder: Decoder) throws {
      try decoder.requireKeys(["ios", "android"])
      let container = try decoder.container(keyedBy: AnyKey.self)
      ios =
        container.contains(AnyKey("ios"))
        ? try container.decode(ScenarioSize.self, forKey: AnyKey("ios")) : nil
      _ = try container.decode(AndroidSize.self, forKey: AnyKey("android"))
    }
  }

  struct ScenarioFile: Equatable, Sendable, Decodable {
    var schemaVersion: Int
    var sizes: [SizeClass: ScenarioSize]
    var pantries: [String: [UUID]]
    var scenarios: [Scenario]

    init(from decoder: Decoder) throws {
      let container = try decoder.container(keyedBy: AnyKey.self)
      // The version is checked before the keys, so a future file fails as "unsupported", not as
      // "unknown key".
      guard let version = try? container.decode(Int.self, forKey: AnyKey("schemaVersion")), version == 8
      else {
        throw ScenarioError.unsupportedSchemaVersion(
          try? container.decode(Int.self, forKey: AnyKey("schemaVersion"))
        )
      }
      schemaVersion = version
      try decoder.requireKeys(["schemaVersion", "note", "sizes", "pantries", "scenarios"])
      sizes = try Self.sizes(in: container)
      pantries = try container.decode([String: [UUID]].self, forKey: AnyKey("pantries"))
      scenarios = try container.decode([Scenario].self, forKey: AnyKey("scenarios"))
      guard !scenarios.isEmpty else { throw ScenarioError.invalid("no scenarios") }
    }

    /// The iOS sizes only. The Android only ones have no `ios` entry, and the others must (SCI-009).
    private static func sizes(
      in container: KeyedDecodingContainer<AnyKey>
    ) throws -> [SizeClass: ScenarioSize] {
      let entries = try container.decode([String: SizeEntry].self, forKey: AnyKey("sizes"))
      guard Set(entries.keys) == Set(SizeClass.allCases.map(\.rawValue)) else {
        throw ScenarioError.invalid(
          "sizes must be exactly \(SizeClass.allCases.map(\.rawValue).joined(separator: ", "))"
        )
      }
      var sizes: [SizeClass: ScenarioSize] = [:]
      for size in SizeClass.allCases {
        let ios = entries[size.rawValue]?.ios
        guard (ios == nil) == size.isAndroidOnly else {
          let problem = size.isAndroidOnly ? "takes no ios entry" : "needs an ios entry"
          throw ScenarioError.invalid("size '\(size.rawValue)' \(problem)")
        }
        sizes[size] = ios
      }
      return sizes
    }

    static func load(from url: URL) throws -> ScenarioFile {
      try JSONDecoder().decode(ScenarioFile.self, from: try Data(contentsOf: url))
    }

    func scenario(id: String) throws -> Scenario {
      guard let found = scenarios.first(where: { $0.id == id }) else {
        throw ScenarioError.invalid("no scenario '\(id)'")
      }
      return found
    }
  }

  extension Scenario {
    /// The sizes iOS renders this scenario at.
    var iosSizes: [SizeClass] { sizes.filter { !$0.isAndroidOnly } }

    /// `<screen>-<size>[-<variant>]`, the stem of the rendered file name.
    func fileStem(size: SizeClass) -> String {
      "\(screen.rawValue)-\(size.rawValue)" + (variant.map { "-\($0)" } ?? "")
    }
  }

  // MARK: - Strict keys

  struct AnyKey: CodingKey {
    var stringValue: String
    var intValue: Int? { nil }
    init(_ string: String) { stringValue = string }
    init?(stringValue: String) { self.stringValue = stringValue }
    init?(intValue: Int) { nil }
  }

  extension Decoder {
    /// Fails if the object carries a key outside `allowed`.
    fileprivate func requireKeys(_ allowed: Set<String>) throws {
      let container = try container(keyedBy: AnyKey.self)
      let extra = Set(container.allKeys.map(\.stringValue)).subtracting(allowed)
      guard extra.isEmpty else {
        throw ScenarioError.invalid("unknown key '\(extra.sorted().joined(separator: "', '"))'")
      }
    }
  }
#endif
