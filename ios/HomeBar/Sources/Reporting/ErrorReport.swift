/// What goes out when something goes wrong without a crash (SHL-037): a name and details, both from
/// fixed lists. There is no free text, so nothing a person entered, owns or chose can be in one
/// (SHL-039). The table is in specs/contracts/diagnostics.md.
struct ErrorReport: Equatable, Sendable {
  enum Detail: Equatable, Sendable {
    case number(Int)
    case text(String)
  }

  let name: String
  var details: [String: Detail] = [:]
}

extension ErrorReport {
  static func recipeSkipped(_ skip: SkipRecord) -> ErrorReport {
    skipped("recipe-skipped", index: skip.index, field: skip.field)
  }

  static func ingredientSkipped(_ skip: IngredientSkipRecord) -> ErrorReport {
    skipped("ingredient-skipped", index: skip.index, field: skip.field)
  }

  static func alternativesDropped(_ dropped: DroppedAlternatives) -> ErrorReport {
    ErrorReport(
      name: "alternatives-dropped",
      details: [
        "index": .number(dropped.index), "field": .text(dropped.field), "count": .number(dropped.count)
      ]
    )
  }

  static func catalogFailed(_ failure: CatalogError) -> ErrorReport {
    var report = ErrorReport(name: "catalog-failed.\(failure.cause)")
    if let version = failure.version { report.details["version"] = .number(version) }
    return report
  }

  static func drawingsFailed(_ failure: Drawings.Failure) -> ErrorReport {
    let cause =
      switch failure {
      case .notFound: "not-found"
      case .notJSON: "not-json"
      case .unknownVersion: "unknown-version"
      case .badContents: "bad-contents"
      }
    return ErrorReport(name: "drawings-failed.\(cause)")
  }

  static func pantryStoreFailed(_ operation: StoreOperation, error: String) -> ErrorReport {
    ErrorReport(name: "pantry-store-failed.\(operation.rawValue)", details: ["error": .text(error)])
  }

  static func preferencesStoreFailed(_ operation: StoreOperation, error: String) -> ErrorReport {
    ErrorReport(name: "preferences-store-failed.\(operation.rawValue)", details: ["error": .text(error)])
  }

  private static func skipped(_ name: String, index: Int, field: [String]) -> ErrorReport {
    ErrorReport(
      name: name, details: ["index": .number(index), "field": .text(field.joined(separator: ","))]
    )
  }
}
