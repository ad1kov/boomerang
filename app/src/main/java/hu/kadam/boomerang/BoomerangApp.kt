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
 * Az app egészére érvényes objektumok. Az Android ezt indítja el először, bármelyik része is
 * fut (lista, csempe, értesítés-gomb, ébresztő).
 */
class BoomerangApp : Application() {

    /** Háttérmunkákhoz, amelyeknek akkor is be kell fejeződniük, ha az ablak már bezárult. */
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
