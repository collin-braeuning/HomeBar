import Foundation

/// The recipe lines of the format: version 3's keys, with the values `amount` and `unit` may hold
/// widened in version 5 and unchanged in version 6 (CAT-034 to CAT-042 in
/// specs/areas/catalog-format.md). Failures inside a line name the exact path,
/// `ingredients[2].amount` rather than a bare `ingredients`, so a diagnostic points at the entry to
/// fix. Android emits the same paths; the convention is CAT-022.
extension CatalogDecoder {
  /// The most alternatives a line has (CAT-075). `scripts/verify-references.py` reads this line.
  static let maxAlternatives = 2
  private static let maximumAmount = 10_000.0

  /// A missing or non-array `ingredients` leaves no lines to examine: report it alone.
  static func decodeLines(
    _ dict: [String: Any], knownIngredients: Set<UUID>, failures: inout [Failure]
  ) -> [RecipeIngredientLine] {
    guard let rawIngredients = dict["ingredients"] as? [Any], !rawIngredients.isEmpty else {
      failures.append(
        Failure(field: "ingredients", reason: "must be an array with at least one entry")
      )
      return []
    }
    var lines: [RecipeIngredientLine] = []
    for (index, raw) in rawIngredients.enumerated() {
      if let line = decodeLine(index, raw, knownIngredients: knownIngredients, failures: &failures) {
        lines.append(line)
      }
    }
    return lines
  }

  /// Checks every key of a line and appends each failure. Returns the line only when none did.
  private static func decodeLine(
    _ index: Int, _ raw: Any, knownIngredients: Set<UUID>, failures: inout [Failure]
  ) -> RecipeIngredientLine? {
    let prefix = "ingredients[\(index)]"
    guard let dict = raw as? [String: Any] else {
      failures.append(Failure(field: prefix, reason: "not an object"))
      return nil
    }
    let failuresBefore = failures.count
    func check<T>(_ body: () throws -> T?) -> T? {
      do { return try body() } catch let failure as Failure {
        failures.append(failure)
      } catch {
        failures.append(Failure(field: prefix, reason: "unexpected error"))
      }
      return nil
    }
    let ingredientId = check {
      try knownId(dict, at: "\(prefix).ingredientId", knownIngredients: knownIngredients)
    }
    // `unit` first: what `amount` may hold depends on it.
    let unit = check { try optionalUnit(dict, at: "\(prefix).unit") }
    // With an unknown unit, the rules that depend on the unit are skipped.
    let unknownUnit = unit == nil && isPresent(dict["unit"])
    let amountQuarters = check {
      let quarters = try optionalQuarters(dict, at: "\(prefix).amount")
      if let quarters, !unknownUnit {
        try checkFits(quarters, unit, at: "\(prefix).amount")
      }
      return quarters
    }
    let preparation = check { try optionalText(dict, "preparation", at: "\(prefix).preparation") }
    let brand = check { try optionalText(dict, "brand", at: "\(prefix).brand") }
    let alternatives = decodeAlternatives(
      dict, prefix: prefix, knownIngredients: knownIngredients, failures: &failures
    )
    // The version 2 key. Present at all, even as null, so a half-converted catalog is not read.
    if dict["measure"] != nil {
      failures.append(
        Failure(field: "\(prefix).measure", reason: "is the version 2 key; use amount and unit")
      )
    }
    guard failures.count == failuresBefore, let ingredientId else { return nil }
    return RecipeIngredientLine(
      ingredientId: ingredientId, amountQuarters: amountQuarters, unit: unit, preparation: preparation,
      optional: isTrue(dict["optional"]), brand: brand, alternatives: alternatives
    )
  }

  /// A line's alternatives (CAT-072). Absent and null mean none. Every bad item is reported, and the
  /// ones with a fault are left out, which only matters to the recipe that is skipped for them.
  private static func decodeAlternatives(
    _ line: [String: Any], prefix: String, knownIngredients: Set<UUID>, failures: inout [Failure]
  ) -> [LineChoice] {
    guard let value = line["alternatives"], !(value is NSNull) else { return [] }
    guard let items = value as? [Any] else {
      failures.append(Failure(field: "\(prefix).alternatives", reason: "must be a list"))
      return []
    }
    // Every id named so far, faulty entries included: naming one again is a repeat.
    var named = Set([uuid(line["ingredientId"])].compactMap { $0 })
    var alternatives: [LineChoice] = []
    // Entries past the limit are ignored, faults included; `droppedAlternatives` reports them.
    for (index, item) in items.prefix(maxAlternatives).enumerated() {
      let path = "\(prefix).alternatives[\(index)]"
      guard let dict = item as? [String: Any] else {
        failures.append(Failure(field: path, reason: "not an object"))
        continue
      }
      let failuresBefore = failures.count
      var ingredientId: UUID?
      var brand: String?
      do {
        ingredientId = try knownId(dict, at: "\(path).ingredientId", knownIngredients: knownIngredients)
      } catch let failure as Failure { failures.append(failure) } catch {}
      if let id = uuid(dict["ingredientId"]), !named.insert(id).inserted {
        failures.append(Failure(field: "\(path).ingredientId", reason: "the line already names it"))
      }
      do {
        brand = try optionalText(dict, "brand", at: "\(path).brand")
      } catch let failure as Failure { failures.append(failure) } catch {}
      if failures.count == failuresBefore, let ingredientId {
        alternatives.append(LineChoice(ingredientId: ingredientId, brand: brand))
      }
    }
    return alternatives
  }

