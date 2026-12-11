package hu.kadam.boomerang.core

import hu.kadam.boomerang.data.Thought
import hu.kadam.boomerang.data.ThoughtDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Az app "agya": minden művelet (mentés, kész, elsöprés, ébresztő, újraindulás) ide fut be,
 * így ugyanaz a logika érvényes a csempéről, a listából és az értesítésről indított lépésekre.
 *
 * A [mutex] gondoskodik róla, hogy két egyszerre érkező esemény (pl. ébresztő és "Kész" gomb)
 * ne zavarja össze egymást.
 */
class ThoughtRepository(
    private val dao: ThoughtDao,
    private val notifier: Notifier,
    private val scheduler: AlarmScheduler,
    private val settings: Settings,
) {
    private val mutex = Mutex()

    fun observeAll(): Flow<List<Thought>> = dao.observeAll()

    /** Új gondolat: nincs azonnali értesítés, csak [Settings.returnDelayMillis] múlva. */
    suspend fun add(text: String) = mutex.withLock {
        val now = System.currentTimeMillis()
        dao.insert(Thought(text = text, createdAt = now, nextFireAt = now + settings.returnDelayMillis))
        scheduleNext()
    }

    /** "✓ Kész" az értesítésen vagy a listában: soha többé nem jön vissza. */
    suspend fun markDone(id: Long) = mutex.withLock {
        dao.markDone(id, System.currentTimeMillis())
        notifier.cancel(id)
        scheduleNext()
    }

    /** Az értesítést elsöpörték: újra visszajön a megadott idő múlva. */
    suspend fun onDismissed(id: Long) = mutex.withLock {
        val thought = dao.get(id) ?: return@withLock
        if (thought.done) return@withLock
        dao.setNextFireAt(id, System.currentTimeMillis() + settings.returnDelayMillis)
        notifier.updateSummary(removed = setOf(id))
        scheduleNext()
    }

    /**
     * Megjeleníti az összes esedékes gondolatot, amelyiknek még nem látszik az értesítése, majd
     * beállítja a következő ébresztőt. Ezt hívja az ébresztő, az újraindulás, az app-frissítés és
     * az app megnyitása is – így ha bármi elveszne (pl. újraindítás), itt pótlódik.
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

    private suspend fun scheduleNext() {
        scheduler.set(dao.nextFireAfter(System.currentTimeMillis() + DUE_TOLERANCE_MS))
    }

    private companion object {
        /** Az ébresztő néha pár ezredmásodperccel korábban szól; ezen belül esedékesnek számít. */
        const val DUE_TOLERANCE_MS = 2_000L
    }
}
