package com.batstate.triketrack.data

import android.content.Context

/**
 * Remembers whether the user ticked "Remember me" (keep signed in) at login.
 */
object SessionPrefs {
    private const val FILE = "triketrack_session"
    private const val KEY_KEEP_SIGNED_IN = "keep_signed_in"

    fun setKeepSignedIn(context: Context, keep: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_KEEP_SIGNED_IN, keep)
            .apply()
    }

    fun keepSignedIn(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_KEEP_SIGNED_IN, true)
}
