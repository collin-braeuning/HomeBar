package com.homebar.pantry

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Stored shape of a pantry record (PAN-051). Referenced only inside this package: no entity
 * and no DAO crosses [PantryRepository] (PAN-050).
 *
 * Timestamps are epoch milliseconds UTC. Identifiers are lower-case UUID strings, the canonical
 * form (CAT-026).
 */
@Entity(tableName = "pantry", indices = [Index("ownerId", "ingredientId")])
internal data class PantryEntity(
  @PrimaryKey val id: String,
  val ingredientId: String,
  val ownerId: String,
  val updatedAt: Long,
  /** Null means owned. Non-null means the person unmarked it; the row is kept (PAN-052). */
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
