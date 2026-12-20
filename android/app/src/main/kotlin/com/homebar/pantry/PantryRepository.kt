package com.homebar.pantry

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * The pantry as the state layer sees it (contracts/pantry.md, "The boundary"). Plain value types
 * only: no entity, no DAO. A state-layer test substitutes a fake without touching Room.
 */
interface PantryRepository {
  /** Emits the owned ingredient ids now, and again after every change. */
  fun observeOwned(): Flow<Set<String>>

  suspend fun owned(): Set<String>

  /** Sets the desired state. Idempotent. Returns whether anything was written. */
  suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean
}

/**
 * Implements every transition in `data-model.md#transitions`, including the two no-op rows that
 * must not bump `updatedAt` (P5, P6). A mutex serialises writes so the one-undeleted-record
 * invariant (FR-020) is enforced here, not by callers.
 */
class RoomPantryRepository internal constructor(
  private val dao: PantryDao,
  private val owner: OwnerIdentity,
  private val now: () -> Long = System::currentTimeMillis,
) : PantryRepository {
  private val lock = Mutex()

  override fun observeOwned(): Flow<Set<String>> =
    dao.observeOwned(owner.ownerId()).map { it.toSet() }.distinctUntilChanged()

  override suspend fun owned(): Set<String> = dao.owned(owner.ownerId()).toSet()

  override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean = lock.withLock {
    val ownerId = owner.ownerId()
    val existing = dao.forIngredient(ownerId, ingredientId)
    // At most one undeleted record can exist; prefer it, else revive any tombstone.
    val record = existing.firstOrNull { it.deletedAt == null } ?: existing.firstOrNull()
    val stamp = now()
    when {
      record == null && owned ->
        dao.insert(PantryEntity(UUID.randomUUID().toString(), ingredientId, ownerId, stamp, null))
      record != null && owned && record.deletedAt != null ->
        dao.update(record.copy(deletedAt = null, updatedAt = stamp)) // revival, never insert
      record != null && !owned && record.deletedAt == null ->
        dao.update(record.copy(deletedAt = stamp, updatedAt = stamp))
      else -> return@withLock false // already in the requested state: no write, no bump
    }
    true
  }

  /** Every record for the current owner, tombstones included. For tests and diagnostics. */
  suspend fun records(): List<PantryRecordValue> =
    dao.records(owner.ownerId()).map { it.toValue() }

  /** Every record regardless of owner. For the owner-isolation test (P10). */
  suspend fun allRecords(): List<PantryRecordValue> = dao.allRecords().map { it.toValue() }

  companion object {
    internal fun forDatabase(
      database: PantryDatabase,
      owner: OwnerIdentity,
      now: () -> Long = System::currentTimeMillis,
    ) = RoomPantryRepository(database.dao(), owner, now)
  }
}

private fun PantryEntity.toValue() = PantryRecordValue(id, ingredientId, ownerId, updatedAt, deletedAt)
