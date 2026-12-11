package hu.kadam.boomerang.core

import android.content.Context
import androidx.core.content.edit
import hu.kadam.boomerang.BuildConfig

/** Small preferences. Currently just the 1-minute test-mode switch. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Only takes effect in debug builds (an app run from Android Studio is a debug build). */
    var shortDelay: Boolean
        get() = BuildConfig.DEBUG && prefs.getBoolean(KEY_SHORT_DELAY, false)
        set(value) = prefs.edit { putBoolean(KEY_SHORT_DELAY, value) }

    /** How long until a thought comes back (after capture and after each dismissal). */
    val returnDelayMillis: Long
        get() = if (shortDelay) 60_000L else 15 * 60_000L

    private companion object {
        const val KEY_SHORT_DELAY = "short_delay"
    }
}
