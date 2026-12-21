package com.homebar.pantry

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Research R9: the schema is declared at version 1 from the first record, so a later change has a
 * version to migrate *from* and P9's round-trip fails loudly if a migration is forgotten.
 * `exportSchema` stays off until there is a version 2 to diff against.
 */
@Database(entities = [PantryEntity::class], version = PantryDatabase.VERSION, exportSchema = false)
internal abstract class PantryDatabase : RoomDatabase() {
  abstract fun dao(): PantryDao

  companion object {
    const val VERSION = 1

    fun open(context: Context, name: String = "pantry.db"): PantryDatabase =
      Room.databaseBuilder(context, PantryDatabase::class.java, name).build()

    fun inMemory(context: Context): PantryDatabase =
      Room.inMemoryDatabaseBuilder(context, PantryDatabase::class.java)
        .allowMainThreadQueries()
        .build()
  }
}
