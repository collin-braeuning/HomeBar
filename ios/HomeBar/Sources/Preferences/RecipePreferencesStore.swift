import Foundation
import SwiftData

/// Everything saved for one owner, as observers receive it.
struct RecipePreferencesSnapshot: Equatable, Sendable {
  var favorites: Set<UUID>
  /// `nil` when the person has never chosen one.
  var unit: DisplayUnit?
}

/// Owns its own container, apart from the pantry's, and implements the transitions of
/// `specs/008-recipe-options/data-model.md`. An actor, so writes cannot interleave, and observers
/// are told from inside it, so what they receive is in the order it was written.
@ModelActor
actor RecipePreferencesStore {
  typealias Report = @Sendable (_ operation: String, _ errorType: String) -> Void

  private struct Observer {
    var owner: UUID
    var continuation: AsyncStream<RecipePreferencesSnapshot>.Continuation
    var report: Report
  }

  private var observers: [UUID: Observer] = [:]
  /// Tokens whose stream ended before `subscribe` got here: the two arrive in separate tasks.
  private var endedEarly: Set<UUID> = []
  var observerCount: Int { observers.count }

  /// The recipe ids with an undeleted record for `owner`.
  func favorites(owner: UUID) throws -> Set<UUID> {
    let descriptor = FetchDescriptor<FavoriteRecord>(
      predicate: #Predicate { $0.ownerID == owner && $0.deletedAt == nil }
    )
    return Set(try modelContext.fetch(descriptor).map(\.recipeID))
  }

  /// `nil` if never chosen, or if the stored value is one this build does not know. Such a record
  /// is left as it is.
  func unit(owner: UUID) throws -> DisplayUnit? {
    try unitRecord(owner: owner).flatMap { $0.deletedAt == nil ? DisplayUnit(rawValue: $0.unit) : nil }
  }

  /// Sets the desired state rather than toggling. Returns whether anything was written.
  ///
  /// Throws `CancellationError` from a cancelled task. The check is here, inside the actor, because
  /// a superseded write is cancelled before its successor is made: if the successor gets in first,
  /// the older one sees that here and writes nothing.
  @discardableResult
  func setFavorite(_ recipeID: UUID, favorite: Bool, owner: UUID, now: Date) throws -> Bool {
    try Task.checkCancellation()
    let descriptor = FetchDescriptor<FavoriteRecord>(
      predicate: #Predicate { $0.recipeID == recipeID && $0.ownerID == owner }
    )
    let existing = try modelContext.fetch(descriptor)
    let record = existing.first { $0.deletedAt == nil } ?? existing.first

    switch (record, favorite) {
    case (nil, true):
      modelContext.insert(FavoriteRecord(recipeID: recipeID, ownerID: owner, updatedAt: now))
    case (let record?, true) where record.deletedAt != nil:
      record.deletedAt = nil  // revival, never a second record
      record.updatedAt = now
    case (let record?, false) where record.deletedAt == nil:
      record.deletedAt = now
      record.updatedAt = now
    default:
      return false
    }
    try save()
    publish(to: owner)
    return true
  }

  /// Returns whether anything was written. Choosing `oz` with nothing saved is a write: it is
  /// still a choice. A cancelled task writes nothing, as in `setFavorite`.
  @discardableResult
  func setUnit(_ unit: DisplayUnit, owner: UUID, now: Date) throws -> Bool {
    try Task.checkCancellation()
    if let record = try unitRecord(owner: owner) {
      guard record.unit != unit.rawValue || record.deletedAt != nil else { return false }
      record.unit = unit.rawValue
      record.deletedAt = nil
      record.updatedAt = now
    } else {
      modelContext.insert(UnitPreferenceRecord(ownerID: owner, unit: unit.rawValue, updatedAt: now))
    }
    try save()
    publish(to: owner)
    return true
  }

  /// Sends what is saved now, then again after every write. A read that fails is reported and
  /// sends nothing, so the observer keeps what it had.
  func subscribe(
    _ token: UUID,
    _ continuation: AsyncStream<RecipePreferencesSnapshot>.Continuation,
    owner: UUID,
    report: @escaping Report
  ) {
    guard endedEarly.remove(token) == nil else { return }
    let observer = Observer(owner: owner, continuation: continuation, report: report)
    observers[token] = observer
    send(to: observer, failingAs: "read")
  }

  func unsubscribe(_ token: UUID) {
    if observers.removeValue(forKey: token) == nil { endedEarly.insert(token) }
  }

  /// Every favorite record for `owner`, deleted ones included. For tests and diagnostics.
  func favoriteRecords(owner: UUID) throws -> [FavoriteValue] {
    let descriptor = FetchDescriptor<FavoriteRecord>(predicate: #Predicate { $0.ownerID == owner })
    return try modelContext.fetch(descriptor).map {
      FavoriteValue(
        id: $0.id, recipeID: $0.recipeID, ownerID: $0.ownerID, updatedAt: $0.updatedAt,
        deletedAt: $0.deletedAt
      )
    }
  }

  /// Every unit record for `owner`. For tests and diagnostics.
  func unitRecords(owner: UUID) throws -> [UnitPreferenceValue] {
    let descriptor = FetchDescriptor<UnitPreferenceRecord>(predicate: #Predicate { $0.ownerID == owner })
    return try modelContext.fetch(descriptor).map {
      UnitPreferenceValue(
        id: $0.id, ownerID: $0.ownerID, unit: $0.unit, updatedAt: $0.updatedAt, deletedAt: $0.deletedAt
      )
    }
  }

  /// Writes a record as given, past the transitions. For tests of stored states no transition makes.
  func insertUnitRecord(_ value: UnitPreferenceValue) throws {
    modelContext.insert(
      UnitPreferenceRecord(
        id: value.id, ownerID: value.ownerID, unit: value.unit, updatedAt: value.updatedAt,
        deletedAt: value.deletedAt
      )
    )
    try save()
  }

  static func container(at url: URL? = nil) throws -> ModelContainer {
    let configuration =
      url.map { ModelConfiguration(url: $0) } ?? ModelConfiguration(isStoredInMemoryOnly: true)
    return try ModelContainer(
      for: Schema(versionedSchema: RecipePreferencesSchemaV1.self),
      migrationPlan: RecipePreferencesMigrationPlan.self, configurations: configuration
    )
  }

  private func unitRecord(owner: UUID) throws -> UnitPreferenceRecord? {
    let descriptor = FetchDescriptor<UnitPreferenceRecord>(predicate: #Predicate { $0.ownerID == owner })
    return try modelContext.fetch(descriptor).first
  }

  /// A failed write must not stay staged, where the next successful save would commit it.
  private func save() throws {
    do {
      try modelContext.save()
    } catch {
      modelContext.rollback()
      throw error
    }
  }

  /// The write has already landed, so a failed read here is not a failed write.
  private func publish(to owner: UUID) {
    for observer in observers.values where observer.owner == owner {
      send(to: observer, failingAs: "observe")
    }
  }

  private func send(to observer: Observer, failingAs operation: String) {
    do {
      observer.continuation.yield(
        RecipePreferencesSnapshot(
          favorites: try favorites(owner: observer.owner), unit: try unit(owner: observer.owner)
        )
      )
    } catch {
      observer.report(operation, String(describing: type(of: error)))
    }
  }
}
