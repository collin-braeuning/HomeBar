package com.homebar.catalog

import android.icu.text.ListFormatter
import java.util.Locale

/**
 * REC-020: a card's spoken lines joined by the system's "and" list format. English, the app's
 * language, with [locale]'s region, so US and UK English differ as the system has them and another
 * language's "and" never lands in an English sentence.
 */
internal fun spokenList(lines: List<String>, locale: Locale): String {
  val english = Locale.Builder().setLanguage("en").setRegion(locale.country).build()
  return ListFormatter.getInstance(english).format(lines)
}
