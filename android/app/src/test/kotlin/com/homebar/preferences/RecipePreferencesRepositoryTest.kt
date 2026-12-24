package com.homebar.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.homebar.catalog.CatalogLoadResult
import com.homebar.catalog.FixtureLoader
import com.homebar.pantry.OwnerIdentity
import com.homebar.units.DisplayUnit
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

/** `contracts/recipe-preferences.md`, rows F1-F7, U1-U7 and B1-B8, against a real Room database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecipePreferencesRepositoryTest {
  private val context: Context = ApplicationProvider.getApplicationContext()
  private val owner = OwnerIdentity { "00000000-0000-4000-8000-0000000000aa" }
  private val r = "c2000000-0000-4000-8000-000000000001"
  private val s = "c2000000-0000-4000-8000-000000000002"
  private val t = "c2000000-0000-4000-8000-000000000003"
  private var clock = 1_000L
  private val opened = mutableListOf<RecipePreferencesDatabase>()

  private fun database(name: String? = null): RecipePreferencesDatabase {
    val db =
      if (name == null) {
        RecipePreferencesDatabase.inMemory(context)
      } else {
        RecipePreferencesDatabase.open(context, name)
      }
    opened += db
    return db
  }

  private fun repo(db: RecipePreferencesDatabase = database(), who: OwnerIdentity = owner) =
    RoomRecipePreferencesRepository(db.dao(), who) { clock }

  @After fun close() = opened.forEach { it.close() }

  @Test
  fun `F1 an empty store has no favorites`() = runBlocking {
    assertEquals(emptySet<String>(), repo().favorites())
  }

  @Test
  fun `F2 favoriting inserts one record with the owner, no deletion and a timestamp`() = runBlocking {
    val repo = repo()
    assertTrue(repo.setFavorite(r, true))
    val record = repo.favoriteRecords().single()
    assertTrue(record.id.isNotEmpty())
    assertEquals(r, record.recipeId)
    assertEquals(owner.ownerId(), record.ownerId)
    assertNull(record.deletedAt)
    assertEquals(1_000L, record.updatedAt)
  }

  @Test
  fun `F3 unfavoriting soft-deletes the same record`() = runBlocking {
    val repo = repo()
    repo.setFavorite(r, true)
    val id = repo.favoriteRecords().single().id
    clock = 2_000
    repo.setFavorite(r, false)
    val record = repo.favoriteRecords().single()
    assertEquals(id, record.id)
    assertEquals(2_000L, record.deletedAt)
    assertEquals(2_000L, record.updatedAt)
  }

  @Test
  fun `F4 favoriting again revives the same record`() = runBlocking {
    val repo = repo()
    repo.setFavorite(r, true)
    val id = repo.favoriteRecords().single().id
    repo.setFavorite(r, false)
    clock = 3_000
    repo.setFavorite(r, true)
    val record = repo.favoriteRecords().single()
    assertEquals(id, record.id)
    assertNull(record.deletedAt)
    assertEquals(3_000L, record.updatedAt)
  }

  @Test
  fun `F5 favoriting a favorite writes nothing`() = runBlocking {
    val repo = repo()
    repo.setFavorite(r, true)
    clock = 2_000
    assertFalse(repo.setFavorite(r, true))
    assertEquals(1_000L, repo.favoriteRecords().single().updatedAt)
  }

  @Test
  fun `F6 unfavoriting a removed favorite writes nothing`() = runBlocking {
    val repo = repo()
    repo.setFavorite(r, true)
    repo.setFavorite(r, false)
    clock = 2_000
    assertFalse(repo.setFavorite(r, false))
    assertEquals(1_000L, repo.favoriteRecords().single().updatedAt)
  }

  @Test
  fun `F7 only undeleted records are favorites`() = runBlocking {
    val repo = repo()
    repo.setFavorite(r, true)
    repo.setFavorite(s, true)
    repo.setFavorite(s, false)
    assertEquals(setOf(r), repo.favorites())
    assertFalse(t in repo.favorites())
  }

  @Test
  fun `U1 an empty store has no unit`() = runBlocking {
    assertNull(repo().unit())
  }

  @Test
  fun `U2 choosing a unit inserts one record`() = runBlocking {
    val repo = repo()
    assertTrue(repo.setUnit(DisplayUnit.ML))
    val record = repo.unitRecords().single()
    assertTrue(record.id.isNotEmpty())
    assertEquals("ml", record.unit)
    assertEquals(owner.ownerId(), record.ownerId)
    assertNull(record.deletedAt)
    assertEquals(1_000L, record.updatedAt)
  }

  @Test
  fun `U3 a different unit updates the same record`() = runBlocking {
    val repo = repo()
    repo.setUnit(DisplayUnit.OZ)
    val id = repo.unitRecords().single().id
    clock = 2_000
    repo.setUnit(DisplayUnit.PARTS)
    val record = repo.unitRecords().single()
    assertEquals(id, record.id)
    assertEquals("parts", record.unit)
    assertEquals(2_000L, record.updatedAt)
  }

  @Test
  fun `U4 the same unit writes nothing`() = runBlocking {
    val repo = repo()
    repo.setUnit(DisplayUnit.OZ)
    clock = 2_000
    assertFalse(repo.setUnit(DisplayUnit.OZ))
    assertEquals(1_000L, repo.unitRecords().single().updatedAt)
  }

  @Test
  fun `U5 choosing oz, the default, is still a choice and is kept`() = runBlocking {
    val repo = repo()
    assertTrue(repo.setUnit(DisplayUnit.OZ))
    assertEquals("oz", repo.unitRecords().single().unit)
    assertEquals(DisplayUnit.OZ, repo.unit())
  }

  @Test
  fun `U6 an unknown stored unit reads as none and is left alone`() = runBlocking {
    val db = database()
    val stored = UnitPreferenceEntity("u1", owner.ownerId(), "cups", 5L, null)
    db.dao().insert(stored)
    val repo = repo(db)
    assertNull(repo.unit())
    assertNull(repo.observe().first().unit)
    assertEquals(listOf(stored), db.dao().units(owner.ownerId()))
  }

  @Test
  fun `U7 a soft-deleted unit record reads as none and is revived by the next choice`() = runBlocking {
    val db = database()
    // The same unit as the one then chosen, so an unchanged value can't skip the revival.
    db.dao().insert(UnitPreferenceEntity("u1", owner.ownerId(), "oz", 5L, 6L))
    val repo = repo(db)
    assertNull(repo.unit())
    assertNull(repo.observe().first().unit)

    assertTrue(repo.setUnit(DisplayUnit.OZ))

    assertEquals(
      listOf(UnitPreferenceEntity("u1", owner.ownerId(), "oz", 1_000L, null)),
      db.dao().units(owner.ownerId()),
    )
    assertEquals(DisplayUnit.OZ, repo.unit())
  }

  @Test
  fun `B1 favorites and the unit survive closing and reopening the store`() = runBlocking {
    val name = "b1-preferences.db"
    val first = database(name)
    repo(first).apply {
      setFavorite(r, true)
      setFavorite(s, true)
      setUnit(DisplayUnit.PARTS)
    }
    first.close()
    val reopened = repo(database(name))
    assertEquals(setOf(r, s), reopened.favorites())
    assertEquals(DisplayUnit.PARTS, reopened.unit())
  }

  @Test
  fun `B2 a store written at schema version 1 reads with the current app`() = runBlocking {
    val name = "b2-preferences.db"
    val first = database(name)
    repo(first).setFavorite(r, true)
    assertEquals(1, first.openHelper.readableDatabase.version)
    first.close()
    val reopened = database(name)
    assertEquals(setOf(r), repo(reopened).favorites())
    assertEquals(RecipePreferencesDatabase.VERSION, reopened.openHelper.readableDatabase.version)
  }

  @Test
  fun `B3 another owner's records are invisible and untouched`() = runBlocking {
    val db = database()
    val other = OwnerIdentity { "00000000-0000-4000-8000-0000000000bb" }
    repo(db, other).apply {
      setFavorite(r, true)
      setUnit(DisplayUnit.OZ)
    }
    val mine = repo(db)
    assertEquals(emptySet<String>(), mine.favorites())
    assertNull(mine.unit())
    mine.setUnit(DisplayUnit.PARTS)
    assertEquals(setOf(r), repo(db, other).favorites())
    assertEquals(DisplayUnit.OZ, repo(db, other).unit())
  }

  @Test
  fun `B4 a favorite for a recipe the catalog lacks is kept and matches nothing shown`() = runBlocking {
    val repo = repo()
    repo.setFavorite(r, true)
    val catalog = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded
    val favorites = repo.observe().first().favorites
    assertTrue(catalog.recipes.none { it.id in favorites })
    assertNull(repo.favoriteRecords().single().deletedAt)
  }

  @Test
  fun `B5 two favorites without awaiting leave one record`() = runBlocking {
    val repo = repo()
    awaitAll(async { repo.setFavorite(r, true) }, async { repo.setFavorite(r, true) })
    assertNull(repo.favoriteRecords().single().deletedAt)
  }

  @Test
  fun `B6 favorite then unfavorite without awaiting keeps the order`() = runBlocking {
    val repo = repo()
    awaitAll(async { repo.setFavorite(r, true) }, async { repo.setFavorite(r, false) })
    assertNotNull(repo.favoriteRecords().single().deletedAt)
    assertEquals(emptySet<String>(), repo.observe().first().favorites)
  }

  @Test
  fun `B7 two units without awaiting leave the last`() = runBlocking {
    val repo = repo()
    awaitAll(async { repo.setUnit(DisplayUnit.OZ) }, async { repo.setUnit(DisplayUnit.PARTS) })
    assertEquals("parts", repo.unitRecords().single().unit)
    assertEquals(DisplayUnit.PARTS, repo.observe().first().unit)
  }

  @Test
  fun `B8 every write carries the owner`() = runBlocking {
    val repo = repo()
    repo.setFavorite(r, true)
    repo.setFavorite(r, false)
    repo.setUnit(DisplayUnit.OZ)
    assertEquals(owner.ownerId(), repo.favoriteRecords().single().ownerId)
    assertEquals(owner.ownerId(), repo.unitRecords().single().ownerId)
  }
}
