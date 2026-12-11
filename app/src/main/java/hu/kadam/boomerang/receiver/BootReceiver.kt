package hu.kadam.boomerang.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import hu.kadam.boomerang.app
import kotlinx.coroutines.launch

/**
 * Újraindítás vagy app-frissítés után az ébresztők elvesznek, az értesítések újraindításkor szintén.
 * Itt mindent visszaállítunk: ami már esedékes, azonnal megjelenik, a többinek beállítjuk az
 * ébresztőt.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pending = goAsync()
        context.app.appScope.launch {
            try {
                context.app.repository.processDue()
            } finally {
                pending.finish()
            }
        }
    }
}
