package hu.kadam.boomerang.core

import android.content.Context
import androidx.core.content.edit
import hu.kadam.boomerang.BuildConfig

/** Apró beállítások. Jelenleg csak a teszteléshez használt "1 perces" kapcsoló. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Csak debug buildben működik. A Studióból futtatott app debug build. */
    var shortDelay: Boolean
        get() = BuildConfig.DEBUG && prefs.getBoolean(KEY_SHORT_DELAY, false)
        set(value) = prefs.edit { putBoolean(KEY_SHORT_DELAY, value) }

    /** Ennyi idő múlva jön vissza egy gondolat (mentés és elsöprés után is). */
    val returnDelayMillis: Long
        get() = if (shortDelay) 60_000L else 15 * 60_000L

    private companion object {
        const val KEY_SHORT_DELAY = "short_delay"
    }
}
