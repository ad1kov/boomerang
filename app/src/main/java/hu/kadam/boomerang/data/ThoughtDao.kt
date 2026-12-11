package hu.kadam.boomerang.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Az adatbázis-műveletek. A Room fordításkor generálja hozzájuk a tényleges SQL-kódot. */
@Dao
interface ThoughtDao {

    /** Minden gondolat, a lista nézethez. A `Flow` miatt a lista magától frissül változáskor. */
    @Query("SELECT * FROM thoughts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Thought>>

    @Query("SELECT * FROM thoughts WHERE id = :id")
    suspend fun get(id: Long): Thought?

    @Query("SELECT * FROM thoughts WHERE done = 0")
    suspend fun openThoughts(): List<Thought>

    /** A legközelebbi jövőbeli visszatérés időpontja (erre állítjuk be az ébresztőt). */
    @Query("SELECT MIN(nextFireAt) FROM thoughts WHERE done = 0 AND nextFireAt > :now")
    suspend fun nextFireAfter(now: Long): Long?

    @Insert
    suspend fun insert(thought: Thought): Long

    @Query("UPDATE thoughts SET nextFireAt = :at WHERE id = :id AND done = 0")
    suspend fun setNextFireAt(id: Long, at: Long)

    @Query("UPDATE thoughts SET done = 1, doneAt = :at, nextFireAt = NULL WHERE id = :id")
    suspend fun markDone(id: Long, at: Long)

    @Query("DELETE FROM thoughts WHERE done = 1")
    suspend fun deleteDone()
}
