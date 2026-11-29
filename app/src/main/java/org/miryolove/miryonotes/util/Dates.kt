package org.miryolove.miryonotes.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Small date formatter with Russian month names, no external dependencies. */
object Dates {

    private val locale = Locale("ru", "RU")

    fun time(millis: Long): String = SimpleDateFormat("HH:mm", locale).format(Date(millis))

    fun short(millis: Long): String {
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = millis }

        if (sameDay(now, then)) return time(millis)

        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        if (sameDay(yesterday, then)) return "Вчера"

        val pattern = if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) "d MMM" else "d MMM yyyy"
        return SimpleDateFormat(pattern, locale).format(Date(millis))
    }

    fun full(millis: Long): String =
        SimpleDateFormat("d MMMM yyyy, HH:mm", locale).format(Date(millis))

    private fun sameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
