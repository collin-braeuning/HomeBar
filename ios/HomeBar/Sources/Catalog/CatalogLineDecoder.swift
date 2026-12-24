import Foundation

/// The recipe lines of the v3 format. Failures inside a line name the exact path,
/// `ingredients[2].amount` rather than a bare `ingredients`, so a diagnostic points at the entry
/// to fix. Android emits the same paths; the convention is part of the contract.
extension CatalogDecoder {
  private static let amountRange = 1...10_000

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
    let amount = check { try optionalAmount(dict, at: "\(prefix).amount") }
    let unit = check { try optionalUnit(dict, at: "\(prefix).unit") }
    let preparation = check { try optionalText(dict, "preparation", at: "\(prefix).preparation") }
    let optional = check { try flag(dict, "optional", at: "\(prefix).optional") }
    // The version 2 key. Present at all, even as null, so a half-converted catalog is not read.
    if dict["measure"] != nil {
      failures.append(
        Failure(field: "\(prefix).measure", reason: "is the version 2 key; use amount and unit")
      )
    }
    guard failures.count == failuresBefore, let ingredientId, let optional else { return nil }
    return RecipeIngredientLine(
      ingredientId: ingredientId, amount: amount, unit: unit, preparation: preparation,
      optional: optional
    )
  }

  private static func knownId(
    _ dict: [String: Any], at field: String, knownIngredients: Set<UUID>
  ) throws -> UUID {
    guard let id = (dict["ingredientId"] as? String).flatMap(UUID.init(uuidString:)),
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

  /// A whole number in range: `60.0` is 60, while `2.5`, `"60"` and `true` are faults.
  private static func optionalAmount(_ dict: [String: Any], at field: String) throws -> Int? {
    guard let value = dict["amount"], !(value is NSNull) else { return nil }
    guard !isBoolean(value), let amount = value as? Int, amountRange.contains(amount) else {
      throw Failure(field: field, reason: "must be a whole number from 1 to 10000, or null")
    }
    return amount
  }

  /// A unit needs an amount. Only an absent or null `amount` counts as none: a bad one is
  /// reported on its own path, not also here.
  private static func optionalUnit(_ dict: [String: Any], at field: String) throws -> LineUnit? {
    guard let value = dict["unit"], !(value is NSNull) else { return nil }
    guard let unit = (value as? String).flatMap(LineUnit.init(rawValue:)) else {
      throw Failure(field: field, reason: "must be ml, dash or null")
    }
    if dict["amount"] == nil || dict["amount"] is NSNull {
      throw Failure(field: field, reason: "needs an amount")
    }
    return unit
  }

  /// Absent and null both mean `false`.
  private static func flag(_ dict: [String: Any], _ key: String, at field: String) throws -> Bool {
    guard let value = dict[key], !(value is NSNull) else { return false }
    guard isBoolean(value), let flag = value as? Bool else {
      throw Failure(field: field, reason: "must be true, false or null")
    }
    return flag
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
