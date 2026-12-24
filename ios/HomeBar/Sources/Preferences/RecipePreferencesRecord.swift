import Foundation
import SwiftData

/// Stored shape of `specs/008-recipe-options/data-model.md`, "User data". Referenced only inside
/// `Sources/Preferences/`: no `@Model` instance crosses `RecipePreferencesClient`.
@Model
final class FavoriteRecord {
  #Index<FavoriteRecord>([\.ownerID, \.recipeID])

  @Attribute(.unique) var id: UUID
  var recipeID: UUID
  var ownerID: UUID
  var updatedAt: Date
  /// `nil` means a favorite. Non-nil means it no longer is; the row is kept.
  var deletedAt: Date?

  init(id: UUID = UUID(), recipeID: UUID, ownerID: UUID, updatedAt: Date, deletedAt: Date? = nil) {
    self.id = id
    self.recipeID = recipeID
    self.ownerID = ownerID
    self.updatedAt = updatedAt
    self.deletedAt = deletedAt
  }
}

/// One per owner: the unit is a setting of the person, not of a recipe.
@Model
final class UnitPreferenceRecord {
  #Index<UnitPreferenceRecord>([\.ownerID])

  @Attribute(.unique) var id: UUID
  var ownerID: UUID
  /// A `DisplayUnit` raw value. A string, so a value this build does not know survives unread.
  var unit: String
  var updatedAt: Date
  /// Always `nil` for now; reserved for sync and a later reset.
  var deletedAt: Date?

  init(id: UUID = UUID(), ownerID: UUID, unit: String, updatedAt: Date, deletedAt: Date? = nil) {
    self.id = id
    self.ownerID = ownerID
    self.unit = unit
    self.updatedAt = updatedAt
    self.deletedAt = deletedAt
  }
}

/// What may leave the store: plain values, never the models.
struct FavoriteValue: Equatable, Sendable {
  var id: UUID
  var recipeID: UUID
  var ownerID: UUID
  var updatedAt: Date
  var deletedAt: Date?
}

struct UnitPreferenceValue: Equatable, Sendable {
  var id: UUID
  var ownerID: UUID
  var unit: String
  var updatedAt: Date
  var deletedAt: Date?
}

/// Declared at version 1 from the first record, so a later change has a version to migrate from.
enum RecipePreferencesSchemaV1: VersionedSchema {
  static let versionIdentifier = Schema.Version(1, 0, 0)
  static var models: [any PersistentModel.Type] { [FavoriteRecord.self, UnitPreferenceRecord.self] }
}

enum RecipePreferencesMigrationPlan: SchemaMigrationPlan {
  static var schemas: [any VersionedSchema.Type] { [RecipePreferencesSchemaV1.self] }
  static var stages: [MigrationStage] { [] }
}
