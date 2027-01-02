package com.homebar.catalog

import com.homebar.drawing.DrawingsFailure
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** The shared catalog load, SHL-012 to SHL-018 in specs/areas/app-shell.md (006's obligations S1-S6). */
class SharedCatalogTest {

  private val reads = AtomicInteger()
  private val diagnostics = RecordingDiagnostics()

  private fun read(fixture: String): String {
    reads.incrementAndGet()
    return File(FixtureLoader.fixturesDir, fixture).readText()
  }

  private fun TestScope.shared(
    fixture: String,
    dispatcher: CoroutineDispatcher = StandardTestDispatcher(testScheduler),
    drawingsFailure: DrawingsFailure? = null,
  ) = SharedCatalog(
    CatalogRepository(CatalogSource { read(fixture) }, fixture),
    diagnostics,
    dispatcher,
    drawingsFailure = { drawingsFailure },
  )

  @Test
  fun `concurrent askers share one read`() = runTest {
    val shared = shared("one-malformed-entry.json")
    val results = List(3) { async { shared.load() } }.awaitAll()
    assertEquals(1, reads.get())
    assertEquals(1, diagnostics.events.size)
    results.forEach { assertSame(results.first(), it) }
  }

  @Test
  fun `malformed-ingredient reports each skip once, ingredients first`() = runTest {
    val shared = shared("malformed-ingredient.json")
    shared.load()
    shared.load()
    assertEquals(listOf("ingredient skip 1"), diagnostics.events.take(1))
    assertEquals(listOf(listOf("category")), diagnostics.ingredientSkips.map { it.field })
    assertEquals(1, diagnostics.skips.size)
    assertEquals(2, diagnostics.events.size)
    assertTrue(diagnostics.failures.isEmpty())
  }

  @Test
  fun `one-malformed-entry reports one recipe skip once`() = runTest {
    val shared = shared("one-malformed-entry.json")
    shared.load()
    shared.load()
    assertEquals(1, diagnostics.skips.size)
    assertTrue(diagnostics.ingredientSkips.isEmpty())
    assertTrue(diagnostics.failures.isEmpty())
  }

  @Test
  fun `a failure is reported once, before the outcome is returned, and kept`() = runTest {
    val shared = shared("not-json.json")
    val first = shared.load()
    diagnostics.events += "returned"
    assertTrue(first is CatalogLoadResult.Failed)
    assertEquals(listOf("failed", "returned"), diagnostics.events.toList())

    assertSame(first, shared.load())
    assertEquals(1, reads.get())
    assertEquals(1, diagnostics.failures.size)
  }

  @Test
  fun `a drawings failure is reported once, before the catalog's reports, and the catalog still loads`() = runTest {
    val shared = shared("one-malformed-entry.json", drawingsFailure = DrawingsFailure.NOT_JSON)
    val first = shared.load()
    diagnostics.events += "returned"
    assertTrue(first is CatalogLoadResult.Loaded)
    assertSame(first, shared.load())
    assertEquals(listOf("drawings failed", "recipe skip 1", "returned"), diagnostics.events.toList())
    assertEquals(listOf(DrawingsFailure.NOT_JSON), diagnostics.drawingsFailures.toList())
  }

  @Test
  fun `a drawings failure and a catalog failure are each reported once`() = runTest {
    val shared = shared("not-json.json", drawingsFailure = DrawingsFailure.NOT_FOUND)
    shared.load()
    shared.load()
    assertEquals(listOf("drawings failed", "failed"), diagnostics.events.toList())
  }

  @Test
  fun `valid-minimal reports nothing`() = runTest {
    shared("valid-minimal.json").load()
    assertTrue(diagnostics.events.isEmpty())
  }

  @Test
  fun `current is null before the read and the result after it`() = runTest {
    val shared = shared("valid-minimal.json")
    assertNull(shared.current)
    assertEquals(0, reads.get())
    val result = shared.load()
    assertSame(result, shared.current)
  }

  @Test
  fun `a cancelled first asker still keeps and reports the read`() = runTest {
    val entered = CompletableDeferred<Unit>()
    val release = CountDownLatch(1)
    val source = CatalogSource {
      entered.complete(Unit)
      check(release.await(10, TimeUnit.SECONDS)) { "never released" }
      read("one-malformed-entry.json")
    }
    // The real IO dispatcher: the source blocks its thread until the asker has been cancelled.
    val shared = SharedCatalog(CatalogRepository(source, "one-malformed-entry.json"), diagnostics)

    val first = launch { shared.load() }
    entered.await()
    first.cancel()
    release.countDown()
    first.join()

    assertTrue(first.isCancelled)
    assertTrue(shared.current is CatalogLoadResult.Loaded)
    assertSame(shared.current, shared.load())
    assertEquals(1, reads.get())
    assertEquals(1, diagnostics.events.size)
  }
}
