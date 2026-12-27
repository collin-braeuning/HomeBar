package com.homebar

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real application's debug rebuild (SHL-019, 006 S7: one shared catalog load per process). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeBarApplicationTest {

  @Test
  fun `a rebuilt graph keeps the shared catalog load`() {
    val app = ApplicationProvider.getApplicationContext<HomeBarApplication>()
    val before = app.graph

    app.rebuildGraph("some-id")

    assertNotSame(before, app.graph)
    assertSame(before.catalog, app.graph.catalog)
  }
}
