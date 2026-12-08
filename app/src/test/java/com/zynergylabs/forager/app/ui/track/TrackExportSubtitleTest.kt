package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.domain.ComputeTrackStatisticsUseCase
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.ui.format.displayDateTime
import com.zynergylabs.forager.app.ui.log.trackSheetTiles
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Records' row second line. Dispatch 2026-12-06-02 (the owner, Forager-iOS RECORD -338: **"Distance + time, both"**; RECORD
 * -2309: a recording row **"Just 'recording'"**): a finished track reads its distance and its time, as the details tiles print
 * them, in the units set; a track still recording reads "recording" alone. Every case the "N points" form covered is kept: the
 * ordinary track, the one the rule cleaned, the large exclusion's note, the note alone, and recording.
 *
 * The figures are joined by no-break spaces inside (independent review S5), written `\u00A0` below.
 *
 * Synthetic coordinates on the equator: 0.009 degrees of latitude is about 1 000 m, 0.0009 about 100 m.
 */
class TrackExportSubtitleTest {
    private fun point(lat: Double, minute: Long) =
        TrackPoint(lat = lat, lng = 0.0, altitude = null, accuracyMeters = null, timestampEpochMillis = minute * 60_000L)

    /** About 1.0 km over 2 h 10 min. */
    private val walk = listOf(point(0.0, 0L), point(0.009, 130L))

    private fun track(points: List<TrackPoint> = walk, excluded: Int = 0, ended: Boolean = true) = Track(
        id = "t",
        name = null,
        startedAtEpochMillis = 0L,
        endedAtEpochMillis = if (ended) 130L * 60_000L else null,
        points = points,
        excludedPointCount = excluded,
    )

    private fun line(track: Track, unit: DistanceUnit = DistanceUnit.KILOMETERS) = trackSubtitle(track, is24HourClock = false, distanceUnit = unit)

    @Test
    fun `a finished track reads its distance and time, in the units set`() {
        assertEquals("1.0\u00A0km · 2\u00A0h\u00A010\u00A0min", line(track()))
        assertEquals("0.6\u00A0mi · 2\u00A0h\u00A010\u00A0min", line(track(), DistanceUnit.MILES))
    }

    @Test
    fun `a short walk reads the tiles' own small figures`() {
        assertEquals("100\u00A0m · Under\u00A01\u00A0min", line(track(points = listOf(point(0.0, 0L), point(0.0009, 0L)))))
        assertEquals("0\u00A0m · Under\u00A01\u00A0min", line(track(points = listOf(point(0.0, 0L)))))
    }

    @Test
    fun `an ordinary track the rule quietly cleaned reads no note`() {
        assertEquals("1.0\u00A0km · 2\u00A0h\u00A010\u00A0min", line(track(excluded = 1)))
    }

    @Test
    fun `a large exclusion appends what was not shown after the figures`() {
        assertEquals("1.0\u00A0km · 2\u00A0h\u00A010\u00A0min · 19 more not shown (network fixes)", line(track(excluded = 19)))
    }

    @Test
    fun `an emptied track says so instead of figures`() {
        assertEquals("No usable points — all 12 fixes were from the network provider", line(track(points = emptyList(), excluded = 12)))
    }

    @Test
    fun `a track still recording reads recording alone, with no figures and no note`() {
        assertEquals("recording", line(track(ended = false)))
        assertEquals("recording", line(track(points = emptyList(), ended = false)))
        assertEquals("recording", line(track(excluded = 19, ended = false)))
    }

    @Test
    fun `an imported track says so and its date before the figures`() {
        val imported = track().copy(importedAtEpochMillis = 5_000L)
        assertEquals("Imported · ${displayDateTime(0L, false)} · 1.0\u00A0km · 2\u00A0h\u00A010\u00A0min", line(imported))
    }

    @Test
    fun `an imported track without times says so where the time would be`() {
        val imported = track().copy(importedAtEpochMillis = 5_000L, importedWithoutTimes = true)
        assertEquals("Imported · ${displayDateTime(0L, false)} · 1.0\u00A0km · No times in file", line(imported))
    }

    @Test
    fun `the row's figures are the details tiles' own Distance and Time, unbroken`() {
        val t = track()
        val tiles = trackSheetTiles(t, ComputeTrackStatisticsUseCase()(t.points), DistanceUnit.MILES).toMap()
        val unbroken = { figure: String -> figure.replace(' ', '\u00A0') }
        assertEquals("${unbroken(tiles.getValue("Distance"))} · ${unbroken(tiles.getValue("Time"))}", line(t, DistanceUnit.MILES))
    }

    /** Independent review S5: a figure never wraps between its number and its unit ("6.2" / "km"); the line breaks only at " · ". */
    @Test
    fun `no figure carries a breaking space, and the separators still break`() {
        val imported = track().copy(importedAtEpochMillis = 5_000L)
        val figures = line(imported).split(" · ").drop(2)
        assertEquals(listOf("1.0\u00A0km", "2\u00A0h\u00A010\u00A0min"), figures)
    }
}
