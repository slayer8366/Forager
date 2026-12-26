package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.model.FindDecision
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackDecision
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDecision
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * [entryReportOf] for both phones (dispatch 2026-12-26-02, piece E): the figures behind the entry report's tiles, height
 * profile and waypoint table. The nine cases of `:app`'s `EntryReportTest`, with every position moved to within 0.01 of
 * 0,0 (the owner's convention for test points).
 *
 * Distances by hand: one step of 0.0005° of latitude is 55.5975 m (mean Earth radius 6 371 008.8 m, `GeoDistance`; half
 * of the 111.195 m per 0.001° the `:app` test uses), so a track of n points 0.0005° apart is (n - 1) x 55.5975 m long.
 */
class EntryReportCommonTest {

    private val day = localDateOf(2026, 8, 1)
    private val stats = ComputeTrackStatisticsUseCase()
    private val step = 55.5975

    /** [heights] one point each, 0.0005° north of the last, ten seconds apart from [t0]; `null` for a point with no height. */
    private fun track(id: String, heights: List<Double?>, t0: Long = 1_000_000L, lng: Double = 0.001, importedWithoutTimes: Boolean = false) = Track(
        id = id,
        name = id,
        startedAtEpochMillis = t0,
        endedAtEpochMillis = t0 + heights.size * 10_000L,
        points = heights.mapIndexed { i, h -> TrackPoint(lat = 0.0005 * i, lng = lng, altitude = h, accuracyMeters = 5f, timestampEpochMillis = t0 + i * 10_000L) },
        importedWithoutTimes = importedWithoutTimes,
    )

    private fun decision(id: String, distance: Double = 1_000.0, duration: Long = 600_000L, kept: Boolean = true) =
        TrackDecision(trackId = id, name = id, distanceMeters = distance, durationMillis = duration, pointCount = 0, kept = kept)

    private fun entry(
        tracks: List<TrackDecision> = emptyList(),
        waypoints: List<WaypointDecision> = emptyList(),
        finds: List<FindDecision> = emptyList(),
    ) = CartographyEntry.draft(id = "e1", date = day, updatedAtEpochMillis = 0L).copy(trackDecisions = tracks, waypointDecisions = waypoints, findDecisions = finds)

    private fun findDecision(id: String, kept: Boolean) = FindDecision(findId = id, foundOn = day, ownIdentification = null, hasPhotos = false, kept = kept)

    @Test
    fun theTilesAddUpTheIncludedTracksSnapshotsAndCountTheIncludedFindsNeverALeftOutOne() {
        val report = entryReportOf(
            entry(
                tracks = listOf(decision("a", 1_200.0, 600_000L), decision("b", 800.0, 1_800_000L), decision("left-out", 5_000.0, 9_000_000L, kept = false)),
                finds = listOf(findDecision("f1", true), findDecision("f2", true), findDecision("f3", false)),
            ),
            liveTracks = emptyList(),
            liveWaypoints = emptyList(),
            computeTrackStatistics = stats,
        )

        assertEquals(2, report.trackCount)
        assertEquals(2_000.0, report.distanceMeters, 0.0)
        assertEquals(2_400_000L, report.durationMillis)
        assertEquals(2, report.findCount)
    }

    /** Climb through `ComputeTrackStatisticsUseCase` (4 m hysteresis): 100 to 120 in 5 m steps gains 20 m; 150 to 130 gains nothing. */
    @Test
    fun climbIsTheIncludedTracksGainTogether() {
        val up = track("up", listOf(100.0, 105.0, 110.0, 115.0, 120.0))
        val down = track("down", listOf(150.0, 145.0, 140.0, 135.0, 130.0), t0 = 9_000_000L)
        val report = entryReportOf(entry(tracks = listOf(decision("up"), decision("down"))), listOf(up, down), emptyList(), stats)

        assertEquals(20.0, assertNotNull(report.climbMeters), 1e-9)
    }

    @Test
    fun climbIsNotKnownWhenAnIncludedTracksPointsAreGoneOrCarryNoHeight() {
        val up = track("up", listOf(100.0, 105.0, 110.0))
        val flatUnknown = track("unknown", listOf(null, null, null), t0 = 9_000_000L)

        assertNull(entryReportOf(entry(tracks = listOf(decision("up"), decision("gone"))), listOf(up), emptyList(), stats).climbMeters, "a deleted track")
        assertNull(entryReportOf(entry(tracks = listOf(decision("up"), decision("unknown"))), listOf(up, flatUnknown), emptyList(), stats).climbMeters, "no heights")
    }

    /** RECORD -867, the planner's call (a): a track with fewer than two points is left out of Climb rather than blanking it. */
    @Test
    fun aTrackWithFewerThanTwoPointsIsLeftOutOfClimbNotAReasonToBlankIt() {
        val up = track("up", listOf(100.0, 105.0, 110.0, 115.0, 120.0))
        val blip = track("blip", listOf(130.0), t0 = 9_000_000L)
        val empty = track("empty", emptyList(), t0 = 9_500_000L)

        val report = entryReportOf(entry(tracks = listOf(decision("up"), decision("blip"), decision("empty"))), listOf(up, blip, empty), emptyList(), stats)

        assertEquals(20.0, report.climbMeters ?: -1.0, 1e-9, "the walk's 20 m, with a one-point and an empty track beside it")
    }

    @Test
    fun climbIsNotKnownWhenEveryIncludedTrackHasFewerThanTwoPoints() {
        val blip = track("blip", listOf(130.0))
        assertNull(entryReportOf(entry(tracks = listOf(decision("blip"))), listOf(blip), emptyList(), stats).climbMeters)
    }

    @Test
    fun noIncludedTrackMeansNoProfileAtAllAndAMissingTracksPointsSaySo() {
        assertEquals(HeightProfile.NoTrack, entryReportOf(entry(tracks = listOf(decision("a", kept = false))), emptyList(), emptyList(), stats).heightProfile)
        assertEquals(HeightProfile.PointsUnavailable, entryReportOf(entry(tracks = listOf(decision("a"))), emptyList(), emptyList(), stats).heightProfile)
    }

    /** The limits as [PROVISIONAL_PROFILE_HEIGHT_LIMIT] sets them today: at least 10 points with a height, and at least half of all points. */
    @Test
    fun tooFewHeightsDrawNoProfile() {
        assertEquals(ProfileHeightLimit(minPointsWithHeight = 10, minShareWithHeight = 0.5), PROVISIONAL_PROFILE_HEIGHT_LIMIT, "the figures these cases are built on")
        val nine = track("nine", List(9) { 100.0 })
        assertEquals(HeightProfile.TooFewHeights(pointsWithHeight = 9, totalPoints = 9), entryReportOf(entry(tracks = listOf(decision("nine"))), listOf(nine), emptyList(), stats).heightProfile)

        val sparse = track("sparse", List(10) { 100.0 } + List(11) { null })
        assertEquals(HeightProfile.TooFewHeights(pointsWithHeight = 10, totalPoints = 21), entryReportOf(entry(tracks = listOf(decision("sparse"))), listOf(sparse), emptyList(), stats).heightProfile)

        val enough = track("enough", List(10) { 100.0 } + List(10) { null })
        assertIs<HeightProfile.Drawn>(entryReportOf(entry(tracks = listOf(decision("enough"))), listOf(enough), emptyList(), stats).heightProfile, "10 of 20 is half, so it draws")
    }

    /**
     * Two walks: the second's distance runs on from the first's end (the gap between them is not walked), points
     * without a height are skipped but still count toward distance, and the lowest and highest are read off the samples.
     */
    @Test
    fun aDrawnProfileRunsOnFromOneWalkToTheNextAndSkipsPointsWithNoHeight() {
        val morning = track("morning", listOf(100.0, null, 120.0, 110.0, 105.0, 101.0), t0 = 1_000_000L, lng = 0.001)
        val afternoon = track("afternoon", listOf(90.0, 95.0, 130.0, 125.0, 120.0, 115.0), t0 = 50_000_000L, lng = 0.009)
        // Listed afternoon first: the profile orders by when each was walked.
        val profile = assertIs<HeightProfile.Drawn>(
            entryReportOf(entry(tracks = listOf(decision("afternoon"), decision("morning"))), listOf(afternoon, morning), emptyList(), stats).heightProfile,
        )

        assertEquals(2, profile.segments.size)
        val expected = listOf(0.0, 2 * step, 3 * step, 4 * step, 5 * step)
        val actual = profile.segments[0].map { it.distanceMeters }
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 0.01) }
        // RECORD -867, part 4: the chart draws smoothed heights (trackHeights). By hand, as in the `:app` test: on the
        // morning's run 120, 110, 105, 101, a run's ends stay as recorded; 110 becomes the mean of the medians 120, 110,
        // 105 = 111.67, and 105 the mean of 110, 105, 101 = 105.33. The afternoon's 130 is a lone peak: its smoothed
        // height is 109, so the highest drawn is the morning's 120.
        val morningHeights = listOf(100.0, 120.0, 111.0 + 2.0 / 3.0, 105.0 + 1.0 / 3.0, 101.0)
        morningHeights.zip(profile.segments[0].map { it.altitudeMeters }).forEach { (e, a) -> assertEquals(e, a, 1e-9) }
        assertEquals(5 * step, profile.segments[1].first().distanceMeters, 0.01, "the afternoon starts where the morning ended")
        assertEquals(10 * step, profile.lengthMeters, 0.01)
        assertEquals(90.0, profile.lowestMeters, 1e-9)
        assertEquals(120.0, profile.highestMeters, 1e-9)
    }

    /**
     * Each included waypoint's row: its record's time, and the distance along its own track to that time. A waypoint
     * with no track, or on an imported track without real times, has no distance; one whose record is gone has
     * neither. Rows read in time order, unknown times last.
     */
    @Test
    fun waypointRowsCarryTheirTimeAndTheDistanceWalkedAlongTheirOwnTrack() {
        val walk = track("walk", List(12) { 100.0 }, t0 = 1_000_000L)
        val imported = track("imported", List(12) { 100.0 }, t0 = 5_000_000L, importedWithoutTimes = true)
        val live = listOf(
            Waypoint(id = "start", lat = 0.0, lng = 0.001, altitude = null, name = "Start", note = "", createdAtEpochMillis = 1_000_000L, trackId = "walk"),
            // 35 s in: the last point at or before it is the fourth (30 s), three steps along.
            Waypoint(id = "fir", lat = 0.0015, lng = 0.001, altitude = null, name = "Big fir", note = "", createdAtEpochMillis = 1_035_000L, trackId = "walk"),
            Waypoint(id = "loose", lat = 0.005, lng = -0.005, altitude = null, name = "Creek pin", note = "", createdAtEpochMillis = 900_000L),
            Waypoint(id = "gpx", lat = 0.0, lng = 0.001, altitude = null, name = "GPX pin", note = "", createdAtEpochMillis = 5_050_000L, trackId = "imported"),
        )
        val decisions = listOf("fir", "gone", "gpx", "start", "loose").map { WaypointDecision(waypointId = it, name = it, lat = 0.0091, lng = -0.0091, kept = true) } +
            WaypointDecision(waypointId = "left-out", name = "left-out", lat = 0.0, lng = 0.0, kept = false)

        val rows = entryReportOf(entry(tracks = listOf(decision("walk"), decision("imported")), waypoints = decisions), listOf(walk, imported), live, stats).waypoints

        assertEquals(listOf("loose", "start", "fir", "gpx", "gone"), rows.map { it.id })
        assertEquals(listOf(900_000L, 1_000_000L, 1_035_000L, 5_050_000L, null), rows.map { it.timeEpochMillis })
        assertNull(rows[0].distanceFromStartMeters)
        assertEquals(0.0, assertNotNull(rows[1].distanceFromStartMeters), 0.0)
        assertEquals(3 * step, assertNotNull(rows[2].distanceFromStartMeters), 0.01)
        assertNull(rows[3].distanceFromStartMeters, "imported without times")
        assertNull(rows[4].distanceFromStartMeters, "record gone")
        assertEquals(0.0091, rows[2].lat, 0.0, "the snapshot's coordinates, not the live record's")
    }
}
