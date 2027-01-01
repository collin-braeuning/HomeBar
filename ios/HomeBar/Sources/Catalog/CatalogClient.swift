import Dependencies
import Foundation

/// Loads the bundled catalog: ingredients and the recipes that reference them.
///
/// Catalog-level failures throw `CatalogError`. Entry-level failures are returned as
/// `SkipRecord`s and `IngredientSkipRecord`s inside the result (CAT-011, CAT-012); this client
/// does not log them (SHL-039).
struct CatalogClient: Sendable {
  var load: @Sendable () throws -> CatalogLoadResult
}

extension CatalogClient {
  /// Builds a client that decodes whatever `loadCatalogData` returns. The data-loading
  /// closure is the seam: production reads the app bundle, tests point it at a file.
  static func decoding(
    loadCatalogData: @escaping @Sendable () throws -> Data
  ) -> CatalogClient {
    CatalogClient(load: {
      let data: Data
      do {
        data = try loadCatalogData()
      } catch {
        throw CatalogError.unreadable
      }
      return try CatalogDecoder.decode(data)
    })
  }
}

extension CatalogClient: DependencyKey {
  static let liveValue = CatalogClient.decoding(loadCatalogData: {
    guard let url = Bundle.main.url(forResource: "catalog", withExtension: "json") else {
      throw CatalogError.unreadable
    }
    return try Data(contentsOf: url)
  })
}

extension DependencyValues {
  var catalog: CatalogClient {
    get { self[CatalogClient.self] }
    set { self[CatalogClient.self] = newValue }
  }
}

/// Pure decoding of the wire format, version 11: CAT-001 to CAT-044, CAT-061 to CAT-064,
/// CAT-069 to CAT-074 and CAT-076 in specs/areas/catalog-format.md, which folds in what
/// versions 2 to 5 defined.
/// Recipe lines are decoded in `CatalogLineDecoder.swift`, and a look in `Look.swift`.
enum CatalogDecoder {
  private static let supportedSchemaVersion = 11

  private struct Header: Decodable {
    let schemaVersion: Int
  }

  struct Failure: Error {
    let field: String
    let reason: String
  }

  static func decode(_ data: Data) throws -> CatalogLoadResult {
    let root: Any
    do {
      root = try JSONSerialization.jsonObject(with: data)
    } catch {
      throw CatalogError.notJSON
    }
    guard let object = root as? [String: Any] else {
      throw CatalogError.malformedCatalog
    }

    // Refuse an unknown version, including every earlier one, before touching either array.
    guard object["schemaVersion"] != nil else { throw CatalogError.malformedCatalog }
    guard let header = try? JSONDecoder().decode(Header.self, from: data) else {
      throw CatalogError.unsupportedSchemaVersion(nil)
    }
    guard header.schemaVersion == supportedSchemaVersion else {
      throw CatalogError.unsupportedSchemaVersion(header.schemaVersion)
    }

    guard let rawIngredients = object["ingredients"] as? [Any],
      let entries = object["recipes"] as? [Any]
    else {
      throw CatalogError.malformedCatalog
    }

    // Ingredients first: recipe lines resolve against whatever survived.
    let liquors = decodeLiquors(object["liquors"])
    let (ingredients, ingredientSkips) = decodeIngredients(
      rawIngredients, liquorNames: Set(liquors.map { Array($0.name.unicodeScalars) })
    )
    let decoded = decodeRecipes(entries, knownIngredients: Set(ingredients.map(\.id)))
    return CatalogLoadResult(
      recipes: decoded.recipes, skips: decoded.skips, ingredients: ingredients,
      ingredientSkips: ingredientSkips, droppedAlternatives: decoded.dropped, liquors: liquors
    )
  }

  /// A mistake in a liquor is never reported and never costs a drink: a bad entry is left out, and
  /// so is a second of the same name (CAT-076).
  private static func decodeLiquors(_ value: Any?) -> [Liquor] {
    var liquors: [Liquor] = []
    var seen: Set<[Unicode.Scalar]> = []
    for entry in value as? [Any] ?? [] {
      guard let dict = entry as? [String: Any], let name = try? nonEmptyString(dict, "name"),
        seen.insert(Array(name.unicodeScalars)).inserted
      else { continue }
      let color = (dict["color"] as? String).flatMap(rgb) ?? Look.default.color
      liquors.append(Liquor(name: name, color: color))
    }
    return liquors
  }

