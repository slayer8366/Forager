package com.zynergylabs.forager.app.domain

/**
 * A moment as `java.time.Instant.ofEpochMilli(millis).toString()` prints it, in common code (dispatch 2026-12-07-01):
 * the UTC date and time, seconds always, `.SSS` only when the milliseconds are not zero, then `Z`. A year past 9999
 * carries a `+`, a year before 0000 a `-` and at least four digits. Every `Long` has an answer.
 */
object IsoInstantText {

    fun ofEpochMilli(epochMillis: Long): String {
        val seconds = epochMillis.floorDiv(1000L)
        val millis = epochMillis.mod(1000L).toInt()
        val day = seconds.floorDiv(86_400L)
        val secondOfDay = seconds.mod(86_400L).toInt()
        val date = CivilDate.fromEpochDay(day)
        val text = StringBuilder()
        appendYear(text, date.year)
        text.append('-').append(pad(date.month, 2)).append('-').append(pad(date.day, 2))
        text.append('T').append(pad(secondOfDay / 3600, 2)).append(':').append(pad(secondOfDay / 60 % 60, 2))
        text.append(':').append(pad(secondOfDay % 60, 2))
        if (millis > 0) text.append('.').append(pad(millis, 3))
        text.append('Z')
        return text.toString()
    }

    private fun appendYear(text: StringBuilder, year: Long) {
        when {
            year > 9999 -> text.append(year) // PLANT: no '+' past 9999 (shared-gpx-delete-revert)
            year >= 0 -> text.append(year.toString().padStart(4, '0'))
            else -> text.append('-').append((-year).toString().padStart(4, '0'))
        }
    }

    internal fun pad(value: Int, width: Int): String = value.toString().padStart(width, '0')
}

/**
 * The proleptic Gregorian date of a day counted from 1970-01-01 (day 0), by Howard Hinnant's `civil_from_days`
 * (public domain, "chrono-Compatible Low-Level Date Algorithms"), in `Long` so every day an epoch millisecond reaches
 * fits.
 */
internal object CivilDate {
    data class Ymd(val year: Long, val month: Int, val day: Int)

    fun fromEpochDay(epochDay: Long): Ymd {
        val z = epochDay + 719_468L
        val era = (if (z >= 0) z else z - 146_096L) / 146_097L
        val dayOfEra = z - era * 146_097L
        val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val shiftedMonth = (5 * dayOfYear + 2) / 153
        val day = (dayOfYear - (153 * shiftedMonth + 2) / 5 + 1).toInt()
        val month = (if (shiftedMonth < 10) shiftedMonth + 3 else shiftedMonth - 9).toInt()
        val year = yearOfEra + era * 400 + if (month <= 2) 1 else 0
        return Ymd(year, month, day)
    }
}
