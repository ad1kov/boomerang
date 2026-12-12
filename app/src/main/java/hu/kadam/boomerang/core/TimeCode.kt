package hu.kadam.boomerang.core

/**
 * Parses the optional codes in a captured thought, e.g. "water the plants +2h -3d".
 *
 * - `+N` sets when the thought comes back the first time (instead of the default delay).
 * - `-N` makes it recurring: it comes back every N, even after "✓ Done".
 *
 * N is minutes by default; `m`/`min`, `h`, `d` and `w` set the unit (`+90`, `+2h`, `-1d`, `-2w`).
 * A code has to be a separate word; if there are several of the same sign, the last one wins.
 */
object TimeCode {

    data class Result(val text: String, val firstMinutes: Int? = null, val repeatMinutes: Int? = null)

    private val pattern =
        Regex("""(?<=^|\s)([+-])(\d{1,4})\s*(min|m|h|d|w)?(?=\s|$)""", RegexOption.IGNORE_CASE)

    /** At most a year, so a typo can't push a thought out forever. */
    const val MAX_MINUTES = 365 * 24 * 60

    fun parse(raw: String): Result {
        val matches = pattern.findAll(raw).toList()
        val first = matches.lastOrNull { it.groupValues[1] == "+" }
        val repeat = matches.lastOrNull { it.groupValues[1] == "-" }
        var text = raw
        listOfNotNull(first, repeat).sortedByDescending { it.range.first }
            .forEach { text = text.removeRange(it.range) }
        return Result(
            text = text.replace(Regex("""\s+"""), " ").trim(),
            firstMinutes = first?.let(::minutes),
            repeatMinutes = repeat?.let(::minutes),
        )
    }

    /** A zero amount is stripped from the text but ignored. */
    private fun minutes(match: MatchResult): Int? {
        val amount = match.groupValues[2].toLong()
        if (amount == 0L) return null
        val unit = when (match.groupValues[3].lowercase()) {
            "h" -> 60
            "d" -> 24 * 60
            "w" -> 7 * 24 * 60
            else -> 1
        }
        return (amount * unit).coerceAtMost(MAX_MINUTES.toLong()).toInt()
    }
}
