import Foundation
import SwiftData

/// Owns the container and implements every transition in `data-model.md#transitions`, including
/// the two no-op rows that must not bump `updatedAt` (P5, P6). An actor, so two writes cannot
/// interleave and the one-undeleted-record invariant (FR-020) is enforced here, not by callers.
@ModelActor
actor PantryStore {
  /// The ingredient ids with an undeleted record for `owner`. Another owner's records are
  /// invisible, not deleted and not adopted (P10).
  func owned(owner: UUID) throws -> Set<UUID> {
    let descriptor = FetchDescriptor<PantryRecord>(
      predicate: #Predicate { $0.ownerID == owner && $0.deletedAt == nil }
    )
    return Set(try modelContext.fetch(descriptor).map(\.ingredientID))
  }

  /// Sets the desired state rather than toggling, so a repeated call converges (P11).
  /// Returns whether anything was written.
  @discardableResult
  func setOwned(_ ingredientID: UUID, owned: Bool, owner: UUID, now: Date) throws -> Bool {
    let descriptor = FetchDescriptor<PantryRecord>(
      predicate: #Predicate { $0.ingredientID == ingredientID && $0.ownerID == owner }
    )
    let existing = try modelContext.fetch(descriptor)
    // At most one undeleted record can exist; prefer it, else revive any tombstone.
    let record = existing.first { $0.deletedAt == nil } ?? existing.first

    switch (record, owned) {
    case (nil, true):
      modelContext.insert(PantryRecord(ingredientID: ingredientID, ownerID: owner, updatedAt: now))
    case (let record?, true) where record.deletedAt != nil:
      record.deletedAt = nil  // revival, never insert (FR-020)
      record.updatedAt = now
    case (let record?, false) where record.deletedAt == nil:
      record.deletedAt = now
      record.updatedAt = now
    default:
      return false  // marking what is marked, or unmarking what is not: no write, no bump
    }
    do {
      try modelContext.save()
    } catch {
      // A failed write must not stay staged, where the next successful save would commit it
      // (contracts/pantry.md, "When the store fails").
      modelContext.rollback()
      throw error
    }
    return true
  }

  /// Every record for `owner`, tombstones included. For tests and diagnostics.
  func records(owner: UUID) throws -> [PantryRecordValue] {
    let descriptor = FetchDescriptor<PantryRecord>(predicate: #Predicate { $0.ownerID == owner })
    return try modelContext.fetch(descriptor).map {
      PantryRecordValue(
        id: $0.id, ingredientID: $0.ingredientID, ownerID: $0.ownerID, updatedAt: $0.updatedAt,
        deletedAt: $0.deletedAt
      )
    }
  }

  /// Every record regardless of owner. For the owner-isolation test (P10).
  func allRecords() throws -> [PantryRecordValue] {
    try modelContext.fetch(FetchDescriptor<PantryRecord>()).map {
      PantryRecordValue(
        id: $0.id, ingredientID: $0.ingredientID, ownerID: $0.ownerID, updatedAt: $0.updatedAt,
        deletedAt: $0.deletedAt
      )
    }
  }

  static func container(at url: URL? = nil) throws -> ModelContainer {
    let configuration =
      url.map { ModelConfiguration(url: $0) } ?? ModelConfiguration(isStoredInMemoryOnly: true)
    return try ModelContainer(
      for: Schema(versionedSchema: PantrySchemaV1.self), migrationPlan: PantryMigrationPlan.self,
      configurations: configuration
    )
  }
}
