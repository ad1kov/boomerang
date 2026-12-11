package hu.kadam.boomerang

import android.app.Application
import android.content.Context
import hu.kadam.boomerang.core.AlarmScheduler
import hu.kadam.boomerang.core.Notifier
import hu.kadam.boomerang.core.Settings
import hu.kadam.boomerang.core.ThoughtRepository
import hu.kadam.boomerang.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * App-wide objects. Android creates this first, whichever part of the app runs (list, tile,
 * notification button, alarm).
 */
class BoomerangApp : Application() {

    /** For background work that must finish even after the window has closed. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings by lazy { Settings(this) }
    val notifier by lazy { Notifier(this) }

    val repository by lazy {
        ThoughtRepository(
            dao = AppDatabase.create(this).thoughtDao(),
            notifier = notifier,
            scheduler = AlarmScheduler(this),
            settings = settings,
        )
    }

    override fun onCreate() {
        super.onCreate()
        notifier.createChannel()
    }
}

val Context.app: BoomerangApp get() = applicationContext as BoomerangApp
