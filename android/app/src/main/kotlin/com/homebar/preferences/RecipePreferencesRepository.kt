package com.homebar.preferences

import com.homebar.pantry.OwnerIdentity
import com.homebar.units.DisplayUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

/** What the person has saved about recipes. [unit] is null until they choose one. */
data class RecipePreferences(val favorites: Set<String> = emptySet(), val unit: DisplayUnit? = null)

/**
 * Saved favorites and the display unit, as the state layer sees them
 * (008 `contracts/recipe-preferences.md`, "The boundary"). Plain values only.
 */
interface RecipePreferencesRepository {
  /**
   * Emits the preferences now and after every change. A set is emitted as soon as it is called,
   * before it is saved, and stays if saving fails, so two screens showing the same thing agree in
   * the same frame.
   */
  fun observe(): Flow<RecipePreferences>

  /**
   * What [observe] shows right now, without suspending: null until the store has been read or
   * something has been set. A screen starts from this, so it never draws a default it is about to replace.
   */
  fun current(): RecipePreferences?

  suspend fun favorites(): Set<String>

  suspend fun unit(): DisplayUnit?

  /** Sets the desired state. Idempotent. Returns whether anything was written. */
  suspend fun setFavorite(recipeId: String, favorite: Boolean): Boolean

  /** Sets the unit for every recipe. Idempotent. Returns whether anything was written. */
  suspend fun setUnit(unit: DisplayUnit): Boolean
}

data class FavoriteRecordValue(
  val id: String,
  val recipeId: String,
  val ownerId: String,
  val updatedAt: Long,
  val deletedAt: Long?,
)

data class UnitRecordValue(
  val id: String,
  val ownerId: String,
  val unit: String,
  val updatedAt: Long,
  val deletedAt: Long?,
)

/**
 * Applies `data-model.md`'s transitions, one write at a time in the order they were asked for.
 *
 * What [observe] shows is what the database holds with every unsaved change laid over it: those in
 * flight and those whose write failed. A change leaves only when it is saved or a newer one of the
 * same thing replaces it, so no older value comes back while this object lives. A failed write is
 * not retried. While the database can't be read the changes are laid over empty preferences.
 *
 * A read that fails while observing is passed to [onObserveFailure] and does not end the
 * observation: it emits as soon as a later read succeeds.
 */
