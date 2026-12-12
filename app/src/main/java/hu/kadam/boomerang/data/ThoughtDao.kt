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

    @Query("SELECT * FROM thoughts WHERE done = 0")
    suspend fun openThoughts(): List<Thought>

    /** The earliest future return time (the alarm is set for this). */
    @Query("SELECT MIN(nextFireAt) FROM thoughts WHERE done = 0 AND nextFireAt > :now")
    suspend fun nextFireAfter(now: Long): Long?

    @Insert
    suspend fun insert(thought: Thought): Long

    @Query("UPDATE thoughts SET nextFireAt = :at WHERE id = :id AND done = 0")
    suspend fun setNextFireAt(id: Long, at: Long)

    @Query("UPDATE thoughts SET done = 1, doneAt = :at, nextFireAt = NULL WHERE id = :id")
    suspend fun markDone(id: Long, at: Long)

    @Query("UPDATE thoughts SET done = 0, doneAt = NULL, nextFireAt = :at WHERE id = :id")
    suspend fun reopen(id: Long, at: Long)

    @Query("UPDATE thoughts SET text = :text WHERE id = :id")
    suspend fun updateText(id: Long, text: String)

    @Query("UPDATE thoughts SET repeatMinutes = :minutes WHERE id = :id")
    suspend fun setRepeat(id: Long, minutes: Int?)

    @Query("DELETE FROM thoughts WHERE done = 1")
    suspend fun deleteDone()
}
