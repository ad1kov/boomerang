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

/** Shows, groups and removes notifications. */
class Notifier(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    /**
     * IMPORTANCE_HIGH channel: sound, vibration, heads-up. Re-creating it on every start also
     * updates its user-visible name and description.
     */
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

    /** Before Android 13 there was no runtime permission; notifications just had to be enabled. */
    fun canPost(): Boolean =
        manager.areNotificationsEnabled() && (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            )

    /** IDs of the thoughts whose notification is currently showing. */
    fun activeThoughtIds(): Set<Long> =
        manager.activeNotifications
            .filter { it.id != SUMMARY_ID }
            .map { it.id.toLong() }
            .toSet()

    fun show(thought: Thought) {
        if (!canPost()) return
        val id = thought.id.toInt()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
        // Short thought: bold title. Long one: regular text, shown in full when expanded.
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
            // Refreshing a visible notification (e.g. after an edit) must not ring again.
            .setOnlyAlertOnce(true)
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
     * The group summary that bundles the thoughts together; removed once no thought is visible.
     * [extraVisible] / [removed] exist because `notify` and `cancel` are asynchronous, so the active
     * list may still reflect the previous state.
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
            .setContentTitle(context.resources.getQuantityString(R.plurals.summary_text, visible.size, visible.size))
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
     * One PendingIntent per thought: the unique `data` URI keeps Android from mixing up the Done
     * buttons and dismissal callbacks of different thoughts.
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

        /** Thought IDs start at 1, so 0 is free for the summary. */
        const val SUMMARY_ID = 0

        private const val SHORT_TEXT_LIMIT = 40
    }
}
