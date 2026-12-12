package hu.kadam.boomerang.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RecurrenceTest {

    private val zone = ZoneId.of("Europe/Budapest")
    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()
    private fun next(base: String, minutes: Int, after: String) =
        Recurrence.nextAfter(at(base), minutes, at(after), zone)

    @Test fun doneOnTimeGivesNextOccurrence() =
        assertEquals(at("2026-12-13T09:00"), next("2026-12-12T09:00", 1440, "2026-12-12T15:00"))

    @Test fun missedOccurrencesAreSkipped() =
        assertEquals(at("2026-12-20T09:00"), next("2026-12-12T09:00", 1440, "2026-12-19T15:00"))

    @Test fun doneEarlyCountsForTheUpcomingOne() =
        assertEquals(at("2026-12-13T09:00"), next("2026-12-12T09:00", 1440, "2026-12-12T09:00"))

    @Test fun exactlyOnAnOccurrenceMovesPastIt() =
        assertEquals(at("2026-12-14T09:00"), next("2026-12-12T09:00", 1440, "2026-12-13T09:00"))

    @Test fun dailyKeepsWallClockAcrossDst() =
        assertEquals(at("2027-03-29T09:00"), next("2027-03-20T09:00", 1440, "2027-03-28T12:00"))

    @Test fun weekly() =
        assertEquals(at("2027-01-02T18:00"), next("2026-12-12T18:00", 7 * 1440, "2026-12-30T10:00"))

    @Test fun minutesAreExact() =
        assertEquals(at("2026-12-12T10:30"), next("2026-12-12T09:00", 45, "2026-12-12T10:00"))

    @Test fun stepBack() =
        assertEquals(at("2026-12-11T09:00"), Recurrence.step(at("2026-12-12T09:00"), 1440, -1, zone))
}
