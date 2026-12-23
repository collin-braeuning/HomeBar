package com.homebar.catalog

import java.io.File

/**
 * Resolves the canonical contract fixtures and the shipped catalog for JVM tests.
 *
 * Gradle runs unit tests with the module directory (`android/app`) as the working directory,
 * so the repo root is two levels up. Reading `specs/` directly avoids a drifting third copy.
 */
object FixtureLoader {
  // `getProperty` is a Java platform type, so it reads as String? to Kotlin. The module
  // sets allWarningsAsErrors, which makes the implicit unwrap a build failure — fail loudly
  // instead, since every fixture path below is meaningless without it.
  private val moduleDir = File(System.getProperty("user.dir") ?: error("user.dir is unset"))

  val fixturesDir: File =
    File(moduleDir, "../../specs/contracts/fixtures").canonicalFile

  val shippedAssetsDir: File = File(moduleDir, "src/main/assets").canonicalFile

  /** The shared screenshot-scenario contract (005), read by both platforms. */
  val scenariosFile: File =
    File(moduleDir, "../../specs/contracts/screenshots/scenarios.json").canonicalFile

  fun fixtures(): CatalogSource = FileCatalogSource(fixturesDir)

  fun shipped(): CatalogSource = FileCatalogSource(shippedAssetsDir)

  /** A new shared load over a fixture: one per presenter or test, as one per process in the app. */
  fun sharedCatalog(fixtureName: String, diagnostics: Diagnostics): SharedCatalog =
    SharedCatalog(CatalogRepository(fixtures(), fixtureName), diagnostics)

  /** The shipped `catalog.json`, decoded through the production default source name. */
  fun loadShipped(): CatalogLoadResult = CatalogRepository(shipped()).load()

  fun load(fixtureName: String): CatalogLoadResult = CatalogRepository(fixtures(), fixtureName).load()
}
