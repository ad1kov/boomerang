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
 * Two kinds of thoughts:
 * - **ordinary**: "✓ Done" finishes it for good;
 * - **recurring** (captured with e.g. "-1d", or set from the list): "✓ Done" only finishes the
 *   current occurrence, and it comes back on a fixed rhythm (see [Recurrence]).
 *
 * Until done, both kinds come back after the return delay whenever they are swiped away.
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
     * New thought: no immediate notification, only after the return delay, or after its "+" time
     * code. A "-" code makes it recurring, counted from that first return. Both codes are stripped
     * from the saved text.
     */
    suspend fun add(rawText: String) = mutex.withLock {
        val code = TimeCode.parse(rawText)
        if (code.text.isEmpty()) return@withLock
        val now = System.currentTimeMillis()
        val firstAt = now + (code.firstMinutes?.let { it * 60_000L } ?: settings.returnDelayMillis)
        dao.insert(
            Thought(
                text = code.text,
                createdAt = now,
                nextFireAt = firstAt,
                timeCodeMinutes = code.firstMinutes,
                repeatMinutes = code.repeatMinutes,
                occurrenceAt = firstAt.takeIf { code.repeatMinutes != null },
            ),
        )
        scheduleNext()
    }

    /**
     * "✓ Done" on the notification or in the list. An ordinary thought never comes back; a
     * recurring one waits for its next occurrence. Done before the current occurrence was even
     * due, it counts for that one.
     */
    suspend fun markDone(id: Long) = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock
        val now = System.currentTimeMillis()
        val repeat = thought.repeatMinutes
        if (repeat == null) {
            dao.markDone(id, now)
        } else {
            val occurrence = thought.occurrenceAt ?: now
            dao.completeOccurrence(id, now, Recurrence.nextAfter(occurrence, repeat, maxOf(now, occurrence)))
        }
        notifier.cancel(id)
        scheduleNext()
    }

    /** Un-checks a done thought: it is open again and comes back after the return delay. */
    suspend fun reopen(id: Long) = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock
        val at = System.currentTimeMillis() + settings.returnDelayMillis
        val repeat = thought.repeatMinutes
        val upcoming = thought.occurrenceAt
        if (repeat != null && upcoming != null) {
            // Back to the occurrence it was done for, so doing it again skips nothing.
            dao.reopenOccurrence(id, at, Recurrence.step(upcoming, repeat, -1))
        } else {
            dao.reopen(id, at)
        }
        scheduleNext()
    }

    /**
     * Makes a thought recurring, changes its interval, or (with `null`) makes it ordinary again.
     * An open thought keeps its current return time; a done one is rescheduled to its next
     * occurrence with the new interval.
     */
    suspend fun setRecurrence(id: Long, minutes: Int?) = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock
        val now = System.currentTimeMillis()
        when {
            minutes == null ->
                // A done thought has nothing left to wait for.
                dao.setRecurrence(id, null, null, thought.nextFireAt.takeIf { !thought.done })

            !thought.done ->
                dao.setRecurrence(id, minutes, thought.occurrenceAt ?: thought.nextFireAt ?: now, thought.nextFireAt)

            else -> {
                // The occurrence it was done for, or simply when it was checked off.
                val oldRepeat = thought.repeatMinutes
                val upcoming = thought.occurrenceAt
                val completed =
                    if (oldRepeat != null && upcoming != null) Recurrence.step(upcoming, oldRepeat, -1)
                    else thought.doneAt ?: now
                val next = Recurrence.nextAfter(completed, minutes, now)
                dao.setRecurrence(id, minutes, next, next)
            }
        }
        scheduleNext()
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

    /** The notification was swiped away: it comes back after the return delay. */
    suspend fun onDismissed(id: Long) = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock
        if (thought.done) return@withLock
        dao.setNextFireAt(id, System.currentTimeMillis() + settings.returnDelayMillis)
        notifier.updateSummary(removed = setOf(id))
        scheduleNext()
    }

    /**
     * Shows every due thought whose notification isn't already visible, then sets the next alarm.
     * A done recurring thought whose next occurrence is due becomes open again here. Called by the
     * alarm, on reboot, on app update and when the app is opened, so anything that got lost (e.g.
     * through a reboot) is restored here.
     */
    suspend fun processDue() = mutex.withLock {
        val now = System.currentTimeMillis()
        val visible = notifier.activeThoughtIds()
        dao.activeThoughts()
            .filter { (it.nextFireAt ?: Long.MAX_VALUE) <= now + DUE_TOLERANCE_MS && it.id !in visible }
            .sortedBy { it.createdAt }
            .forEach { thought ->
                if (thought.done) dao.startOccurrence(thought.id)
                notifier.show(thought.copy(done = false, doneAt = null))
            }
        scheduleNext()
    }

    /** Deletes one thought (any kind) and returns it, so the deletion can be undone with [restore]. */
    suspend fun delete(id: Long): Thought? = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock null
        dao.delete(id)
        notifier.cancel(id)
        scheduleNext()
        thought
    }

    /** Puts a deleted thought back exactly as it was; if it is due, its notification returns too. */
    suspend fun restore(thought: Thought) {
        mutex.withLock { dao.insert(thought) }
        processDue()
    }

    suspend fun deleteDone() = mutex.withLock { dao.deleteDone() }

    private suspend fun scheduleNext() {
        scheduler.set(dao.nextFireAfter(System.currentTimeMillis() + DUE_TOLERANCE_MS))
    }

    private companion object {
        /** Alarms sometimes fire a few ms early; anything within this window counts as due. */
        const val DUE_TOLERANCE_MS = 2_000L
    }
}
