package com.homebar.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.homebar.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** SHL-055: the window behind Compose, seen at launch, is the theme's `page` in both appearances. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WindowBackgroundTest {

  private fun windowBackground(): Color =
    Color(ApplicationProvider.getApplicationContext<Context>().getColor(R.color.page))

  @Test
  @Config(qualifiers = "notnight")
  fun `it is page in light`() {
    assertEquals(LightNeutral.page, windowBackground())
  }

  @Test
  @Config(qualifiers = "night")
  fun `it is page in dark`() {
    assertEquals(DarkNeutral.page, windowBackground())
  }
}
