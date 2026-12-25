package com.homebar.catalog

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.homebar.openInBrowser
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LinkOpenerTest {

  private val app = ApplicationProvider.getApplicationContext<Application>()

  @Test
  fun `an address is handed to the device to view`() {
    app.openInBrowser("https://iba-world.com")
    val sent = shadowOf(app).nextStartedActivity
    assertEquals(Intent.ACTION_VIEW, sent.action)
    assertEquals("https://iba-world.com", sent.dataString)
  }

  @Test
  fun `with no app to open it, nothing happens`() {
    shadowOf(app).checkActivities(true)
    app.openInBrowser("https://iba-world.com")
  }
}
