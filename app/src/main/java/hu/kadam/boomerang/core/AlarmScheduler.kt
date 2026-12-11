package hu.kadam.boomerang.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import hu.kadam.boomerang.receiver.ThoughtReceiver
import hu.kadam.boomerang.ui.MainActivity

/**
 * Alarm handling.
 *
 * Instead of one alarm per thought there is only ever **one**: for the next thought that is due.
 * When it fires, every due thought is shown and the next alarm is set. Reason: in Doze the system
 * rate-limits `...AllowWhileIdle` alarms per app, so many separate alarms could be delayed.
 *
 * The alarm type is `setAlarmClock`. Tested on a OnePlus 15, OxygenOS treated
 * `setExactAndAllowWhileIdle` as a windowed alarm and could defer it by ~75% of the wait, which
 * would be up to 11 minutes for a 15-minute delay. Alarm-clock alarms are never deferred. The cost
 * is a small alarm-clock icon in the status bar while a thought is pending.
 */
class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Sets the alarm for [atMillis], or cancels it when `null`. */
    fun set(atMillis: Long?) {
        val pi = pendingIntent()
        if (atMillis == null) {
            alarmManager.cancel(pi)
            return
        }
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, showIntent()), pi)
        } else {
            // Shouldn't happen with USE_EXACT_ALARM; at least fire roughly on time.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    /** Tapping the alarm info in the system UI opens the list. */
    private fun showIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        1,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ThoughtReceiver::class.java).setAction(ThoughtReceiver.ACTION_ALARM),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
