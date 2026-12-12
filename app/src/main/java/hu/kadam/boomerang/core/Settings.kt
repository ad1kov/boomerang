package hu.kadam.boomerang.core

import android.content.Context
import androidx.core.content.edit

/** Small preferences. Currently just the return delay. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Minutes until a thought comes back, both after capture and after each swipe-away. */
    var returnDelayMinutes: Int
        get() = prefs.getInt(KEY_RETURN_DELAY, DEFAULT_MINUTES)
        set(value) = prefs.edit { putInt(KEY_RETURN_DELAY, value) }

    val returnDelayMillis: Long
        get() = returnDelayMinutes * 60_000L

    companion object {
        const val DEFAULT_MINUTES = 15

        /**
         * Choices offered for the default delay and for a single thought's repeat interval
         * (1 minute is handy for testing).
         */
        val OPTIONS = listOf(1, 5, 10, 15, 30, 60, 120, 240)

        private const val KEY_RETURN_DELAY = "return_delay_minutes"
    }
}
