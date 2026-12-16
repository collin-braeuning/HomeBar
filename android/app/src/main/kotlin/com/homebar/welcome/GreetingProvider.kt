package com.homebar.welcome

import android.content.Context
import com.homebar.R

/**
 * Supplies the app's welcome copy.
 *
 * The greeting is trivial today, but it exists as a constructor dependency so the
 * walking skeleton proves the thing that matters: every presenter input is
 * injectable and overridable from a test. See Constitution Principle II.
 */
fun interface GreetingProvider {
  fun welcome(): String
}

class ResourceGreetingProvider(private val context: Context) : GreetingProvider {
  override fun welcome(): String = context.getString(R.string.welcome_greeting)
}
