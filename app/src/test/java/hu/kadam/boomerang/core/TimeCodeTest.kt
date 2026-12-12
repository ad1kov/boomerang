package hu.kadam.boomerang.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeCodeTest {

    private fun check(raw: String, text: String, first: Int? = null, repeat: Int? = null) =
        assertEquals(TimeCode.Result(text, first, repeat), TimeCode.parse(raw))

    @Test fun noCode() = check("pokemon cards", "pokemon cards")
    @Test fun plainMinutes() = check("pokemon cards +60", "pokemon cards", first = 60)
    @Test fun minuteSuffixes() {
        check("call mom +30m", "call mom", first = 30)
        check("call mom +30min", "call mom", first = 30)
    }
    @Test fun hours() = check("dentist +2h", "dentist", first = 120)
    @Test fun upperCaseHours() = check("dentist +2H", "dentist", first = 120)
    @Test fun daysAndWeeks() {
        check("taxes +2d", "taxes", first = 2 * 1440)
        check("taxes +1w", "taxes", first = 7 * 1440)
    }
    @Test fun codeAtStart() = check("+45 buy milk", "buy milk", first = 45)
    @Test fun codeInMiddle() = check("buy +10 milk", "buy milk", first = 10)
    @Test fun lastCodeWins() = check("a +5 b +20", "a +5 b", first = 20)
    @Test fun onlyCode() = check("+60", "", first = 60)
    @Test fun notAWord() {
        check("c++ +5", "c++", first = 5)
        check("score 3+4", "score 3+4")
        check("x +5k", "x +5k")
        check("co-op -5x", "co-op -5x")
    }
    @Test fun zeroIsIgnoredButStripped() = check("idea +0", "idea")
    @Test fun cappedAtAYear() = check("later +9999h", "later", first = TimeCode.MAX_MINUTES)
    @Test fun trimsWhitespace() = check("  spaced   out  +15 ", "spaced out", first = 15)

    @Test fun repeat() = check("water plants -3d", "water plants", repeat = 3 * 1440)
    @Test fun repeatMinutes() = check("stretch -45", "stretch", repeat = 45)
    @Test fun firstAndRepeat() = check("plants +2h -1w", "plants", first = 120, repeat = 7 * 1440)
    @Test fun repeatBeforeFirst() = check("-1d +30 plants", "plants", first = 30, repeat = 1440)
}
