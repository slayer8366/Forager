package com.zynergylabs.forager.app.domain.time

import com.zynergylabs.forager.app.domain.CivilDate

/**
 * The calendar arithmetic and ISO text behind the iPhone's [LocalDate] (dispatch 2026-12-26-02, piece A). Android never
 * calls this in production: its [LocalDate] is `java.time.LocalDate`. It lives in common code so that the JVM can check
 * it against the JDK (`IsoDateJdkTest` in `:app`, and the common goldens), which an iPhone-only file could not be.
 *
 * The proleptic Gregorian calendar over the JDK's range, years -999,999,999 to 999,999,999. The text is the JDK's
 * `LocalDate.toString()`; [parse] accepts exactly what `LocalDate.parse` (`ISO_LOCAL_DATE`, strict) accepts.
 */
object IsoDate {
    const val MIN_YEAR: Int = -999_999_999
    const val MAX_YEAR: Int = 999_999_999
    const val MIN_EPOCH_DAY: Long = -365_243_219_162L
    const val MAX_EPOCH_DAY: Long = 365_241_780_471L

    data class Ymd(val year: Int, val month: Int, val day: Int)

    fun isLeapYear(year: Int): Boolean = (year and 3) == 0 && (year % 100 != 0 || year % 400 == 0)

    fun lengthOfMonth(year: Int, month: Int): Int = when (month) {
        2 -> if (isLeapYear(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    /** Whether [year]-[month]-[day] is a date of the JDK's range. */
    fun isValid(year: Int, month: Int, day: Int): Boolean =
        year in MIN_YEAR..MAX_YEAR && month in 1..12 && day in 1..lengthOfMonth(year, month)

    /** Days from 1970-01-01, by Howard Hinnant's `days_from_civil` (public domain), the inverse of [CivilDate]. */
    fun epochDayOf(year: Int, month: Int, day: Int): Long {
        require(isValid(year, month, day)) { "Invalid date $year-$month-$day" }
        val y = year.toLong() - if (month <= 2) 1 else 0
        val era = (if (y >= 0) y else y - 399) / 400
        val yearOfEra = y - era * 400
        val shiftedMonth = if (month > 2) month - 3 else month + 9
        val dayOfYear = (153 * shiftedMonth + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era * 146_097L + dayOfEra - 719_468L
    }

    fun ymdOf(epochDay: Long): Ymd {
        require(epochDay in MIN_EPOCH_DAY..MAX_EPOCH_DAY) { "Epoch day $epochDay is outside the supported range" }
        val civil = CivilDate.fromEpochDay(epochDay)
        return Ymd(civil.year.toInt(), civil.month, civil.day)
    }

    /** `LocalDate.toString()`: four digits at least, `+` past 9999, `-` before 0000; month and day two digits each. */
    fun text(year: Int, month: Int, day: Int): String {
        val out = StringBuilder(16)
        when {
            year > 9999 -> out.append('+').append(year)
            year >= 0 -> out.append(year.toString().padStart(4, '0'))
            else -> out.append('-').append((-year.toLong()).toString().padStart(4, '0'))
        }
        out.append('-').append(twoDigits(month)).append('-').append(twoDigits(day))
        return out.toString()
    }

    private fun twoDigits(value: Int): String = if (value < 10) "0$value" else value.toString()

    /**
     * `LocalDate.parse(text)`'s answer, or `null` where it throws. The year is 4 to 10 ASCII digits after an optional sign:
     * a `+` only when more than 4 digits follow, no more than 4 digits without one, never minus zero; then `-`, exactly two
     * digits of month, `-`, exactly two of day, and nothing after; the date must exist and be in range.
     */
    fun parse(text: CharSequence): Ymd? {
        var i = 0
        val sign = text.getOrNull(0)
        val negative = sign == '-'
        if (sign == '+' || sign == '-') i++
        val yearStart = i
        var year = 0L
        while (i < text.length && i - yearStart < 10 && text[i].isAsciiDigit()) {
            year = year * 10 + (text[i] - '0')
            i++
        }
        val yearDigits = i - yearStart
        if (yearDigits < 4) return null
        when {
            negative -> if (year == 0L) return null
            sign == '+' -> if (yearDigits <= 4) return null
            else -> if (yearDigits > 4) return null
        }
        if (negative) year = -year
        if (year < MIN_YEAR || year > MAX_YEAR) return null
        if (text.getOrNull(i) != '-') return null
        val month = twoDigitsAt(text, i + 1) ?: return null
        if (text.getOrNull(i + 3) != '-') return null
        val day = twoDigitsAt(text, i + 4) ?: return null
        if (i + 6 != text.length) return null
        val y = year.toInt()
        return if (isValid(y, month, day)) Ymd(y, month, day) else null
    }

    private fun twoDigitsAt(text: CharSequence, at: Int): Int? {
        val a = text.getOrNull(at) ?: return null
        val b = text.getOrNull(at + 1) ?: return null
        if (!a.isAsciiDigit() || !b.isAsciiDigit()) return null
        return (a - '0') * 10 + (b - '0')
    }

    private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

    private const val MILLIS_PER_DAY: Long = 86_400_000L

    /**
     * The day of [epochMillis] in a zone whose offset at each instant [offsetMillisAt] gives: as
     * `Instant.atZone(zone).toLocalDate()`, the offset in effect at that instant added before the day is taken.
     */
    fun epochDayAt(epochMillis: Long, offsetMillisAt: (Long) -> Long): Long =
        (epochMillis + offsetMillisAt(epochMillis)).floorDiv(MILLIS_PER_DAY)

    /**
     * The first instant of [epochDay] in a zone whose offset at each instant [offsetMillisAt] gives, as
     * `LocalDate.atStartOfDay(zone)`: local midnight at the offset in effect then; if midnight comes twice (an overlap),
     * the earlier; if it never comes (a gap), the instant the gap begins, which the JDK reads as the first moment after
     * it (`ZoneOffsetTransition.getDateTimeAfter()`). A gap need not begin at midnight (Montreal's of 1919 began at 23:30),
     * so its instant is searched for, to the millisecond, between the two candidate midnights. Assumes at most one offset
     * change within a day either side of midnight (inferred for the tz database; `IsoDateJdkTest` checks every zone the
     * JDK knows around every change from 1900 to 2040).
     */
    fun startOfDayEpochMillis(epochDay: Long, offsetMillisAt: (Long) -> Long): Long {
        val localMidnight = epochDay * MILLIS_PER_DAY
        val before = offsetMillisAt(localMidnight - MILLIS_PER_DAY)
        val after = offsetMillisAt(localMidnight + MILLIS_PER_DAY)
        val valid = listOf(before, after).distinct()
            .map { offset -> localMidnight - offset }
            .filter { instant -> offsetMillisAt(instant) == localMidnight - instant }
        valid.minOrNull()?.let { return it }
        // A gap: the offset is still `before` at midnight-at-`after` and already `after` at midnight-at-`before`.
        var lo = localMidnight - after
        var hi = localMidnight - before
        check(lo < hi && offsetMillisAt(lo) == before && offsetMillisAt(hi) == after) {
            "No start of day $epochDay: offsets $before then $after do not bracket one gap"
        }
        while (hi - lo > 1) {
            val mid = lo + (hi - lo) / 2
            if (offsetMillisAt(mid) == before) lo = mid else hi = mid
        }
        return hi
    }
}
