package com.zynergylabs.forager.app.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The moment [choice] names, from [nowEpochMillis] in [zone]. A picked time that is not later than
 * now is tomorrow's, the way an alarm clock sets the next occurrence. Built on the zone's calendar,
 * so a picked 3:30 PM is 3:30 PM on the clock across a daylight-saving change.
 */
fun backByAtFor(choice: BackByChoice, nowEpochMillis: Long, zone: ZoneId): Long = when (choice) {
    is BackByChoice.HoursFromNow -> nowEpochMillis + choice.hours * HOUR_MILLIS
    is BackByChoice.AtTime -> {
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowEpochMillis), zone)
        val today = ZonedDateTime.of(now.toLocalDate(), LocalTime.of(choice.hour, choice.minute), zone)
        val at = if (today.isAfter(now)) today else today.plusDays(1)
        at.toInstant().toEpochMilli()
    }
}

private const val HOUR_MILLIS = 60L * 60L * 1_000L
