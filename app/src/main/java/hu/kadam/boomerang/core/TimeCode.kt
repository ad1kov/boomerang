package hu.kadam.boomerang.core

/**
 * Parses an optional time code in a captured thought, e.g. "pokemon cards +60".
 *
 * Accepted forms (as a separate word, anywhere in the text; the last one wins):
 * `+60` / `+60m` / `+60min` = 60 minutes, `+2h` = 2 hours.
 * The time code only sets when the thought comes back the first time; after a swipe-away the
 * normal return delay applies again.
 */
object TimeCode {

    data class Result(val text: String, val minutes: Int?)

    private val pattern = Regex("""(?<=^|\s)\+(\d{1,4})\s*(m|min|h)?(?=\s|$)""", RegexOption.IGNORE_CASE)

    /** At most a week, so a typo can't push a thought out forever. */
    private const val MAX_MINUTES = 7 * 24 * 60

    fun parse(raw: String): Result {
        val match = pattern.findAll(raw).lastOrNull() ?: return Result(raw.trim(), null)
        val amount = match.groupValues[1].toInt()
        val minutes = if (match.groupValues[2].equals("h", ignoreCase = true)) amount * 60 else amount
        val text = raw.removeRange(match.range).replace(Regex("""\s+"""), " ").trim()
        return Result(text, minutes.coerceIn(1, MAX_MINUTES).takeIf { amount > 0 })
    }
}