  /// `liquorNames` holds Unicode scalars, because names match exactly and `String` equality takes
  /// differently composed names as equal (CAT-076).
  private static func decodeIngredients(
    _ entries: [Any], liquorNames: Set<[Unicode.Scalar]>
  ) -> ([Ingredient], [IngredientSkipRecord]) {
    var ingredients: [Ingredient] = []
    var skips: [IngredientSkipRecord] = []
    var seenIds: Set<UUID> = []
    var seenNames: Set<String> = []

    for (index, entry) in entries.enumerated() {
      var failures: [Failure] = []
      let (ingredient, normalizedName) = decodeIngredient(
        entry, seenIds: seenIds, seenNames: seenNames, liquorNames: liquorNames, failures: &failures
      )
      if failures.isEmpty, let ingredient, let normalizedName {
        // Only an entry that loads reserves its id and name.
        seenIds.insert(ingredient.id)
        seenNames.insert(normalizedName)
        ingredients.append(ingredient)
      } else {
        let (fields, reason) = summarize(failures)
        skips.append(
          IngredientSkipRecord(index: index, ingredientId: entryId(entry), field: fields, reason: reason)
        )
      }
    }
    return (ingredients, skips)
  }

  private struct DecodedRecipes {
    var recipes: [Recipe]
    var skips: [SkipRecord]
    var dropped: [DroppedAlternatives]
  }

  private static func decodeRecipes(_ entries: [Any], knownIngredients: Set<UUID>) -> DecodedRecipes {
    var recipes: [Recipe] = []
    var dropped: [DroppedAlternatives] = []
    var skips: [SkipRecord] = []
    var seen: Set<UUID> = []

    for (index, entry) in entries.enumerated() {
      var failures: [Failure] = []
      let recipe = decodeRecipe(
        entry, knownIngredients: knownIngredients, seen: seen, failures: &failures
      )
      if failures.isEmpty, let recipe {
        seen.insert(recipe.id)  // Only an entry that loads reserves its id.
        recipes.append(recipe)
        dropped += droppedAlternatives(entry, at: index, recipeId: recipe.id)
      } else {
        let (fields, reason) = summarize(failures)
        skips.append(SkipRecord(index: index, recipeId: entryId(entry), field: fields, reason: reason))
      }
    }
    return DecodedRecipes(recipes: recipes, skips: skips, dropped: dropped)
  }

  /// The entry's id for a skip report, if it has a readable one.
  private static func entryId(_ entry: Any) -> UUID? {
    ((entry as? [String: Any])?["id"] as? String).flatMap(UUID.init(uuidString:))
  }

  /// Plain `sorted()` is code-point order, not a locale collator: `[10]` sorts before `[2]`,
  /// on purpose, and identically to Kotlin (CAT-019).
  private static func summarize(_ failures: [Failure]) -> ([String], String) {
    let fields = Set(failures.map(\.field)).sorted()
    let reason = fields.first.flatMap { first in failures.first { $0.field == first }?.reason }
    return (fields, reason ?? "unexpected error")
  }

  // MARK: - Entry validation (CAT-028 to CAT-044: ingredients, recipes, lines and sources)

