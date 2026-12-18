package com.example.data.local

import android.content.Context

class PinLockPreferences(context: Context) {

    companion object {
        const val PREFS_NAME = "us_pin_lock_prefs"
        const val KEY_FAILED_ATTEMPTS = "failed_pin_attempts"
        const val KEY_COOLDOWN_END_MILLIS = "cooldown_end_millis"
    }

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getFailedAttempts(): Int = prefs.getInt(KEY_FAILED_ATTEMPTS, 0).coerceAtLeast(0)

    fun getCooldownEndMillis(): Long = prefs.getLong(KEY_COOLDOWN_END_MILLIS, 0L).coerceAtLeast(0L)

    fun saveFailedAttempts(attempts: Int) {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, attempts.coerceAtLeast(0))
            .putLong(KEY_COOLDOWN_END_MILLIS, 0L)
            .apply()
    }

    fun saveLockoutState(attempts: Int, cooldownEndMillis: Long) {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, attempts.coerceAtLeast(0))
            .putLong(KEY_COOLDOWN_END_MILLIS, cooldownEndMillis.coerceAtLeast(0L))
            .apply()
    }

    fun clear() {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_COOLDOWN_END_MILLIS, 0L)
            .apply()
    }
}
