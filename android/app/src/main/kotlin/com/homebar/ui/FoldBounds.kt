package com.homebar.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

/**
 * The bounds of a fully occluding vertical fold in the window, as reported, or null when there
 * is none. Reads Jetpack WindowManager's layout info, which is empty on a device with no fold.
 */
@Composable
internal fun rememberFoldBounds(): Rect? {
  val context = LocalContext.current
  var feature by remember { mutableStateOf<FoldingFeature?>(null) }
  val activity = context.findActivity()
  if (activity != null) {
    LaunchedEffect(activity) {
      WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
        feature = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
      }
    }
  }
  return feature?.takeIf(FoldingFeature::splitsColumns)?.bounds
}

/** Only a fold content cannot render across, on the axis the column split uses (layout.md). */
internal fun FoldingFeature.splitsColumns(): Boolean = isSeparating &&
  occlusionType == FoldingFeature.OcclusionType.FULL &&
  orientation == FoldingFeature.Orientation.VERTICAL

internal tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