  /// Checks every independently checkable field and appends each failure. Returns the
  /// recipe only when nothing failed.
  private static func decodeRecipe(
    _ entry: Any, knownIngredients: Set<UUID>, seen: Set<UUID>, failures: inout [Failure]
  ) -> Recipe? {
    guard let dict = entry as? [String: Any] else {
      failures.append(Failure(field: "recipe", reason: "entry is not an object"))
      return nil
    }
    func check<T>(_ body: () throws -> T) -> T? {
      do { return try body() } catch let failure as Failure {
        failures.append(failure)
      } catch {
        failures.append(Failure(field: "recipe", reason: "unexpected error"))
      }
      return nil
    }
    let id = check { try uuid(dict, "id") }
    if let id, seen.contains(id) {
      failures.append(Failure(field: "id", reason: "duplicate id within catalog"))
    }
    let name = check { try nonEmptyString(dict, "name") }
    let descriptor = check { try nonEmptyString(dict, "descriptor") }
    let source = decodeSource(dict, failures: &failures)

    let lines = decodeLines(dict, knownIngredients: knownIngredients, failures: &failures)
    let steps = decodeSteps(dict, failures: &failures)

    let updatedAt = check { try date(dict, "updatedAt", nullable: false) }
    let deletedAt = check { try date(dict, "deletedAt", nullable: true) }
    let ownerId = check { try optionalUUID(dict, "ownerId") }
    let look = decodeLook(dict, failures: &failures)

    guard failures.isEmpty, let id, let name, let descriptor, let look else { return nil }
    return Recipe(
      id: id, name: name, descriptor: descriptor, source: source, ingredients: lines,
      steps: steps, updatedAt: (updatedAt ?? nil) ?? .distantPast, deletedAt: deletedAt ?? nil,
      ownerId: ownerId ?? nil, look: look
    )
  }

  /// An absent or null `source` means none and is no fault. `nil` is also returned for a faulty
  /// one, which `failures` then records. A `source` that is not an object is reported alone:
  /// there is nothing inside to examine.
  private static func decodeSource(_ dict: [String: Any], failures: inout [Failure]) -> RecipeSource? {
    guard let value = dict["source"], !(value is NSNull) else { return nil }
    guard let source = value as? [String: Any] else {
      failures.append(Failure(field: "source", reason: "must be an object"))
      return nil
    }
    let failuresBefore = failures.count
    func check<T>(_ body: () throws -> T?) -> T? {
      do { return try body() } catch let failure as Failure {
        failures.append(Failure(field: "source.\(failure.field)", reason: failure.reason))
      } catch {
        failures.append(Failure(field: "source", reason: "unexpected error"))
      }
      return nil
    }
    let name = check { try nonEmptyString(source, "name") }
    let edition = check { try optionalNonEmptyString(source, "edition") }
    let collection = check { try optionalNonEmptyString(source, "collection") }
    let url = check { try optionalWebAddress(source, "url") }
    guard failures.count == failuresBefore, let name else { return nil }
    return RecipeSource(name: name, edition: edition, collection: collection, url: url)
  }

  private static func decodeSteps(_ dict: [String: Any], failures: inout [Failure]) -> [String] {
    guard let rawSteps = dict["steps"] as? [Any] else {
      failures.append(Failure(field: "steps", reason: "must be an array"))
      return []
    }
    var steps: [String] = []
    for (index, raw) in rawSteps.enumerated() {
      if let step = raw as? String, !step.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
        steps.append(step)
      } else {
        failures.append(Failure(field: "steps[\(index)]", reason: "must be a non-empty string"))
      }
    }
    return steps
  }

  /// Duplicates are checked against loaded entries only, and accumulate with other faults.
  private static func decodeIngredient(
    _ entry: Any,
    seenIds: Set<UUID>,
    seenNames: Set<String>,
    liquorNames: Set<[Unicode.Scalar]>,
    failures: inout [Failure]
  ) -> (Ingredient?, String?) {
    guard let dict = entry as? [String: Any] else {
      failures.append(Failure(field: "ingredient", reason: "entry is not an object"))
      return (nil, nil)
    }
    var id: UUID?
    var name: String?
    do { id = try uuid(dict, "id") } catch let failure as Failure { failures.append(failure) } catch {}
    do { name = try nonEmptyString(dict, "name") } catch let failure as Failure { failures.append(failure) } catch {}
    if let id, seenIds.contains(id) {
      failures.append(Failure(field: "id", reason: "duplicate id within catalog"))
    }
    let normalized = name.map(normalizeIngredientName)
    if let normalized, seenNames.contains(normalized) {
      failures.append(Failure(field: "name", reason: "duplicate name after normalisation"))
    }
    // No coercion: an unknown category skips the ingredient rather than becoming `other`.
    var category: IngredientCategory?
    if let raw = dict["category"] as? String, let known = IngredientCategory(rawValue: raw) {
      category = known
    } else {
      failures.append(
        Failure(field: "category", reason: "not one of the eight known categories")
      )
    }
    // Absent means the default look's color; present, even as null, it must be a color (CAT-071).
    let color = dict["color"].map { ($0 as? String).flatMap(rgb) } ?? Look.default.color
    if color == nil {
      failures.append(Failure(field: "color", reason: "must be # and six hex digits"))
    }
    guard let id, let name, let category, let color else { return (nil, nil) }
    let liquor = (dict["liquor"] as? String).flatMap {
      liquorNames.contains(Array($0.unicodeScalars)) ? $0 : nil
    }
    let ingredient = Ingredient(
      id: id, name: name, category: category, color: color, alwaysOwned: isTrue(dict["alwaysOwned"]),
      liquor: liquor
    )
    return (ingredient, normalized)
  }
}

