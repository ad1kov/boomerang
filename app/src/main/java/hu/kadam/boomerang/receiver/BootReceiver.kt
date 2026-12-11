package hu.kadam.boomerang.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import hu.kadam.boomerang.app
import kotlinx.coroutines.launch

/**
 * Alarms are lost on reboot and app update, notifications on reboot too. Everything is restored
 * here: whatever is already due appears right away, and the alarm is set for the rest.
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
