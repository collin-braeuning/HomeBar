import Dependencies
import Foundation

/// Loads the bundled catalog: ingredients and the recipes that reference them.
///
/// Catalog-level failures throw `CatalogError`. Entry-level failures are returned as
/// `SkipRecord`s and `IngredientSkipRecord`s inside the result (FR-019, FR-023); this client does not log them.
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

/// Pure decoding of the wire format in `specs/002-ingredient-pantry/contracts/catalog-format-v2.md`.
enum CatalogDecoder {
  private static let supportedSchemaVersion = 2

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

    // Refuse an unknown version, including the now-refused 1, before touching either array.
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
    var ingredients: [Ingredient] = []
    var ingredientSkips: [IngredientSkipRecord] = []
    var seenIngredientIds: Set<UUID> = []
    var seenIngredientNames: Set<String> = []

    for (index, entry) in rawIngredients.enumerated() {
      let id = ((entry as? [String: Any])?["id"] as? String).flatMap(UUID.init(uuidString:))
      var failures: [Failure] = []
      let (ingredient, normalizedName) = decodeIngredient(
        entry, seenIds: seenIngredientIds, seenNames: seenIngredientNames, failures: &failures
      )
      if failures.isEmpty, let ingredient, let normalizedName {
        // Only an entry that loads reserves its id and name.
        seenIngredientIds.insert(ingredient.id)
        seenIngredientNames.insert(normalizedName)
        ingredients.append(ingredient)
      } else {
        let (fields, reason) = summarize(failures)
        ingredientSkips.append(
          IngredientSkipRecord(index: index, ingredientId: id, field: fields, reason: reason)
        )
      }
    }
    let knownIngredients = Set(ingredients.map(\.id))

    var recipes: [Recipe] = []
    var skips: [SkipRecord] = []
    var seen: Set<UUID> = []