class RoomRecipePreferencesRepository internal constructor(
  private val dao: RecipePreferencesDao,
  private val owner: OwnerIdentity,
  private val onObserveFailure: (Throwable) -> Unit = {},
  private val now: () -> Long = System::currentTimeMillis,
) : RecipePreferencesRepository {
  /** One change not yet saved, in flight or failed. Compared by identity: each call is its own change. */
  private class Change(val key: String, val applyTo: (RecipePreferences) -> RecipePreferences)

  private val lock = Mutex()

  // Guards saved, pending and what is shown; never held across a suspension.
  private val guard = Any()
  private var saved: RecipePreferences? = null
  private val pending = LinkedHashMap<String, Change>()
  private val shown = MutableStateFlow<RecipePreferences?>(null)

  override fun observe(): Flow<RecipePreferences> = flow {
    // Only the first read needs the lock: a screen opened during a save must not wait for it.
    if (synchronized(guard) { saved } == null) {
      try {
        lock.withLock { load() }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Throwable) {
        onObserveFailure(e)
      }
    }
    emitAll(shown.filterNotNull())
  }

  override fun current(): RecipePreferences? = shown.value

  override suspend fun favorites(): Set<String> =
    dao.favorites(owner.ownerId()).filter { it.deletedAt == null }.mapTo(HashSet()) { it.recipeId }

  override suspend fun unit(): DisplayUnit? {
    val stored = unitRecord()?.takeIf { it.deletedAt == null }?.unit
    return DisplayUnit.entries.find { it.wire == stored }
  }

  override suspend fun setFavorite(recipeId: String, favorite: Boolean): Boolean {
    val id = recipeId.lowercase(Locale.ROOT)
    val change =
      Change(id) { it.copy(favorites = if (favorite) it.favorites + id else it.favorites - id) }
    return write(change) { writeFavorite(id, favorite) }
  }

  override suspend fun setUnit(unit: DisplayUnit): Boolean =
    write(Change(UNIT_KEY) { it.copy(unit = unit) }) { writeUnit(unit) }

  /**
   * Shows [change] at once, then saves it. Not cancellable: leaving the screen that asked must not
   * lose the choice.
   */
  private suspend fun write(change: Change, store: suspend () -> Boolean): Boolean {
    synchronized(guard) {
      pending[change.key] = change
      publish()
    }
    return withContext(NonCancellable) {
      lock.withLock {
        load()
        val written = store()
        // Only reached when the write worked: a failed change stays in pending.
        synchronized(guard) {
          saved = saved?.let(change.applyTo)
          if (pending[change.key] === change) pending.remove(change.key)
          publish()
        }
        written
      }
    }
  }

  /** Reads the database once; call with [lock] held. A failure leaves it to be tried again. */
  private suspend fun load() {
    if (synchronized(guard) { saved } != null) return
    val read = RecipePreferences(favorites(), unit())
    synchronized(guard) {
      saved = read
      publish()
    }
  }

  private fun publish() {
    // saved stays null until a read succeeds, so showing a change doesn't count as having read.
    if (saved == null && pending.isEmpty()) return
    val base = saved ?: RecipePreferences()
    shown.value = pending.values.fold(base) { shown, change -> change.applyTo(shown) }
  }

  private suspend fun writeFavorite(recipeId: String, favorite: Boolean): Boolean {
    val ownerId = owner.ownerId()
    val existing = dao.favorites(ownerId).filter { it.recipeId == recipeId }
    val record = existing.firstOrNull { it.deletedAt == null } ?: existing.firstOrNull()
    val stamp = now()
    when {
      record == null && favorite ->
        dao.insert(FavoriteEntity(UUID.randomUUID().toString(), recipeId, ownerId, stamp, null))

      record != null && favorite && record.deletedAt != null ->
        dao.update(record.copy(deletedAt = null, updatedAt = stamp)) // revival, never insert

      record != null && !favorite && record.deletedAt == null ->
        dao.update(record.copy(deletedAt = stamp, updatedAt = stamp))

      else -> return false // already in the requested state: no write, no bump
    }
    return true
  }

  private suspend fun writeUnit(unit: DisplayUnit): Boolean {
    val record = unitRecord()
    when {
      record == null ->
        dao.insert(UnitPreferenceEntity(UUID.randomUUID().toString(), owner.ownerId(), unit.wire, now(), null))

      // A soft-deleted record is revived, never joined by a second (contract row U7).
      record.deletedAt != null || record.unit != unit.wire ->
        dao.update(record.copy(unit = unit.wire, updatedAt = now(), deletedAt = null))

      else -> return false
    }
    return true
  }

  /** The owner's unit record, soft-deleted or not; a live one first. */
  private suspend fun unitRecord(): UnitPreferenceEntity? {
    val existing = dao.units(owner.ownerId())
    return existing.firstOrNull { it.deletedAt == null } ?: existing.firstOrNull()
  }

  /** Every favorite record for the current owner, removed ones included. For tests. */
  suspend fun favoriteRecords(): List<FavoriteRecordValue> = dao.favorites(owner.ownerId()).map {
    FavoriteRecordValue(it.id, it.recipeId, it.ownerId, it.updatedAt, it.deletedAt)
  }

  /** Every unit record for the current owner. For tests. */
  suspend fun unitRecords(): List<UnitRecordValue> = dao.units(owner.ownerId()).map {
    UnitRecordValue(it.id, it.ownerId, it.unit, it.updatedAt, it.deletedAt)
  }

  private companion object {
    // Recipe ids are UUIDs, so this can't collide with one.
    const val UNIT_KEY = "unit"
  }
}
