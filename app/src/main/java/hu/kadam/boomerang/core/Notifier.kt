package hu.kadam.boomerang.core

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import hu.kadam.boomerang.R
import hu.kadam.boomerang.data.Thought
import hu.kadam.boomerang.receiver.ThoughtReceiver
import hu.kadam.boomerang.ui.MainActivity

/** Az értesítések megjelenítése, csoportosítása és eltüntetése. */
class Notifier(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** A csatorna IMPORTANCE_HIGH: hang, rezgés, felugró (heads-up) értesítés. */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_description)
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    /** Android 13 előtt nem volt külön engedély, ott elég, ha az értesítések be vannak kapcsolva. */
    fun canPost(): Boolean =
        manager.areNotificationsEnabled() && (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            )

    /** Azoknak a gondolatoknak az azonosítói, amelyeknek az értesítése épp látszik. */
    fun activeThoughtIds(): Set<Long> =
        manager.activeNotifications
            .filter { it.id != SUMMARY_ID }
            .map { it.id.toLong() }
            .toSet()

    fun show(thought: Thought) {
        if (!canPost()) return
        val id = thought.id.toInt()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
        // Rövid gondolat: vastag címként. Hosszú: normál szövegként, lenyitva teljes terjedelmében.
        if (thought.text.length <= SHORT_TEXT_LIMIT) {
            builder.setContentTitle(thought.text)
        } else {
            builder.setContentText(thought.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(thought.text))
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_tile)
            .setColor(ContextCompat.getColor(context, R.color.boomerang_orange))
            .setWhen(thought.createdAt)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(false)
            .setGroup(GROUP_KEY)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(openListIntent())
            .setDeleteIntent(receiverIntent(ThoughtReceiver.ACTION_DISMISSED, thought.id))
            .addAction(0, context.getString(R.string.action_done), receiverIntent(ThoughtReceiver.ACTION_DONE, thought.id))
            .build()

        manager.notify(id, notification)
        updateSummary(extraVisible = setOf(thought.id))
    }

    fun cancel(thoughtId: Long) {
        manager.cancel(thoughtId.toInt())
        updateSummary(removed = setOf(thoughtId))
    }

    /**
     * A csoport-összesítő értesítés: ez fogja össze a gondolatokat egy csoportba. Ha már nincs
     * látható gondolat, eltüntetjük. Az [extraVisible] / [removed] azért kell, mert a `notify` és a
     * `cancel` aszinkron, így az aktív lista még a régi állapotot mutathatja.
     */
    fun updateSummary(extraVisible: Set<Long> = emptySet(), removed: Set<Long> = emptySet()) {
        val visible = (activeThoughtIds() + extraVisible) - removed
        if (visible.isEmpty()) {
            manager.cancel(SUMMARY_ID)
            return
        }
        if (!canPost()) return
        val summary = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile)
            .setColor(ContextCompat.getColor(context, R.color.boomerang_orange))
            .setContentTitle(context.getString(R.string.summary_text, visible.size))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setGroup(GROUP_KEY)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setSilent(true)
            .setContentIntent(openListIntent())
            .build()
        manager.notify(SUMMARY_ID, summary)
    }

    private fun openListIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * Gondolatonként egyedi PendingIntent: az egyedi `data` URI miatt az Android nem keveri össze
     * a különböző gondolatok "Kész" gombjait és elsöprés-jelzéseit.
     */
    private fun receiverIntent(action: String, thoughtId: Long): PendingIntent {
        val intent = Intent(context, ThoughtReceiver::class.java)
            .setAction(action)
            .setData("boomerang://thought/$thoughtId".toUri())
            .putExtra(ThoughtReceiver.EXTRA_ID, thoughtId)
        return PendingIntent.getBroadcast(
            context,
            thoughtId.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_ID = "thoughts"
        const val GROUP_KEY = "hu.kadam.boomerang.THOUGHTS"

        /** A gondolatok azonosítója 1-től indul, így a 0 szabad az összesítőnek. */
        const val SUMMARY_ID = 0

        private const val SHORT_TEXT_LIMIT = 40
    }
}
