package com.homebar.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * T109, the structural claim of PAN-002 and SHL-007: reaching the ingredient list needs no network call, no permission
 * prompt and no migration, because the catalog is read from the app's own assets. 002's SC-001 also states a
 * time, but a stopwatch on a test host proves nothing about a phone, so this asserts the structure
 * that makes the time achievable and stays true on any machine.
 */
class IngredientListReachabilityTest {
  private val moduleDir = File(System.getProperty("user.dir") ?: error("user.dir is unset"))
  private val mainDir = File(moduleDir, "src/main")

  private fun catalogSources(): List<File> =
    File(mainDir, "kotlin/com/homebar/catalog").walkTopDown().filter { it.extension == "kt" }.toList()

  @Test
  fun `the app requests no permission at all, so no prompt can stand before the list`() {
    val manifest = File(mainDir, "AndroidManifest.xml").readText()
    assertFalse("the manifest requests a permission", manifest.contains("uses-permission"))
  }

  @Test
  fun `the shipped catalog is an asset, read through the asset manager`() {
    assertTrue(File(FixtureLoader.shippedAssetsDir, CatalogRepository.DEFAULT_SOURCE_NAME).isFile)
    val application = File(mainDir, "kotlin/com/homebar/HomeBarApplication.kt").readText()
    assertTrue(application.contains("AssetCatalogSource(assets)"))
  }

  @Test
  fun `the catalog path touches no network, permission or database API`() {
    val forbidden =
      listOf(
        "java.net",
        "okhttp",
        "retrofit",
        "ktor",
        "HttpURLConnection",
        "androidx.room",
        "android.Manifest",
        "requestPermissions",
      )
    val offenders =
      catalogSources().flatMap { file ->
        val text = file.readText()
        forbidden.filter { it in text }.map { "${file.name}: $it" }
      }
    assertEquals("catalog code reaches for something beyond the bundled file", emptyList<String>(), offenders)
  }

  @Test
  fun `the shipped catalog loads from the bundled file with no other input`() {
    assertTrue(FixtureLoader.loadShipped() is CatalogLoadResult.Loaded)
  }
}
