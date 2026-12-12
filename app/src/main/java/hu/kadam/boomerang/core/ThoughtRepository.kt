package hu.kadam.boomerang.core

import hu.kadam.boomerang.data.Thought
import hu.kadam.boomerang.data.ThoughtDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The app's "brain": every action (capture, done, dismissal, alarm, reboot) goes through here, so
 * the same logic applies whether it starts from the tile, the list or a notification.
 *
 * The [mutex] keeps two simultaneous events (e.g. the alarm and a Done tap) from interfering.
 */
class ThoughtRepository(
    private val dao: ThoughtDao,
    private val notifier: Notifier,
    private val scheduler: AlarmScheduler,
    private val settings: Settings,
) {
    private val mutex = Mutex()

    fun observeAll(): Flow<List<Thought>> = dao.observeAll()

    /**
     * New thought: no immediate notification, only after the return delay, or after the time code
     * in the text (e.g. "+60"), which is stripped from the saved text.
     */
    suspend fun add(rawText: String) = mutex.withLock {
        val (text, minutes) = TimeCode.parse(rawText)
        if (text.isEmpty()) return@withLock
        val now = System.currentTimeMillis()
        val delay = minutes?.let { it * 60_000L } ?: settings.returnDelayMillis
        dao.insert(
            Thought(text = text, createdAt = now, nextFireAt = now + delay, timeCodeMinutes = minutes),
        )
        scheduleNext()
    }

    /** Un-checks a done thought: it is open again and comes back after its repeat interval. */
    suspend fun reopen(id: Long) = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock
        dao.reopen(id, System.currentTimeMillis() + repeatMillis(thought))
        scheduleNext()
    }

    /**
     * Sets how long this thought stays away after each swipe-away (`null`: follow the default).
     * Takes effect from the next swipe-away; a thought already on its way keeps its time.
     */
    suspend fun setRepeat(id: Long, minutes: Int?) = mutex.withLock {
        dao.setRepeat(id, minutes)
    }

    /** Changes a thought's text; a visible notification is updated silently. */
    suspend fun updateText(id: Long, text: String) = mutex.withLock {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return@withLock
        dao.updateText(id, trimmed)
        if (id in notifier.activeThoughtIds()) {
            dao.get(id)?.let { notifier.show(it) }
        }
    }

    /** "✓ Done" on the notification or in the list: it never comes back. */
    suspend fun markDone(id: Long) = mutex.withLock {
        dao.markDone(id, System.currentTimeMillis())
        notifier.cancel(id)
        scheduleNext()
    }

    /** The notification was swiped away: it comes back after the delay again. */
    suspend fun onDismissed(id: Long) = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock
        if (thought.done) return@withLock
        dao.setNextFireAt(id, System.currentTimeMillis() + repeatMillis(thought))
        notifier.updateSummary(removed = setOf(id))
        scheduleNext()
    }

    /**
     * Shows every due thought whose notification isn't already visible, then sets the next alarm.
     * Called by the alarm, on reboot, on app update and when the app is opened, so anything that got
     * lost (e.g. through a reboot) is restored here.
     */
    suspend fun processDue() = mutex.withLock {
        val now = System.currentTimeMillis()
        val visible = notifier.activeThoughtIds()
        dao.openThoughts()
            .filter { (it.nextFireAt ?: Long.MAX_VALUE) <= now + DUE_TOLERANCE_MS && it.id !in visible }
            .sortedBy { it.createdAt }
            .forEach { notifier.show(it) }
        scheduleNext()
    }

    suspend fun deleteDone() = mutex.withLock { dao.deleteDone() }

    /** The thought's own repeat interval, or the app-wide delay if it has none. */
    private fun repeatMillis(thought: Thought): Long =
        thought.repeatMinutes?.let { it * 60_000L } ?: settings.returnDelayMillis

    private suspend fun scheduleNext() {
        scheduler.set(dao.nextFireAfter(System.currentTimeMillis() + DUE_TOLERANCE_MS))
    }

    private companion object {
        /** Alarms sometimes fire a few ms early; anything within this window counts as due. */
        const val DUE_TOLERANCE_MS = 2_000L
    }
}
