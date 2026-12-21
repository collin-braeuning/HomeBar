package com.homebar.pantry

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Stored shape of `data-model.md#pantryrecord`. Referenced only inside this package: no entity
 * and no DAO crosses [PantryRepository] (contracts/pantry.md, "The boundary").
 *
 * Timestamps are epoch milliseconds UTC. Identifiers are lower-case UUID strings, the canonical
 * form (catalog-format-v2.md, "Identifier comparison").
 */
@Entity(tableName = "pantry", indices = [Index("ownerId", "ingredientId")])
internal data class PantryEntity(
  @PrimaryKey val id: String,
  val ingredientId: String,
  val ownerId: String,
  val updatedAt: Long,
  /** Null means owned. Non-null means the person unmarked it; the row is kept (FR-019). */
  val deletedAt: Long?,
)

/** What may leave the store: a plain value, never the entity. */
data class PantryRecordValue(
  val id: String,
  val ingredientId: String,
  val ownerId: String,
  val updatedAt: Long,
  val deletedAt: Long?,
)
