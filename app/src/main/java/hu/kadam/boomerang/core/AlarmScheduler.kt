package hu.kadam.boomerang.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import hu.kadam.boomerang.receiver.ThoughtReceiver
import hu.kadam.boomerang.ui.MainActivity

/**
 * Az ébresztő kezelése.
 *
 * Gondolatonkénti ébresztők helyett mindig csak **egyet** állítunk be: a legközelebb esedékes
 * gondolatra. Amikor megszólal, az összes esedékes gondolatot megjeleníti, majd beállítja a
 * következőt. Ennek oka: a mélyalvó (Doze) telefon az `...AllowWhileIdle` ébresztőket appenként
 * ritkítja, így sok külön ébresztő késhetne. Egyetlen ébresztőnél ez nem fordul elő.
 *
 * Az ébresztő típusa `setAlarmClock`. A OnePlus 15-ön kipróbálva az OxygenOS a
 * `setExactAndAllowWhileIdle` ébresztőket is „ablakosan” kezelte: a várakozási idő ~75%-áig
 * késleltethette őket, ami 15 percnél akár 11 perc késés. Az ébresztőóra-típusú ébresztőt a rendszer
 * nem tolja el. Az ára egy kis ébresztőóra-ikon a státuszsávon, amíg van függő gondolat.
 */
class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Beállítja az ébresztőt [atMillis] időpontra, vagy törli, ha `null`. */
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
            // Nem várt eset (USE_EXACT_ALARM mellett nem fordulhat elő): legalább nagyjából időben.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    /** Ha valaki az ébresztő-ikonra/infóra bök a rendszerben, a lista nyíljon meg. */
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
