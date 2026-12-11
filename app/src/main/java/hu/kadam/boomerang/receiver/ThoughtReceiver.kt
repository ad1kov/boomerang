package hu.kadam.boomerang.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import hu.kadam.boomerang.app
import kotlinx.coroutines.launch

/** Az ébresztő, a "✓ Kész" gomb és az értesítés elsöprése ide érkezik. */
class ThoughtReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repo = context.app.repository
        val id = intent.getLongExtra(EXTRA_ID, -1L)

        // A goAsync() kis időt ad, hogy az adatbázis-művelet a háttérben befejeződjön.
        val pending = goAsync()
        context.app.appScope.launch {
            try {
                when (intent.action) {
                    ACTION_ALARM -> repo.processDue()
                    ACTION_DONE -> if (id > 0) repo.markDone(id)
                    ACTION_DISMISSED -> if (id > 0) repo.onDismissed(id)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_ALARM = "hu.kadam.boomerang.ALARM"
        const val ACTION_DONE = "hu.kadam.boomerang.DONE"
        const val ACTION_DISMISSED = "hu.kadam.boomerang.DISMISSED"
        const val EXTRA_ID = "thought_id"
    }
}
