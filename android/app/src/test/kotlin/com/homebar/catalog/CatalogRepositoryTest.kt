package com.homebar.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogRepositoryTest {

  private fun loaded(name: String): CatalogLoadResult.Loaded {
    val result = FixtureLoader.load(name)
    assertTrue("expected Loaded for $name but was $result", result is CatalogLoadResult.Loaded)
    return result as CatalogLoadResult.Loaded
  }

  @Test
  fun `valid-minimal loads two recipes with no skips`() {
    val result = loaded("valid-minimal.json")
    assertEquals(2, result.recipes.size)
    assertTrue(result.skips.isEmpty())
    assertTrue(!result.isEmpty)
  }

  @Test
  fun `valid-minimal decodes a null measure and an empty steps array`() {
    val result = loaded("valid-minimal.json")
    val lime = result.recipes.flatMap { it.ingredients }.first { it.name == "Lime wheel" }
    assertNull(lime.measure)
    val negroni = result.recipes.first { it.name == "Negroni" }
    assertTrue(negroni.steps.isEmpty())
  }

  @Test
  fun `empty-catalog is the empty state not an error`() {
    val result = loaded("empty-catalog.json")
    assertTrue(result.recipes.isEmpty())
    assertTrue(result.skips.isEmpty())
    assertTrue(result.isEmpty)
  }

  @Test
  fun `one-malformed-entry loads two recipes and records one skip`() {
    val result = loaded("one-malformed-entry.json")
    assertEquals(listOf("Daiquiri", "Negroni"), result.recipes.map { it.name })
    assertEquals(1, result.skips.size)
    val skip = result.skips.single()
    assertEquals(1, skip.index)
    assertEquals("2c9e6679-7425-40de-944b-e07fc1f90ae7", skip.recipeId)
    assertEquals("ingredients", skip.field)
    assertTrue(skip.reason.isNotEmpty())
  }

  @Test
  fun `unknown-schema-version is refused outright`() {
    assertTrue(FixtureLoader.load("unknown-schema-version.json") is CatalogLoadResult.Failed)
  }

  @Test
  fun `not-json is the error state never the empty state`() {
    assertTrue(FixtureLoader.load("not-json.json") is CatalogLoadResult.Failed)
  }

  @Test
  fun `missing source is the error state`() {
    assertTrue(FixtureLoader.load("does-not-exist.json") is CatalogLoadResult.Failed)
  }

  @Test
  fun `shipped catalog decodes all 24 recipes with no skips`() {
    val raw = CatalogRepository(FixtureLoader.shipped()).load()
    assertTrue("expected Loaded but was $raw", raw is CatalogLoadResult.Loaded)
    val result = raw as CatalogLoadResult.Loaded
    assertEquals(24, result.recipes.size)
    assertTrue("unexpected skips: ${result.skips}", result.skips.isEmpty())
  }
}
