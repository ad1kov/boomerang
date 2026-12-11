package hu.kadam.boomerang.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeCodeTest {

    private fun check(raw: String, text: String, minutes: Int?) =
        assertEquals(TimeCode.Result(text, minutes), TimeCode.parse(raw))

    @Test fun noCode() = check("pokemon cards", "pokemon cards", null)
    @Test fun plainMinutes() = check("pokemon cards +60", "pokemon cards", 60)
    @Test fun minuteSuffixes() {
        check("call mom +30m", "call mom", 30)
        check("call mom +30min", "call mom", 30)
    }
    @Test fun hours() = check("dentist +2h", "dentist", 120)
    @Test fun upperCaseHours() = check("dentist +2H", "dentist", 120)
    @Test fun codeAtStart() = check("+45 buy milk", "buy milk", 45)
    @Test fun codeInMiddle() = check("buy +10 milk", "buy milk", 10)
    @Test fun lastCodeWins() = check("a +5 b +20", "a +5 b", 20)
    @Test fun onlyCode() = check("+60", "", 60)
    @Test fun notAWord() {
        check("c++ +5", "c++", 5)
        check("score 3+4", "score 3+4", null)
        check("x +5k", "x +5k", null)
    }
    @Test fun zeroIsIgnoredButStripped() = check("idea +0", "idea", null)
    @Test fun cappedAtAWeek() = check("later +9999h", "later", 7 * 24 * 60)
    @Test fun trimsWhitespace() = check("  spaced   out  +15 ", "spaced out", 15)
}