  /// The lines of a recipe that loaded which had more alternatives than were read (CAT-075).
  static func droppedAlternatives(_ entry: Any, at position: Int, recipeId: UUID) -> [DroppedAlternatives] {
    let lines = (entry as? [String: Any])?["ingredients"] as? [Any] ?? []
    return lines.enumerated().compactMap { index, line in
      guard let items = (line as? [String: Any])?["alternatives"] as? [Any], items.count > maxAlternatives
      else { return nil }
      return DroppedAlternatives(
        index: position, recipeId: recipeId, field: "ingredients[\(index)].alternatives", count: items.count
      )
    }
  }

  private static func uuid(_ value: Any?) -> UUID? {
    (value as? String).flatMap(UUID.init(uuidString:))
  }

  private static func knownId(
    _ dict: [String: Any], at field: String, knownIngredients: Set<UUID>
  ) throws -> UUID {
    guard let id = uuid(dict["ingredientId"]),
      knownIngredients.contains(id)
    else {
      throw Failure(field: field, reason: "does not name an ingredient in the catalog")
    }
    return id
  }

  /// `JSONSerialization` bridges booleans and numbers to the same `NSNumber`, so `as? Int` reads
  /// `true` as 1 and `as? Bool` reads `1` as true. Only the Core Foundation type tells them apart.
  private static func isBoolean(_ value: Any) -> Bool {
    CFGetTypeID(value as CFTypeRef) == CFBooleanGetTypeID()
  }

  private static func isPresent(_ value: Any?) -> Bool {
    value != nil && !(value is NSNull)
  }

  /// A positive multiple of 0.25 up to 10000, held as quarters: `22.5` is 90, while `22.4`, `"60"`
  /// and `true` are faults. Every multiple of 0.25 is exact in binary, so the test is exact.
  private static func optionalQuarters(_ dict: [String: Any], at field: String) throws -> Int? {
    guard let value = dict["amount"], !(value is NSNull) else { return nil }
    if !isBoolean(value), let amount = (value as? NSNumber)?.doubleValue,
      amount > 0, amount <= maximumAmount, (amount * 4).rounded() == amount * 4 {
      return Int(amount * 4)
    }
    throw Failure(field: field, reason: "must be a multiple of 0.25 up to 10000, or null")
  }

  /// CAT-038's combination table, for a good amount beside a unit that is known or absent.
  private static func checkFits(_ quarters: Int, _ unit: LineUnit?, at field: String) throws {
    if unit?.forbidsAmount == true {
      throw Failure(field: field, reason: "must be absent with this unit")
    }
    if quarters % 4 != 0, unit?.allowsFraction != true {
      throw Failure(field: field, reason: "must be a whole number with this unit, or as a count")
    }
    // A volume is converted in half millilitres.
    if unit?.converts == true, quarters % 2 != 0 {
      throw Failure(field: field, reason: "must be a multiple of 0.5 in ml")
    }
  }

  /// A unit that needs an amount has one. Only an absent or null `amount` counts as none: a bad
  /// one is reported on its own path, not also here.
  private static func optionalUnit(_ dict: [String: Any], at field: String) throws -> LineUnit? {
    guard let value = dict["unit"], !(value is NSNull) else { return nil }
    guard let unit = (value as? String).flatMap(LineUnit.init(rawValue:)) else {
      let names = LineUnit.allCases.map(\.rawValue).joined(separator: ", ")
      throw Failure(field: field, reason: "must be one of \(names), or null")
    }
    if unit.requiresAmount, !isPresent(dict["amount"]) {
      throw Failure(field: field, reason: "needs an amount")
    }
    return unit
  }

  /// Whether `value` is a JSON `true`, as a line's `optional` and an ingredient's `alwaysOwned` must
  /// be. Anything else means no and is never a fault (CAT-041, CAT-074).
  static func isTrue(_ value: Any?) -> Bool {
    guard let value, isBoolean(value) else { return false }
    return value as? Bool == true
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
}
