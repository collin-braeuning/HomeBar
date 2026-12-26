package com.homebar.preferences

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update

// Stored shapes of REC-061. Referenced only inside this package: no entity and no DAO
// crosses [RecipePreferencesRepository]. Identifiers are lower-case UUID strings and timestamps
// epoch milliseconds UTC, as in the pantry.

@Entity(tableName = "favorites", indices = [Index("ownerId", "recipeId")])
internal data class FavoriteEntity(
  @PrimaryKey val id: String,
  val recipeId: String,
  val ownerId: String,
  val updatedAt: Long,
  /** Null means a favorite. Non-null means the person removed it; the row is kept. */
  val deletedAt: Long?,
)

@Entity(tableName = "unit_preference", indices = [Index("ownerId")])
internal data class UnitPreferenceEntity(
  @PrimaryKey val id: String,
  val ownerId: String,
  /** A display unit's wire name. A value this build doesn't know reads as none (U6). */
  val unit: String,
  val updatedAt: Long,
  /** Always null today; reserved for sync. */
  val deletedAt: Long?,
)

@Dao
internal interface RecipePreferencesDao {
  @Query("SELECT * FROM favorites WHERE ownerId = :ownerId")
  suspend fun favorites(ownerId: String): List<FavoriteEntity>

  @Query("SELECT * FROM unit_preference WHERE ownerId = :ownerId")
  suspend fun units(ownerId: String): List<UnitPreferenceEntity>

  @Insert suspend fun insert(entity: FavoriteEntity)

  @Update suspend fun update(entity: FavoriteEntity)

  @Insert suspend fun insert(entity: UnitPreferenceEntity)

  @Update suspend fun update(entity: UnitPreferenceEntity)
}

/**
 * Its own file and schema, separate from the pantry (REC-060; why: 008 research R4). Declared at version 1 from the
 * first record, so a later change has a version to migrate from.
 */
@Database(
  entities = [FavoriteEntity::class, UnitPreferenceEntity::class],
  version = RecipePreferencesDatabase.VERSION,
  exportSchema = false,
)
internal abstract class RecipePreferencesDatabase : RoomDatabase() {
  abstract fun dao(): RecipePreferencesDao

  companion object {
    const val VERSION = 1

    fun open(context: Context, name: String = "recipe-preferences.db"): RecipePreferencesDatabase =
      Room.databaseBuilder(context, RecipePreferencesDatabase::class.java, name).build()

    fun inMemory(context: Context): RecipePreferencesDatabase =
      Room.inMemoryDatabaseBuilder(context, RecipePreferencesDatabase::class.java)
        .allowMainThreadQueries()
        .build()
  }
}
