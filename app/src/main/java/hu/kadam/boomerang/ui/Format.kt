package hu.kadam.boomerang.ui

import android.content.Context
import hu.kadam.boomerang.R

/** 15 → "15 min", 120 → "2 h", 1440 → "1 d", 10080 → "1 w". */
fun formatDuration(context: Context, minutes: Int): String = when {
    minutes % WEEK == 0 -> context.getString(R.string.duration_w, minutes / WEEK)
    minutes % DAY == 0 -> context.getString(R.string.duration_d, minutes / DAY)
    minutes % 60 == 0 -> context.getString(R.string.duration_h, minutes / 60)
    else -> context.getString(R.string.duration_min, minutes)
}

/** "in 12 min", "in 2 h 5 min", "in 3 d 4 h". Rounded up, so it never says "in 0 min". */
fun formatCountdown(context: Context, millis: Long): String {
    val minutes = ((millis + 59_999) / 60_000).toInt()
    val d = minutes / DAY
    val h = minutes % DAY / 60
    val m = minutes % 60
    return when {
        d > 0 && h == 0 -> context.getString(R.string.countdown_d, d)
        d > 0 -> context.getString(R.string.countdown_d_h, d, h)
        h == 0 -> context.getString(R.string.countdown_min, m)
        m == 0 -> context.getString(R.string.countdown_h, h)
        else -> context.getString(R.string.countdown_h_min, h, m)
    }
}

/** The "+" code as it is usually typed: 60 → "+60", 120 → "+2h", 2880 → "+2d". */
fun formatTimeCode(minutes: Int): String = when {
    minutes % WEEK == 0 -> "+${minutes / WEEK}w"
    minutes % DAY == 0 -> "+${minutes / DAY}d"
    minutes >= 60 && minutes % 60 == 0 -> "+${minutes / 60}h"
    else -> "+$minutes"
}

private const val DAY = 24 * 60
private const val WEEK = 7 * DAY
