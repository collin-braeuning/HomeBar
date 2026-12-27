package com.homebar.pantry

import android.content.SharedPreferences
import java.util.UUID

/**
 * The local owner (PAN-055; why: 002 research R6): a UUID generated once on first launch and kept outside
 * the pantry store, so v3 accounts can claim a device's records without a migration. An interface
 * so a test can pin it — PAN-053's invariant cannot be asserted without a fixed owner.
 *
 * SharedPreferences rather than the DataStore tasks.md T060 names: the read is needed
 * synchronously to build the graph, and one string key does not earn an async API.
 */
fun interface OwnerIdentity {
  fun ownerId(): String
}

class PreferencesOwnerIdentity(private val preferences: SharedPreferences) : OwnerIdentity {
  /** Never null, never regenerated while the key survives; a garbled value is replaced. */
  override fun ownerId(): String {
    val stored = preferences.getString(KEY, null)
    if (stored != null && runCatching { UUID.fromString(stored) }.isSuccess) return stored.lowercase()
    val fresh = UUID.randomUUID().toString()
    preferences.edit().putString(KEY, fresh).apply()
    return fresh
  }

  companion object {
    const val KEY = "com.homebar.ownerId"
  }
}
