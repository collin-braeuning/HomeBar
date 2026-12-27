package com.homebar.ui

import android.graphics.Rect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.homebar.catalog.Catalog
import com.homebar.catalog.CatalogScreen
import com.homebar.theme.HomeBarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** REC-067: the list's loading, empty and error states stay on one side of a hinge. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1000dp-h800dp-mdpi")
class CatalogMessagePlacementUiTest {

  @get:Rule val compose = createComposeRule()

  private var state by mutableStateOf<CatalogScreen.State>(CatalogScreen.State.Empty)
  private var fold by mutableStateOf<Rect?>(null)

  // What a screen reader is given for each state.
  private val messages =
    listOf(
      CatalogScreen.State.Loading() to "Loading recipes",
      CatalogScreen.State.Empty to "No recipes",
      CatalogScreen.State.Error to "Error",
    )

  private fun assertSpans(left: Int, right: Int) {
    for ((shown, description) in messages) {
      state = shown
      val bounds =
        compose.onNodeWithContentDescription(description, substring = true).getUnclippedBoundsInRoot()
      assertEquals("$description left", left.dp, bounds.left)
      assertEquals("$description right", right.dp, bounds.right)
    }
  }

  @Test
  fun `each state takes the wider side of a hinge, and the full width without one`() {
    compose.setContent { HomeBarTheme { Catalog(state, fold = fold) } }

    assertSpans(0, 1000)
    // mdpi is one pixel per dp.
    fold = Rect(600, 0, 620, 800)
    assertSpans(0, 600)
    fold = Rect(300, 0, 320, 800)
    assertSpans(320, 1000)
    fold = Rect(490, 0, 510, 800)
    assertSpans(0, 490)
  }
}
