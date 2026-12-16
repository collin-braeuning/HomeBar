package com.homebar.catalog

import android.content.res.AssetManager
import java.io.File

/**
 * Seam between [CatalogRepository] and where catalog bytes live. `AssetManager` is an
 * android.jar stub in JVM unit tests, so the repository never touches it directly.
 *
 * Implementations throw [java.io.IOException] if the named source is absent or unreadable.
 */
fun interface CatalogSource {
  fun read(name: String): String
}

/** Production source: reads a named file from the app's bundled assets. */
class AssetCatalogSource(private val assets: AssetManager) : CatalogSource {
  override fun read(name: String): String =
    assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
}

/** File-backed source for tests: resolves names against [directory]. */
class FileCatalogSource(private val directory: File) : CatalogSource {
  override fun read(name: String): String = File(directory, name).readText(Charsets.UTF_8)
}
