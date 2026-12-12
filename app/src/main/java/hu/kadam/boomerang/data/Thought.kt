package hu.kadam.boomerang.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A captured thought: one row of the database's only table.
 *
 * @property nextFireAt When the notification should (or last did) appear, in epoch milliseconds.
 *   In the future: the thought is on its way back. In the past: its notification should currently
 *   be showing. `null` once the thought is done.
 * @property timeCodeMinutes The time code it was captured with (e.g. 60 for "+60"), if any.
 * @property repeatMinutes How long it stays away after each swipe-away, if set for this thought.
 *   `null` means it follows the app-wide return delay.
 */
@Entity(tableName = "thoughts")
data class Thought(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val nextFireAt: Long? = null,
    val timeCodeMinutes: Int? = null,
    val repeatMinutes: Int? = null,
)
