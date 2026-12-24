package com.homebar.preferences

import com.homebar.pantry.OwnerIdentity
import kotlinx.coroutines.CompletableDeferred

/**
 * A database in memory for tests that need no Robolectric. [writeFailure] makes every write throw;
 * each entry of [gates] holds one write until it is completed, or fails it.
 */
internal class FakeRecipePreferencesDao : RecipePreferencesDao {
  val favoriteRows = mutableListOf<FavoriteEntity>()
  val unitRows = mutableListOf<UnitPreferenceEntity>()

  /** One per write that reached the database, in order. */
  val writes = mutableListOf<String>()
  var readFailure: Throwable? = null
  var writeFailure: Throwable? = null
  val gates = ArrayDeque<CompletableDeferred<Unit>>()

  private suspend fun write(description: String) {
    writes += description
    gates.removeFirstOrNull()?.await()
    writeFailure?.let { throw it }
  }

  override suspend fun favorites(ownerId: String): List<FavoriteEntity> {
    readFailure?.let { throw it }
    return favoriteRows.filter { it.ownerId == ownerId }
  }

  override suspend fun units(ownerId: String): List<UnitPreferenceEntity> {
    readFailure?.let { throw it }
    return unitRows.filter { it.ownerId == ownerId }
  }

  override suspend fun insert(entity: FavoriteEntity) {
    write("favorite ${entity.recipeId}")
    favoriteRows += entity
  }

  override suspend fun update(entity: FavoriteEntity) {
    write("favorite ${entity.recipeId}")
    favoriteRows.replaceAll { if (it.id == entity.id) entity else it }
  }

  override suspend fun insert(entity: UnitPreferenceEntity) {
    write("unit ${entity.unit}")
    unitRows += entity
  }

  override suspend fun update(entity: UnitPreferenceEntity) {
    write("unit ${entity.unit}")
    unitRows.replaceAll { if (it.id == entity.id) entity else it }
  }
}

internal const val FAKE_OWNER = "00000000-0000-4000-8000-0000000000aa"

/** The real repository over [FakeRecipePreferencesDao], so presenter tests see its real behaviour. */
internal class FakeRecipePreferencesRepository private constructor(
  val dao: FakeRecipePreferencesDao,
  /** What the repository reported while observing. */
  val observeFailures: MutableList<Throwable>,
  private val repository: RecipePreferencesRepository,
) : RecipePreferencesRepository by repository {
  constructor(
    dao: FakeRecipePreferencesDao = FakeRecipePreferencesDao(),
    failures: MutableList<Throwable> = mutableListOf(),
  ) : this(
    dao,
    failures,
    RoomRecipePreferencesRepository(dao, OwnerIdentity { FAKE_OWNER }, onObserveFailure = { failures.add(it) }),
  )
}
