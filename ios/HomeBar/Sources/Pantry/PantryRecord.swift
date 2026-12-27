import Foundation
import SwiftData

/// Stored shape of PAN-051 (specs/areas/pantry.md). Referenced only inside `Sources/Pantry/`: no
/// `@Model` instance crosses `PantryClient` (PAN-050; why: 002 research R4), so the rest of the app cannot depend on
/// SwiftData.
@Model
final class PantryRecord {
  @Attribute(.unique) var id: UUID
  var ingredientID: UUID
  var ownerID: UUID
  var updatedAt: Date
  /// `nil` means owned. Non-nil means the person unmarked it; the row is kept (PAN-052).
  var deletedAt: Date?

  init(id: UUID = UUID(), ingredientID: UUID, ownerID: UUID, updatedAt: Date, deletedAt: Date? = nil) {
    self.id = id
    self.ingredientID = ingredientID
    self.ownerID = ownerID
    self.updatedAt = updatedAt
    self.deletedAt = deletedAt
  }
}

/// What may leave the store: a plain value, never the model.
struct PantryRecordValue: Equatable, Sendable {
  var id: UUID
  var ingredientID: UUID
  var ownerID: UUID
  var updatedAt: Date
  var deletedAt: Date?
}

/// PAN-056 (why: 002 research R9): the schema is declared at version 1 from the first record, so a later change has
/// a version to migrate *from* and P9's round-trip fails loudly if one is forgotten.
enum PantrySchemaV1: VersionedSchema {
  static let versionIdentifier = Schema.Version(1, 0, 0)
  static var models: [any PersistentModel.Type] { [PantryRecord.self] }
}

enum PantryMigrationPlan: SchemaMigrationPlan {
  static var schemas: [any VersionedSchema.Type] { [PantrySchemaV1.self] }
  static var stages: [MigrationStage] { [] }
}