    for (index, entry) in entries.enumerated() {
      let id = ((entry as? [String: Any])?["id"] as? String).flatMap(UUID.init(uuidString:))
      var failures: [Failure] = []
      let recipe = decodeRecipe(
        entry, knownIngredients: knownIngredients, seen: seen, failures: &failures
      )
      if failures.isEmpty, let recipe {
        seen.insert(recipe.id)  // Only an entry that loads reserves its id.
        recipes.append(recipe)
      } else {
        let (fields, reason) = summarize(failures)
        skips.append(SkipRecord(index: index, recipeId: id, field: fields, reason: reason))
      }
    }
    return CatalogLoadResult(
      recipes: recipes, skips: skips, ingredients: ingredients,
      ingredientSkips: ingredientSkips
    )
  }

  /// Plain `sorted()` is code-point order, not a locale collator: `[10]` sorts before `[2]`,
  /// on purpose, and identically to Kotlin (catalog-format-v2.md, Ordering).
  private static func summarize(_ failures: [Failure]) -> ([String], String) {
    let fields = Set(failures.map(\.field)).sorted()
    let reason = fields.first.flatMap { first in failures.first { $0.field == first }?.reason }
    return (fields, reason ?? "unexpected error")
  }

  // MARK: - Entry validation (data-model.md, Recipe, Ingredient and RecipeIngredientLine)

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

    // A missing or non-array `ingredients` leaves no lines to examine: report it alone.
    var lines: [RecipeIngredientLine] = []
    if let rawIngredients = dict["ingredients"] as? [Any], !rawIngredients.isEmpty {
      for (index, raw) in rawIngredients.enumerated() {
        if let line = decodeLine(
          index, raw, knownIngredients: knownIngredients, failures: &failures
        ) {
          lines.append(line)
        }
      }
    } else {
      failures.append(
        Failure(field: "ingredients", reason: "must be an array with at least one entry")
      )
    }

    var steps: [String] = []
    if let rawSteps = dict["steps"] as? [Any] {
      for (index, raw) in rawSteps.enumerated() {
        if let step = raw as? String,
          !step.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        {
          steps.append(step)
        } else {
          failures.append(
            Failure(field: "steps[\(index)]", reason: "must be a non-empty string")
          )
        }
      }
    } else {
      failures.append(Failure(field: "steps", reason: "must be an array"))
    }

    let updatedAt = check { try date(dict, "updatedAt", nullable: false) }
    let deletedAt = check { try date(dict, "deletedAt", nullable: true) }
    let ownerId = check { try optionalUUID(dict, "ownerId") }

    guard failures.isEmpty, let id, let name, let descriptor else { return nil }
    return Recipe(
      id: id, name: name, descriptor: descriptor, ingredients: lines,
      steps: steps, updatedAt: (updatedAt ?? nil) ?? .distantPast, deletedAt: deletedAt ?? nil,
      ownerId: ownerId ?? nil
    )
  }

  /// Duplicates are checked against loaded entries only, and accumulate with other faults.
  private static func decodeIngredient(
    _ entry: Any, seenIds: Set<UUID>, seenNames: Set<String>, failures: inout [Failure]
  ) -> (Ingredient?, String?) {
    guard let dict = entry as? [String: Any] else {
      failures.append(Failure(field: "ingredient", reason: "entry is not an object"))
      return (nil, nil)
    }
    var id: UUID?
    var name: String?
    do { id = try uuid(dict, "id") } catch let f as Failure { failures.append(f) } catch {}
    do { name = try nonEmptyString(dict, "name") } catch let f as Failure { failures.append(f) } catch {}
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
    guard let id, let name, let category else { return (nil, nil) }
    return (Ingredient(id: id, name: name, category: category), normalized)
  }

  /// Failures inside a line name the exact path — `ingredients[2].measure`, not a bare
  /// `ingredients` — so a diagnostic points at the entry to fix. Android emits the same
  /// paths; the convention is part of the contract, not a platform detail.
  private static func decodeLine(
    _ index: Int, _ raw: Any, knownIngredients: Set<UUID>, failures: inout [Failure]
  ) -> RecipeIngredientLine? {
    let prefix = "ingredients[\(index)]"
    guard let dict = raw as? [String: Any] else {
      failures.append(Failure(field: prefix, reason: "not an object"))
      return nil
    }
    var ok = true
    var ingredientId: UUID?
    if let idString = dict["ingredientId"] as? String, let parsed = UUID(uuidString: idString),
      knownIngredients.contains(parsed)
    {
      ingredientId = parsed
    } else {
      ok = false
      failures.append(
        Failure(
          field: "\(prefix).ingredientId", reason: "does not name an ingredient in the catalog"
        )
      )
    }
    // `measure` and `preparation` are optional in v2: absent and null both mean "none".
    // Present means a usable string.
    var measure: String?
    var preparation: String?
    do { measure = try optionalText(dict, "measure", at: "\(prefix).measure") } catch let f as Failure {
      ok = false
      failures.append(f)
    } catch {}
    do {
      preparation = try optionalText(dict, "preparation", at: "\(prefix).preparation")
    } catch let f as Failure {
      ok = false
      failures.append(f)
    } catch {}
    guard ok, let ingredientId else { return nil }
    return RecipeIngredientLine(
      ingredientId: ingredientId, measure: measure, preparation: preparation
    )
  }

  private static func optionalText(
    _ dict: [String: Any], _ key: String, at field: String
  ) throws -> String? {
    guard let value = dict[key], !(value is NSNull) else { return nil }
    guard let string = value as? String,
      !string.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    else {
      throw Failure(field: field, reason: "must be a non-empty string or null")
    }
    return string
  }

  private static func nonEmptyString(_ dict: [String: Any], _ key: String) throws -> String {
    guard let value = dict[key] as? String,
      !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    else {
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

/// A successful read, or the catalog-level failure.
typealias CatalogOutcome = Result<CatalogLoadResult, CatalogError>

/// The process's one catalog read (specs/002-ingredient-pantry/contracts/catalog-loading.md).
/// Every reader takes this; none calls `CatalogClient` or reports catalog problems itself.
struct SharedCatalog: Sendable {
  /// The kept outcome if the read has finished; `nil` otherwise. Never starts a read.
  var current: @Sendable () -> CatalogOutcome?
  /// The outcome. The first call reads and reports; every call returns the same value.
  var outcome: @Sendable () async -> CatalogOutcome
}

extension SharedCatalog {
  /// Memoising implementation over a pure client. Reports through `diagnostics` once
  /// (specs/002-ingredient-pantry/contracts/catalog-loading.md).
  static func loadingOnce(client: CatalogClient, diagnostics: DiagnosticsClient) -> SharedCatalog {
    let kept = LockIsolated<CatalogOutcome?>(nil)
    let once = OnceTask()
    return SharedCatalog(
      current: { kept.value },
      outcome: {
        await once.value {
          let outcome = readAndReport(client: client, diagnostics: diagnostics)
          // Kept only after the reports, so no reader sees an outcome ahead of its log.
          kept.setValue(outcome)
          return outcome
        }
      }
    )
  }

  private static func readAndReport(
    client: CatalogClient, diagnostics: DiagnosticsClient
  ) -> CatalogOutcome {
    do {
      let result = try client.load()
      // The decoder returns skips as data; reporting them is this load's job.
      for skip in result.ingredientSkips { diagnostics.recordIngredientSkip(skip) }
      for skip in result.skips { diagnostics.recordSkip(skip) }
      return .success(result)
    } catch {
      let failure = error as? CatalogError ?? .unreadable
      diagnostics.recordFailure(failure.diagnosticReason)
      return .failure(failure)
    }
  }

  /// Runs the first operation it is given and hands that one result to every caller.
  private actor OnceTask {
    private var task: Task<CatalogOutcome, Never>?

    func value(_ operation: @escaping @Sendable () -> CatalogOutcome) async -> CatalogOutcome {
      // Detached: the read is not isolated to this actor, and cancelling whoever asked first
      // does not cancel it.
      let task = self.task ?? Task.detached { operation() }
      self.task = task
      return await task.value
    }
  }
}

extension SharedCatalog: DependencyKey {
  static let liveValue = SharedCatalog.loadingOnce(client: .liveValue, diagnostics: .liveValue)

  /// Unimplemented, so a test that reaches the catalog without overriding this fails.
  static let testValue = SharedCatalog(
    current: unimplemented("SharedCatalog.current", placeholder: nil),
    outcome: unimplemented("SharedCatalog.outcome", placeholder: .failure(.unreadable))
  )
}

extension DependencyValues {
  var sharedCatalog: SharedCatalog {
    get { self[SharedCatalog.self] }
    set { self[SharedCatalog.self] = newValue }
  }
}
