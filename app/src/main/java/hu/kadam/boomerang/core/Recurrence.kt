package hu.kadam.boomerang.core

import java.time.Instant
import java.time.ZoneId

/**
 * Date math for recurring thoughts. They keep a fixed rhythm: occurrences are `base + k·interval`,
 * no matter when "✓ Done" was tapped, and missed occurrences don't pile up.
 *
 * Whole-day intervals follow the calendar, so "every day at 9:00" stays at 9:00 across daylight
 * saving changes.
 */
object Recurrence {

    private const val DAY = 24 * 60

    /** Moves [at] by [times] intervals (negative: backwards). */
    fun step(at: Long, minutes: Int, times: Long = 1, zone: ZoneId = ZoneId.systemDefault()): Long =
        if (minutes % DAY == 0) {
            Instant.ofEpochMilli(at).atZone(zone).plusDays(minutes / DAY * times).toInstant().toEpochMilli()
        } else {
            at + minutes * 60_000L * times
        }

    /** The first occurrence after [base] (`base + k·interval`, k ≥ 1) that is later than [after]. */
    fun nextAfter(base: Long, minutes: Int, after: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        // Jump close in one go (a daylight saving shift can make the estimate one step off), then
        // walk forward to the exact one.
        val estimate = (after - base) / (minutes * 60_000L)
        var times = (estimate - 1).coerceAtLeast(1)
        var at = step(base, minutes, times, zone)
        while (at <= after) at = step(base, minutes, ++times, zone)
        return at
    }
}
