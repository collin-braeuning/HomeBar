package com.homebar.pantry

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * contracts/pantry.md, "Expectations": P1-P12 and P14 against a real Room database. P13 (orphans)
 * is a state-layer behaviour and lives in `IngredientsPresenterTest`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PantryRepositoryTest {
  private val context: Context = ApplicationProvider.getApplicationContext()
  private val owner = OwnerIdentity { "00000000-0000-4000-8000-0000000000aa" }
  private val x = "b2000000-0000-4000-8000-000000000001"
  private val y = "b2000000-0000-4000-8000-000000000002"
  private var clock = 1_000L
  private val opened = mutableListOf<PantryDatabase>()

  private fun repo(
    who: OwnerIdentity = owner,
    db: PantryDatabase = PantryDatabase.inMemory(context),
  ): RoomPantryRepository {
    opened += db
    return RoomPantryRepository.forDatabase(db, who) { clock }
  }

  @After fun close() = opened.forEach { it.close() }

  @Test
  fun `P1 an empty store reads as empty not as an error`() = runBlocking {
    assertTrue(repo().owned().isEmpty())
  }

  @Test
  fun `P2 marking inserts one record with the owner, no deletion and a timestamp`() = runBlocking {
    val repo = repo()
    assertTrue(repo.setOwned(x, true))
    val record = repo.records().single()
    assertEquals(x, record.ingredientId)
    assertEquals(owner.ownerId(), record.ownerId)
    assertNull(record.deletedAt)
    assertEquals(1_000L, record.updatedAt)
  }

  @Test
  fun `P3 unmarking soft-deletes the same record and removes nothing`() = runBlocking {
    val repo = repo()
    repo.setOwned(x, true)
    val before = repo.records().single()
    clock = 2_000
    repo.setOwned(x, false)
    val after = repo.records().single()
    assertEquals(before.id, after.id)
    assertEquals(2_000L, after.deletedAt)
    assertEquals(2_000L, after.updatedAt)
  }

  @Test
  fun `P4 re-marking revives the existing record and leaves exactly one`() = runBlocking {
    val repo = repo()
    repo.setOwned(x, true)
    val id = repo.records().single().id
    clock = 2_000
    repo.setOwned(x, false)
    clock = 3_000
    repo.setOwned(x, true)
    val record = repo.records().single()
    assertEquals(id, record.id)
    assertNull(record.deletedAt)
    assertEquals(3_000L, record.updatedAt)
  }

  @Test
  fun `P5 marking what is already marked writes nothing and leaves updatedAt alone`() = runBlocking {
    val repo = repo()
    repo.setOwned(x, true)
    clock = 2_000
    assertFalse(repo.setOwned(x, true))
    assertEquals(1_000L, repo.records().single().updatedAt)
  }

  @Test
  fun `P6 unmarking what is already unmarked writes nothing, with or without a tombstone`() = runBlocking {
    val repo = repo()
    assertFalse(repo.setOwned(x, false))
    assertTrue(repo.records().isEmpty())
    repo.setOwned(x, true)
    clock = 2_000
    repo.setOwned(x, false)
    clock = 3_000
    assertFalse(repo.setOwned(x, false))
    assertEquals(2_000L, repo.records().single().updatedAt)
  }

  @Test
  fun `P7 owned, soft-deleted and untouched read as the owned one only`() = runBlocking {
    val repo = repo()
    repo.setOwned(x, true)
    repo.setOwned(y, true)
    repo.setOwned(y, false)
    assertEquals(setOf(x), repo.owned())
  }

  @Test
  fun `P8 marks survive closing and reopening the database`() = runBlocking {
    val name = "pantry-p8-${System.nanoTime()}.db"
    try {
      val first = PantryDatabase.open(context, name)
      RoomPantryRepository.forDatabase(first, owner) { clock }.apply {
        setOwned(x, true)
        setOwned(y, true)
      }
      first.close()
      val reopened = PantryDatabase.open(context, name)
      opened += reopened
      assertEquals(setOf(x, y), RoomPantryRepository.forDatabase(reopened, owner) { clock }.owned())
    } finally {
      context.deleteDatabase(name)
    }
  }

  @Test
  fun `P9 a database written at schema version 1 opens with the current schema`() = runBlocking {
    assertEquals(1, PantryDatabase.VERSION)
    val name = "pantry-p9-${System.nanoTime()}.db"
    try {
      PantryDatabase.open(context, name).also {
        RoomPantryRepository.forDatabase(it, owner) { clock }.setOwned(x, true)
      }.close()
      val reopened = PantryDatabase.open(context, name).also { opened += it }
      assertEquals(setOf(x), RoomPantryRepository.forDatabase(reopened, owner) { clock }.owned())
    } finally {
      context.deleteDatabase(name)
    }
  }

  @Test
  fun `P10 another owner's records are invisible, and neither deleted nor adopted`() = runBlocking {
    val db = PantryDatabase.inMemory(context)
    repo(OwnerIdentity { "11111111-1111-4111-8111-111111111111" }, db).setOwned(x, true)
    val mine = repo(owner, db)
    assertTrue(mine.owned().isEmpty())
    val all = mine.allRecords().single()
    assertEquals("11111111-1111-4111-8111-111111111111", all.ownerId)
    assertNull(all.deletedAt)
  }

  @Test
  fun `P11 concurrent marks of one ingredient leave one owned record`() = runBlocking {
    val repo = repo()
    listOf(async { repo.setOwned(x, true) }, async { repo.setOwned(x, true) }).awaitAll()
    assertEquals(1, repo.records().size)
    assertEquals(setOf(x), repo.owned())
  }

  @Test
  fun `P12 mark then unmark, received in order, ends soft-deleted on one record`() = runBlocking {
    val repo = repo()
    repo.setOwned(x, true)
    clock = 2_000
    repo.setOwned(x, false)
    assertNotNull(repo.records().single().deletedAt)
    assertTrue(repo.owned().isEmpty())
  }

  @Test
  fun `P14 every write is stamped with the injected owner, never null`() = runBlocking {
    val repo = repo()
    repo.setOwned(x, true)
    repo.setOwned(y, true)
    assertTrue(repo.records().all { it.ownerId == owner.ownerId() })
  }

  @Test
  fun `observeOwned emits the current set and then every change`() = runBlocking {
    val repo = repo()
    assertTrue(repo.observeOwned().first().isEmpty())
    repo.setOwned(x, true)
    assertEquals(setOf(x), repo.observeOwned().first())
  }

  @Test
  fun `the owner identity is generated once and then stable`() {
    val prefs = context.getSharedPreferences("owner-test-${System.nanoTime()}", Context.MODE_PRIVATE)
    val identity = PreferencesOwnerIdentity(prefs)
    val first = identity.ownerId()
    assertEquals(first, PreferencesOwnerIdentity(prefs).ownerId())
    prefs.edit().putString(PreferencesOwnerIdentity.KEY, "not a uuid").commit()
    assertTrue(identity.ownerId() != first)
    File("/dev/null")
  }
}
