package hu.kadam.boomerang.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import hu.kadam.boomerang.app
import kotlinx.coroutines.launch

/** Receives the alarm, the "✓ Done" button and notification dismissals. */
class ThoughtReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repo = context.app.repository
        val id = intent.getLongExtra(EXTRA_ID, -1L)

        // goAsync() buys a little time for the database work to finish in the background.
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
