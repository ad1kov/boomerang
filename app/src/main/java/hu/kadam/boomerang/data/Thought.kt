package hu.kadam.boomerang.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Egy rögzített gondolat – az adatbázis egyetlen táblájának egy sora.
 *
 * @property nextFireAt Mikor kell (vagy mikor kellett utoljára) megjelennie az értesítésnek,
 *   epoch milliszekundumban. Ha a jövőben van, a gondolat "úton van visszafelé". Ha a múltban,
 *   akkor elvileg épp látszik az értesítés. Kész gondolatnál `null`.
 */
@Entity(tableName = "thoughts")
data class Thought(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val nextFireAt: Long? = null,
)
