package hu.kadam.boomerang.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Database operations. Room generates the SQL code for these at compile time. */
@Dao
interface ThoughtDao {

    /** Every thought, for the list view. Being a `Flow`, the list updates itself on every change. */
    @Query("SELECT * FROM thoughts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Thought>>

    @Query("SELECT * FROM thoughts WHERE id = :id")
    suspend fun get(id: Long): Thought?

    /** Everything that can still come back: open thoughts, and recurring ones even when done. */
    @Query("SELECT * FROM thoughts WHERE done = 0 OR repeatMinutes IS NOT NULL")
    suspend fun activeThoughts(): List<Thought>

    /** The earliest future return time (the alarm is set for this). */
    @Query(
        "SELECT MIN(nextFireAt) FROM thoughts " +
            "WHERE (done = 0 OR repeatMinutes IS NOT NULL) AND nextFireAt > :now",
    )
    suspend fun nextFireAfter(now: Long): Long?

    @Insert
    suspend fun insert(thought: Thought): Long

    @Query("UPDATE thoughts SET nextFireAt = :at WHERE id = :id AND done = 0")
    suspend fun setNextFireAt(id: Long, at: Long)

    @Query("UPDATE thoughts SET done = 1, doneAt = :at, nextFireAt = NULL WHERE id = :id")
    suspend fun markDone(id: Long, at: Long)

    @Query("UPDATE thoughts SET done = 0, doneAt = NULL, nextFireAt = :at WHERE id = :id")
    suspend fun reopen(id: Long, at: Long)

    /** Recurring thought done: it waits, checked off, for its next occurrence. */
    @Query(
        "UPDATE thoughts SET done = 1, doneAt = :at, occurrenceAt = :next, nextFireAt = :next " +
            "WHERE id = :id",
    )
    suspend fun completeOccurrence(id: Long, at: Long, next: Long)

    /** Recurring thought un-checked: back to the occurrence it was done for. */
    @Query(
        "UPDATE thoughts SET done = 0, doneAt = NULL, occurrenceAt = :occurrence, nextFireAt = :at " +
            "WHERE id = :id",
    )
    suspend fun reopenOccurrence(id: Long, at: Long, occurrence: Long)

    /** A recurring thought's next occurrence is due: it is open again. */
    @Query("UPDATE thoughts SET done = 0, doneAt = NULL WHERE id = :id")
    suspend fun startOccurrence(id: Long)

    @Query("UPDATE thoughts SET text = :text WHERE id = :id")
    suspend fun updateText(id: Long, text: String)

    @Query(
        "UPDATE thoughts SET repeatMinutes = :minutes, occurrenceAt = :occurrence, " +
            "nextFireAt = :nextFireAt WHERE id = :id",
    )
    suspend fun setRecurrence(id: Long, minutes: Int?, occurrence: Long?, nextFireAt: Long?)

    @Query("DELETE FROM thoughts WHERE id = :id")
    suspend fun delete(id: Long)

    /** Clears checked-off ordinary thoughts; recurring ones stay. */
    @Query("DELETE FROM thoughts WHERE done = 1 AND repeatMinutes IS NULL")
    suspend fun deleteDone()
}
