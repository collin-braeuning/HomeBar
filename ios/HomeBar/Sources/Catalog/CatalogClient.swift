import Dependencies
import Foundation

/// Loads the bundled recipe catalog.
///
/// Catalog-level failures throw `CatalogError`. Entry-level failures are returned as
/// `SkipRecord`s inside the result (FR-019); this client does not log them.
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
    guard let url = Bundle.main.url(forResource: "recipes", withExtension: "json") else {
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

/// Pure decoding of the wire format in `contracts/recipes.schema.json`.
enum CatalogDecoder {
  private static let supportedSchemaVersion = 1

  private struct Header: Decodable {
    let schemaVersion: Int
  }

  private struct Failure: Error {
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

    // Refuse an unknown version before touching `recipes` (FR-017).
    guard object["schemaVersion"] != nil else { throw CatalogError.malformedCatalog }
    guard let header = try? JSONDecoder().decode(Header.self, from: data) else {
      throw CatalogError.unsupportedSchemaVersion(nil)
    }
    guard header.schemaVersion == supportedSchemaVersion else {
      throw CatalogError.unsupportedSchemaVersion(header.schemaVersion)
    }

    guard let entries = object["recipes"] as? [Any] else {
      throw CatalogError.malformedCatalog
    }

    var recipes: [Recipe] = []
    var skips: [SkipRecord] = []
    var seen: Set<UUID> = []

    for (index, entry) in entries.enumerated() {
      do {
        let recipe = try decodeRecipe(entry)
        guard seen.insert(recipe.id).inserted else {
          throw Failure(field: "id", reason: "duplicate id within catalog")
        }
        recipes.append(recipe)
      } catch let failure as Failure {
        let id = ((entry as? [String: Any])?["id"] as? String).flatMap(UUID.init(uuidString:))
        skips.append(
          SkipRecord(index: index, recipeId: id, field: failure.field, reason: failure.reason))
      } catch {
        skips.append(
          SkipRecord(index: index, recipeId: nil, field: "recipe", reason: "unexpected error"))
      }
    }
    return CatalogLoadResult(recipes: recipes, skips: skips)
  }

  // MARK: - Entry validation (data-model.md, Recipe and IngredientEntry)

  private static func decodeRecipe(_ entry: Any) throws -> Recipe {
    guard let dict = entry as? [String: Any] else {
      throw Failure(field: "recipe", reason: "entry is not an object")
    }
    let id = try uuid(dict, "id")
    let name = try nonEmptyString(dict, "name")
    let descriptor = try nonEmptyString(dict, "descriptor")

    guard let rawIngredients = dict["ingredients"] as? [Any], !rawIngredients.isEmpty else {
      throw Failure(field: "ingredients", reason: "must be an array with at least one entry")
    }
    let ingredients = try rawIngredients.enumerated().map {
      try decodeIngredient($0.offset, $0.element)
    }

    guard let rawSteps = dict["steps"] as? [Any] else {
      throw Failure(field: "steps", reason: "must be an array")
    }
    let steps = try rawSteps.enumerated().map { index, raw -> String in
      guard let step = raw as? String, !step.isEmpty else {
        throw Failure(field: "steps[\(index)]", reason: "must be a non-empty string")
      }
      return step
    }

    let updatedAt = try date(dict, "updatedAt", nullable: false) ?? .distantPast
    let deletedAt = try date(dict, "deletedAt", nullable: true)
    let ownerId = try optionalUUID(dict, "ownerId")

    return Recipe(
      id: id, name: name, descriptor: descriptor, ingredients: ingredients,
      steps: steps, updatedAt: updatedAt, deletedAt: deletedAt, ownerId: ownerId)
  }

  /// Failures inside an ingredient name the exact path — `ingredients[2].measure`, not a
  /// bare `ingredients` — so a diagnostic points at the entry to fix. Android emits the
  /// same paths; the convention is part of the contract, not a platform detail.
  private static func decodeIngredient(
    _ index: Int, _ raw: Any
  ) throws -> IngredientEntry {
    let prefix = "ingredients[\(index)]"
    guard let dict = raw as? [String: Any] else {
      throw Failure(field: prefix, reason: "not an object")
    }
    guard let name = dict["name"] as? String, !name.isEmpty else {
      throw Failure(field: "\(prefix).name", reason: "must be a non-empty string")
    }
    // The schema requires the `measure` key on every entry; null is how a garnish says
    // "no measure". A missing key is malformed, not an implicit null.
    guard let measureValue = dict["measure"] else {
      throw Failure(field: "\(prefix).measure", reason: "key is missing")
    }
    if measureValue is NSNull { return IngredientEntry(name: name, measure: nil) }
    guard let measure = measureValue as? String, !measure.isEmpty else {
      throw Failure(field: "\(prefix).measure", reason: "must be a non-empty string or null")
    }
    return IngredientEntry(name: name, measure: measure)
  }

  private static func nonEmptyString(_ dict: [String: Any], _ key: String) throws -> String {
    guard let value = dict[key] as? String, !value.isEmpty else {
      throw Failure(field: key, reason: "must be a non-empty string")
    }
    return value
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
