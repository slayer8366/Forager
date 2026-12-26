package com.zynergylabs.forager.app.domain.time

/**
 * The journal's calendar date in common code (dispatch 2026-12-26-02, piece A; the planner's ruling Q1 (a)). On Android
 * this **is** `java.time.LocalDate` (`actual typealias`), so the journal's models and repositories can move into `:shared`
 * without one `:app` file changing and with every stored date written by the same `toString()` and read by the same
 * `parse` as before. On the iPhone it is a small class over [IsoDate], whose text and parse follow the JDK's
 * (`docs/audits/2026-12-26-shared-journal-storage.md`, section 12).
 *
 * Only what common code calls is declared. The members are functions, not properties, because a Java getter matches an
 * `expect fun`; a caller in common code writes `date.getYear()`, which on Android is the same JDK call.
 * [toString] is the ISO text (`yyyy-MM-dd`, a `+` before a year past 9999, a `-` before a year before 0000).
 *
 * No `Comparable` here: the JDK's class is `Comparable<ChronoLocalDate>`, and Kotlin refused it as the actual of
 * `compareTo(other: LocalDate)` (commit b2b4388be). Common code orders dates by [toEpochDay], which is calendar order.
 */
expect class LocalDate {
    fun getYear(): Int
    fun getMonthValue(): Int
    fun getDayOfMonth(): Int
    fun toEpochDay(): Long
    fun plusDays(daysToAdd: Long): LocalDate
}

/** `LocalDate.of(year, month, dayOfMonth)`: throws for a date that does not exist (on Android, `DateTimeException`). */
expect fun localDateOf(year: Int, month: Int, dayOfMonth: Int): LocalDate

/** `LocalDate.ofEpochDay(epochDay)`: day 0 is 1970-01-01; throws outside `LocalDate.MIN` to `LocalDate.MAX`. */
expect fun localDateOfEpochDay(epochDay: Long): LocalDate

/** `LocalDate.parse(text)`: ISO `yyyy-MM-dd` as the JDK's `ISO_LOCAL_DATE` reads it, strictly; throws for anything else. */
expect fun parseLocalDate(text: CharSequence): LocalDate

/** `LocalDate.now()`: today in the phone's time zone. */
expect fun localDateNow(): LocalDate

/**
 * A time zone. On Android `java.time.ZoneId` itself, so a caller that passes `ZoneId.of(...)` or `ZoneId.systemDefault()`
 * to a moved use case compiles and runs as before. `sealed`, because the JDK's `ZoneId` is a sealed class and Kotlin
 * refused an `abstract` expect for it (commit b2b4388be).
 */
expect sealed class ZoneId {
    abstract fun getId(): String
}

/** `ZoneId.systemDefault()`. */
expect fun systemDefaultZone(): ZoneId

/** `ZoneId.of(id)` for a region id such as `"UTC"` or `"Europe/London"`; throws for an unknown one. */
expect fun zoneOf(id: String): ZoneId

/** `date.atStartOfDay(zone).toInstant().toEpochMilli()`: in a gap at midnight, the first moment after it. */
expect fun LocalDate.startOfDayEpochMillis(zone: ZoneId): Long

/** `Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()`. */
expect fun localDateAt(epochMillis: Long, zone: ZoneId): LocalDate

/** A new record id: `UUID.randomUUID().toString()` on Android (36 characters, lower-case hex). */
expect fun newRecordId(): String

/**
 * The zone's offset from UTC at [epochMillis], in milliseconds: on Android `zone.rules.getOffset(instant)`. What the iPhone's
 * day rules read, and what the common tests compare with the goldens' tzdata, so a difference of zone data reads as that.
 */
internal expect fun zoneOffsetMillisAt(zone: ZoneId, epochMillis: Long): Long
