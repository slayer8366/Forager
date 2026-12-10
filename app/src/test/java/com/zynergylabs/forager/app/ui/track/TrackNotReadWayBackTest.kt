package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.RouteHome
import com.zynergylabs.forager.app.domain.RouteWithheldReason
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.ui.availability.ROUTE_UNAVAILABLE_TEXT
import com.zynergylabs.forager.app.ui.availability.ReturnRoute
import com.zynergylabs.forager.app.ui.availability.returnControlDescription
import com.zynergylabs.forager.app.ui.availability.returnRouteOf
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel.Companion.POLL_INTERVAL_MILLIS
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The way back when the recording's track has never been read (the owner, 2026-12-10: "\"Unable to calculate route\", on both
 * phones"; the planner's call (b): the HUD and the Return button's TalkBack description both). The poll and the route tick are
 * driven directly, as the ViewModel drives them, in virtual time; the repository's reads fail until told otherwise.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackNotReadWayBackTest {

    private val scope = TestScope(StandardTestDispatcher())
    private var state = TrackRecordingUiState(
        activeTrack = ActiveTrack("t1", 1_000L, TrackRecordingMode.HIGH_ACCURACY),
        isReturning = true,
    )
    private val logged = mutableListOf<String>()
    private var readsFail = true
    private val track = Track("t1", null, 1_000L, null, listOf(TrackPoint(45.0, -122.0, null, 4f, 2_000L), TrackPoint(45.001, -122.0, null, 4f, 12_000L)))

    private val repository = object : TrackRepository {
        override suspend fun getById(id: String): Result<Track?> =
            if (readsFail) Result.failure(IllegalStateException("database locked")) else Result.success(track)
        override suspend fun getAll(): Result<List<Track>> = Result.success(emptyList())
        override suspend fun getFullRecord(id: String): Result<List<TrackPointRecord>> = Result.success(emptyList())
        override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Track>> = Result.success(emptyList())
        override suspend fun create(track: Track): Result<Unit> = Result.success(Unit)
        override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> = Result.success(Unit)
        override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> = Result.success(Unit)
        override suspend fun setOriginWaypoint(trackId: String, waypointId: String): Result<Unit> = Result.success(Unit)
        override suspend fun delete(id: String): Result<Unit> = Result.success(Unit)
    }

    private val poller = TrackRecordingPoller(
        uiState = { state },
        updateState = { transform -> state = transform(state) },
        scope = { scope },
        trackRepository = repository,
        settleTakenUpOrigin = { _, _ -> },
        handStartPointToWatch = {},
        nextNoticeId = { 1 },
        errorLog = ErrorLog { _, message, _ -> logged += message },
    )

    /** No gated fix: the case the poll's failure alone decides. */
    private var gatedFix: TrackPoint? = null

    private val ticks = TrackRecordingRouteTicks(
        uiState = { state },
        updateState = { transform -> state = transform(state) },
        scope = { scope },
        lastPolledTrack = { poller.lastPolledTrack },
        lastGatedGpsFix = { gatedFix },
        findRouteHome = { _, _, _, _ -> RouteHome.Withheld(RouteWithheldReason.NO_USABLE_POINTS, null) },
    )

    private fun polls(n: Int) {
        poller.begin("t1")
        scope.runCurrent()
        repeat(n - 1) { scope.advanceTimeBy(POLL_INTERVAL_MILLIS); scope.runCurrent() }
        ticks.updateRouteHome()
    }

    @Test
    fun `failed reads are logged at the first, at the third when the status turns, then every twentieth, and the recovery`() {
        try {
            polls(45)
            // Failures 1, 3, 20 and 40 of 45: not one line per 15 s poll.
            assertEquals(listOf(1, 3, 20, 40), logged.map { Regex("failed read (\\d+) in a row").find(it)!!.groupValues[1].toInt() })
            assertTrue(logged.all { it.contains("t1") })
            readsFail = false
            scope.advanceTimeBy(POLL_INTERVAL_MILLIS); scope.runCurrent()
            assertEquals(5, logged.size)
            assertTrue(logged.last(), logged.last().contains("read again after 45 failed reads"))
            scope.advanceTimeBy(POLL_INTERVAL_MILLIS); scope.runCurrent()
            assertEquals("a read that keeps working logs nothing", 5, logged.size)
        } finally { poller.cancel() }
    }

    @Test
    fun `two failed reads leave the way back pending, as today`() {
        try {
            polls(2)
            assertFalse(state.wayBackTrackNotRead)
            assertNull(state.routeHome)
        } finally { poller.cancel() }
    }

    @Test
    fun `the third failed read with no track makes the route unavailable, with no Try again`() {
        try {
            polls(3)
            assertTrue(state.wayBackTrackNotRead)
            assertEquals(RouteHome.Withheld(RouteWithheldReason.TRACK_NOT_READ, null), state.routeHome)
            assertEquals(ReturnRoute.Unavailable(canRetry = false), returnRouteOf(state.routeHome))
        } finally { poller.cancel() }
    }

    @Test
    fun `a successful read clears it, even before a gated fix`() {
        try {
            polls(3)
            assertTrue("precondition: unavailable after three failed reads", state.wayBackTrackNotRead)
            assertEquals(RouteWithheldReason.TRACK_NOT_READ, (state.routeHome as RouteHome.Withheld).reason)
            readsFail = false
            scope.advanceTimeBy(POLL_INTERVAL_MILLIS); scope.runCurrent()
            ticks.updateRouteHome()
            assertFalse(state.wayBackTrackNotRead)
            assertNull("back to pending, the dash, until a fix comes", state.routeHome)
        } finally { poller.cancel() }
    }

    @Test
    fun `once a track has been read, failed reads carry on with it`() {
        try {
            readsFail = false
            polls(1)
            readsFail = true
            repeat(4) { scope.advanceTimeBy(POLL_INTERVAL_MILLIS); scope.runCurrent() }
            ticks.updateRouteHome()
            assertFalse(state.wayBackTrackNotRead)
            assertEquals(track, poller.lastPolledTrack)
        } finally { poller.cancel() }
    }

    @Test
    fun `the Return button's TalkBack words say the route cannot be calculated, not that a fix is awaited`() {
        assertEquals(
            ROUTE_UNAVAILABLE_TEXT,
            returnControlDescription(isReturning = false, isRecording = true, info = null, distanceUnit = DistanceUnit.MILES, wayBackUnavailable = true),
        )
        assertEquals(
            "Recording — waiting for a fix to compute the way back",
            returnControlDescription(isReturning = false, isRecording = true, info = null, distanceUnit = DistanceUnit.MILES, wayBackUnavailable = false),
        )
    }
}
