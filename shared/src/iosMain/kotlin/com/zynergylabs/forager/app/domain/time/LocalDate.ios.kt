package com.zynergylabs.forager.app.domain.time

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUUID
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneWithName

/**
 * The iPhone's [LocalDate] (dispatch 2026-12-26-02, piece A): a proleptic Gregorian date over [IsoDate], whose text,
 * parse, order and arithmetic follow `java.time.LocalDate` (checked against the JDK in `:app`'s `IsoDateJdkTest` and in
 * the common goldens). Failures throw `IllegalArgumentException` where the JDK throws `DateTimeException`, and
 * `ArithmeticException` on `Long` overflow as the JDK does.
 */
actual class LocalDate private constructor(
    private val year: Int,
    private val month: Int,
    private val day: Int,
) : Comparable<LocalDate> {
    actual fun getYear(): Int = year
    actual fun getMonthValue(): Int = month
    actual fun getDayOfMonth(): Int = day
    actual fun toEpochDay(): Long = IsoDate.epochDayOf(year, month, day)

    actual fun plusDays(daysToAdd: Long): LocalDate {
        if (daysToAdd == 0L) return this
        val sum = toEpochDay() + daysToAdd
        if (((toEpochDay() xor sum) and (daysToAdd xor sum)) < 0) throw ArithmeticException("long overflow")
        return ofEpochDay(sum)
    }

    override fun compareTo(other: LocalDate): Int = when {
        year != other.year -> year.compareTo(other.year)
        month != other.month -> month.compareTo(other.month)
        else -> day.compareTo(other.day)
    }

    override fun equals(other: Any?): Boolean =
        other is LocalDate && year == other.year && month == other.month && day == other.day

    /** The JDK's `LocalDate.hashCode()`, so a date hashes alike on both phones. */
    override fun hashCode(): Int = (year and -0x800) xor ((year shl 11) + (month shl 6) + day)

    override fun toString(): String = IsoDate.text(year, month, day)

    internal companion object {
        fun of(year: Int, month: Int, day: Int): LocalDate {
            require(IsoDate.isValid(year, month, day)) { "Invalid date $year-$month-$day" }
            return LocalDate(year, month, day)
        }

        fun ofEpochDay(epochDay: Long): LocalDate {
            val ymd = IsoDate.ymdOf(epochDay)
            return LocalDate(ymd.year, ymd.month, ymd.day)
        }
    }
}

actual fun localDateOf(year: Int, month: Int, dayOfMonth: Int): LocalDate = LocalDate.of(year, month, dayOfMonth)

actual fun localDateOfEpochDay(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

actual fun parseLocalDate(text: CharSequence): LocalDate {
    val ymd = IsoDate.parse(text) ?: throw IllegalArgumentException("Text '$text' could not be parsed as a date")
    return LocalDate.of(ymd.year, ymd.month, ymd.day)
}

actual fun localDateNow(): LocalDate = localDateAt(nowEpochMillis(), systemDefaultZone())

/**
 * A time zone on the iPhone: an `NSTimeZone`, whose offset at each instant is all the day rules read. Two zones with
 * the same id are equal, as two `ZoneId`s are.
 */
actual sealed class ZoneId {
    actual abstract fun getId(): String
    internal abstract val timeZone: NSTimeZone

    /** The zone's offset from UTC at [epochMillis], in milliseconds. */
    internal fun offsetMillisAt(epochMillis: Long): Long =
        timeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(epochMillis.floorDiv(1000L).toDouble())) * 1000L

    override fun equals(other: Any?): Boolean = other is ZoneId && getId() == other.getId()
    override fun hashCode(): Int = getId().hashCode()
    override fun toString(): String = getId()
}

private class FoundationZone(override val timeZone: NSTimeZone) : ZoneId() {
    override fun getId(): String = timeZone.name
}

/** The iPhone's current zone; `localTimeZone` follows a change of zone in Settings. */
actual fun systemDefaultZone(): ZoneId = FoundationZone(NSTimeZone.localTimeZone)

actual fun zoneOf(id: String): ZoneId =
    FoundationZone(NSTimeZone.timeZoneWithName(id) ?: throw IllegalArgumentException("Unknown time-zone ID: $id"))

actual fun LocalDate.startOfDayEpochMillis(zone: ZoneId): Long = IsoDate.startOfDayEpochMillis(toEpochDay(), zone::offsetMillisAt)

actual fun localDateAt(epochMillis: Long, zone: ZoneId): LocalDate =
    localDateOfEpochDay(IsoDate.epochDayAt(epochMillis, zone::offsetMillisAt))

/** `NSUUID`'s random (version 4) id, lower-cased to the JDK's form. */
actual fun newRecordId(): String = NSUUID().UUIDString.lowercase()

private fun nowEpochMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

internal actual fun zoneOffsetMillisAt(zone: ZoneId, epochMillis: Long): Long = zone.offsetMillisAt(epochMillis)
