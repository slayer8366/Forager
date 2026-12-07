package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.SplittableRandom

/**
 * [gpxExportFileName] against the rule it replaces in `TrackGpxExporter` (dispatch 2026-12-07-01): the track's start in the
 * phone's zone through `DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")`. The zone's offset at that moment is what
 * `:app` hands in, read from the same `ZoneRules.getOffset` that `atZone` uses.
 */
class GpxExportFileNameTest {

    private val pattern = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")

    @Test
    fun `the name equals the one the exporter made with java time, in zones with and without summer time`() {
        val zones = listOf("UTC", "America/Los_Angeles", "Australia/Lord_Howe", "Asia/Kathmandu", "Pacific/Kiritimati", "Pacific/Pago_Pago", "Europe/Dublin")
            .map { ZoneId.of(it) }
        val r = SplittableRandom(0x2026_1210L)
        val moments = listOf(0L, -1L, 253_402_300_799_999L, 253_402_300_800_000L, -62_135_596_800_001L, -62_167_219_200_000L, Long.MIN_VALUE / 2, Long.MAX_VALUE / 2) +
            List(20_000) { r.nextLong(0L, 4_102_444_800_000L) } + List(2_000) { r.nextLong(-300_000_000_000_000L, 300_000_000_000_000L) }
        val wrong = mutableListOf<String>()
        for (zone in zones) for (ms in moments) {
            val instant = Instant.ofEpochMilli(ms)
            val expected = "forager-track-${pattern.format(instant.atZone(zone))}.gpx"
            val actual = gpxExportFileName(ms) { zone.rules.getOffset(Instant.ofEpochMilli(it)).totalSeconds }
            if (expected != actual && wrong.size < 10) wrong += "$ms in $zone: java.time '$expected', ours '$actual'"
        }
        assertEquals("first differences: $wrong", emptyList<String>(), wrong)
    }
}
