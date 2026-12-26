package com.homebar.pantry

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PantryDao {
  @Query("SELECT * FROM pantry WHERE ownerId = :ownerId AND ingredientId = :ingredientId")
  suspend fun forIngredient(ownerId: String, ingredientId: String): List<PantryEntity>

  /** Undeleted only: a soft-deleted record is not ownership (PAN-027, case `owned-excludes-deleted`). */
  @Query("SELECT ingredientId FROM pantry WHERE ownerId = :ownerId AND deletedAt IS NULL")
  fun observeOwned(ownerId: String): Flow<List<String>>

  @Query("SELECT ingredientId FROM pantry WHERE ownerId = :ownerId AND deletedAt IS NULL")
  suspend fun owned(ownerId: String): List<String>

  @Query("SELECT * FROM pantry WHERE ownerId = :ownerId")
  suspend fun records(ownerId: String): List<PantryEntity>

  @Query("SELECT * FROM pantry")
  suspend fun allRecords(): List<PantryEntity>

  @Insert suspend fun insert(entity: PantryEntity)

  @Update suspend fun update(entity: PantryEntity)
}