// MARK: - Field readers

extension CatalogDecoder {
  private static func nonEmptyString(_ dict: [String: Any], _ key: String) throws -> String {
    guard let value = dict[key] as? String,
      !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    else {
      throw Failure(field: key, reason: "must be a non-empty string")
    }
    return value
  }

  /// An absent or null key means none. Present otherwise, it must be a non-blank string.
  private static func optionalNonEmptyString(_ dict: [String: Any], _ key: String) throws -> String? {
    guard let value = dict[key], !(value is NSNull) else { return nil }
    return try nonEmptyString(dict, key)
  }

  /// An absent or null key means none. Present otherwise, it must be a *web address*
  /// (CAT-044): the area spec's pattern decides, not `URL`, which is more lenient.
  private static func optionalWebAddress(_ dict: [String: Any], _ key: String) throws -> URL? {
    guard let value = dict[key], !(value is NSNull) else { return nil }
    // `wholeMatch`, so there is no `$` to let a trailing line break through. By Unicode scalar,
    // so the ASCII classes mean the same here as on Android.
    let pattern = #/https://[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+([/?#]([A-Za-z0-9._~:/?#@!$&'()*+,;=-]|%[0-9A-Fa-f]{2})*)?/#
      .matchingSemantics(.unicodeScalar)
    guard let string = value as? String, string.wholeMatch(of: pattern) != nil,
      let url = URL(string: string)
    else {
      throw Failure(field: key, reason: "must be an https web address")
    }
    return url
  }

  private static func uuid(_ dict: [String: Any], _ key: String) throws -> UUID {
    guard let value = dict[key] as? String, let id = UUID(uuidString: value) else {
      throw Failure(field: key, reason: "must be a UUID string")
    }
    return id
  }

  private static func optionalUUID(_ dict: [String: Any], _ key: String) throws -> UUID? {
    guard let value = dict[key] else {
      throw Failure(field: key, reason: "key is missing")
    }
    if value is NSNull { return nil }
    guard let string = value as? String, let id = UUID(uuidString: string) else {
      throw Failure(field: key, reason: "must be a UUID string or null")
    }
    return id
  }

  private static func date(_ dict: [String: Any], _ key: String, nullable: Bool) throws -> Date? {
    guard let value = dict[key] else {
      throw Failure(field: key, reason: "key is missing")
    }
    if value is NSNull {
      if nullable { return nil }
      throw Failure(field: key, reason: "must not be null")
    }
    guard let string = value as? String, let parsed = parseISO8601(string) else {
      throw Failure(field: key, reason: "must be an ISO 8601 timestamp")
    }
    return parsed
  }

  private static func parseISO8601(_ string: String) -> Date? {
    let plain = ISO8601DateFormatter()
    plain.formatOptions = [.withInternetDateTime]
    if let date = plain.date(from: string) { return date }
    let fractional = ISO8601DateFormatter()
    fractional.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
    return fractional.date(from: string)
  }
}
