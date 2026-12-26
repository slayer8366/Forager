package com.zynergylabs.forager.app.domain.time

import java.time.Instant
import java.util.UUID

// Android's half of the date seam (dispatch 2026-12-26-02, piece A): the JDK's own types and the same calls the journal's
// `:app` code makes today, so nothing Android stores or shows can change by construction.

/** `java.time.LocalDate` itself. */
actual typealias LocalDate = java.time.LocalDate

/** `java.time.ZoneId` itself. */
actual typealias ZoneId = java.time.ZoneId

actual fun localDateOf(year: Int, month: Int, dayOfMonth: Int): LocalDate = java.time.LocalDate.of(year, month, dayOfMonth)

actual fun localDateOfEpochDay(epochDay: Long): LocalDate = java.time.LocalDate.ofEpochDay(epochDay)

actual fun parseLocalDate(text: CharSequence): LocalDate = java.time.LocalDate.parse(text)

actual fun localDateNow(): LocalDate = java.time.LocalDate.now()

actual fun systemDefaultZone(): ZoneId = java.time.ZoneId.systemDefault()

actual fun zoneOf(id: String): ZoneId = java.time.ZoneId.of(id)

actual fun LocalDate.startOfDayEpochMillis(zone: ZoneId): Long = atStartOfDay(zone).toInstant().toEpochMilli()

actual fun localDateAt(epochMillis: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

actual fun newRecordId(): String = UUID.randomUUID().toString()

internal actual fun zoneOffsetMillisAt(zone: ZoneId, epochMillis: Long): Long =
    zone.rules.getOffset(Instant.ofEpochMilli(epochMillis)).totalSeconds * 1000L
