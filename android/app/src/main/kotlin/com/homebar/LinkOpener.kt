package com.homebar

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Hands [url] to whatever app on the device opens web addresses (REC-058). The app never loads
 * it itself. With no such app, nothing happens.
 */
fun Context.openInBrowser(url: String) {
  try {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  } catch (e: ActivityNotFoundException) {
    // Nothing to open it with; the line stays as it was.
  }
}
