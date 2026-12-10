package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.domain.AbandonedTrackSweepOnce
import com.zynergylabs.forager.app.domain.Alert
import com.zynergylabs.forager.app.domain.AlertAudibility
import com.zynergylabs.forager.app.domain.AlertAudibilityState
import com.zynergylabs.forager.app.domain.ComputeReturnToStartUseCase
import com.zynergylabs.forager.app.domain.CreateWaypointUseCase
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.DeleteTrackUseCase
import com.zynergylabs.forager.app.domain.DeleteWaypointUseCase
import com.zynergylabs.forager.app.domain.EndAbandonedTracksUseCase
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.GetTrackOriginWaypointUseCase
import com.zynergylabs.forager.app.domain.GetTracksUseCase
import com.zynergylabs.forager.app.domain.GetWaypointsUseCase
import com.zynergylabs.forager.app.domain.InMemoryKeptTrackPaths
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.LocationTracker
import com.zynergylabs.forager.app.domain.NoEntryReferenceCounts
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.RingerMode
import com.zynergylabs.forager.app.domain.StartTrackUseCase
import com.zynergylabs.forager.app.domain.TrackEnds
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.WaypointRepository
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.Waypoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * A Stop whose end could not be saved, on the screen's side (the owner, 2026-12-10: "Tell me, on both phones", and the words,
 * verbatim; the planner's technical calls, made so the words are true: the end is tried again when the screen next comes to the
 * foreground, `onEnteredForeground`, whether or not the process survived; the words are said once, through the notice-with-id
 * snackbar). The [TrackEnds] here stands for `AppContainer.trackEnds`, which outlives every screen in the process.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackEndRetryTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val logged = mutableListOf<String>()
    private val trackEnds = TrackEnds()
    private val repository = EndableTracks(
        Track("t1", null, 1_000L, null, listOf(TrackPoint(0.0, 0.0, null, 4f, 1_000L), TrackPoint(0.009, 0.0, null, 4f, 1_000L + 130 * 60_000L))),
    )

    private fun viewModel() = TrackRecordingViewModel(
        trackRepository = repository,
        startTrack = StartTrackUseCase(repository, currentTime = CurrentTimeProvider { 1_000L }, idGenerator = { "new" }),
        getWaypoints = GetWaypointsUseCase(NoWaypoints),
        createWaypoint = CreateWaypointUseCase(NoWaypoints, currentTime = CurrentTimeProvider { 1_000L }, idGenerator = { "wp" }),
        deleteWaypoint = DeleteWaypointUseCase(NoWaypoints),
        deleteTrack = DeleteTrackUseCase(repository, NoWaypoints, InMemoryKeptTrackPaths()),
        getTrackOriginWaypoint = GetTrackOriginWaypointUseCase(repository, NoWaypoints),
        alreadyRecordingMessage = "already",
        // A sweep cut-off before every track: within one process the sweep never ends this track, as on a phone.
        abandonedTrackSweepOnce = AbandonedTrackSweepOnce(EndAbandonedTracksUseCase(repository, { null }, { _, _, _ -> }), processStartedAtEpochMillis = 0L),
        computeReturnToStart = ComputeReturnToStartUseCase(),
        locationTracker = object : LocationTracker { override val fixes: Flow<LocationFix> = emptyFlow() },
        getTracks = GetTracksUseCase(repository),
        returnWatch = ReturnWatch(ComputeReturnToStartUseCase(), { _: Alert -> }),
        alertAudibility = object : AlertAudibility {
            override fun current() = AlertAudibilityState(ringerMode = RingerMode.NORMAL, doNotDisturbOn = false, notificationsEnabled = true)
        },
        errorLog = ErrorLog { _, message, _ -> logged += message },
        entryReferenceCounts = NoEntryReferenceCounts,
        trackEnds = trackEnds.latest,
        trackEndFailures = trackEnds,
    )

    @Test
    fun `a failed Stop puts the owner's words on the screen once, and they are forgotten as they show`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        trackEnds.reportFailed("t1", stoppedAtEpochMillis = 9_000L, tellPerson = true)
        runCurrent()

        val notice = vm.uiState.value.trackEndFailedNotice!!
        assertEquals(TRACK_END_FAILED_MESSAGE, notice.message)
        vm.onTrackEndFailedNoticeShown()
        assertNull(vm.uiState.value.trackEndFailedNotice)

        // The screen is made again in the same process (the Activity recreated, or closed and reopened): not said twice.
        val again = viewModel()
        runCurrent()
        assertNull(again.uiState.value.trackEndFailedNotice)
    }

    @Test
    fun `reopened in the same process, the end is saved at the Stop's time and Records shows the walk's figures`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        trackEnds.reportFailed("t1", stoppedAtEpochMillis = 9_000L, tellPerson = true)
        runCurrent()
        vm.onTrackEndFailedNoticeShown()
        assertEquals("before: Records reads it as recording", RECORDING_ROW_LINE, rowOf(vm))

        val reopened = viewModel()
        reopened.onEnteredForeground()
        runCurrent()

        assertEquals(listOf("t1" to 9_000L), repository.endIfOpenCalls)
        assertEquals(9_000L, repository.track("t1").endedAtEpochMillis)
        assertNotEquals(RECORDING_ROW_LINE, rowOf(reopened))
        assertEquals(emptyList<Any>(), trackEnds.failed.value)
        assertNull("nothing said again", reopened.uiState.value.trackEndFailedNotice)
    }

    @Test
    fun `if the retry at open fails too, nothing new is said, it is logged, and the next open tries again`() = runTest(dispatcher) {
        repository.endIfOpenFails = true
        val vm = viewModel()
        runCurrent()
        trackEnds.reportFailed("t1", stoppedAtEpochMillis = 9_000L, tellPerson = true)
        runCurrent()
        vm.onTrackEndFailedNoticeShown()

        vm.onEnteredForeground()
        runCurrent()
        assertNull(vm.uiState.value.trackEndFailedNotice)
        assertEquals(1, trackEnds.failed.value.size)
        assertTrue(logged.any { it.contains("t1") })

        repository.endIfOpenFails = false
        vm.onEnteredForeground()
        runCurrent()
        assertEquals(2, repository.endIfOpenCalls.size)
        assertEquals(9_000L, repository.track("t1").endedAtEpochMillis)
    }

    @Test
    fun `a halt's failed end says nothing and is still ended at the next open`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        trackEnds.reportFailed("t1", stoppedAtEpochMillis = 9_000L, tellPerson = false)
        runCurrent()
        assertNull(vm.uiState.value.trackEndFailedNotice)

        vm.onEnteredForeground()
        runCurrent()
        assertEquals(9_000L, repository.track("t1").endedAtEpochMillis)
    }

    @Test
    fun `an end that succeeds at open before the words were shown drops them`() = runTest(dispatcher) {
        trackEnds.reportFailed("t1", stoppedAtEpochMillis = 9_000L, tellPerson = true)
        val vm = viewModel()
        vm.onEnteredForeground()
        runCurrent()
        assertEquals(9_000L, repository.track("t1").endedAtEpochMillis)
        assertNull(vm.uiState.value.trackEndFailedNotice)
        assertNull(trackEnds.notice.value)
    }

    @Test
    fun `words already shown are withdrawn when the end is saved later`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        trackEnds.reportFailed("t1", stoppedAtEpochMillis = 9_000L, tellPerson = true)
        runCurrent()
        val shown = vm.uiState.value.trackEndFailedNotice!!
        vm.onTrackEndFailedNoticeShown()
        assertNull(vm.uiState.value.trackEndFailedNoticeWithdrawn)

        vm.onEnteredForeground()
        runCurrent()

        assertEquals(9_000L, repository.track("t1").endedAtEpochMillis)
        assertEquals("the snackbar showing them is told to go", shown.id, vm.uiState.value.trackEndFailedNoticeWithdrawn)
    }

    private fun rowOf(vm: TrackRecordingViewModel): String =
        trackSubtitle(vm.uiState.value.tracks.single { it.id == "t1" }, is24HourClock = false, distanceUnit = DistanceUnit.KILOMETERS)
}

private class EndableTracks(vararg initial: Track) : TrackRepository {
    private val tracks = initial.associateBy { it.id }.toMutableMap()
    val endIfOpenCalls = mutableListOf<Pair<String, Long>>()
    var endIfOpenFails = false

    fun track(id: String) = tracks.getValue(id)

    override suspend fun endIfOpen(trackId: String, endedAtEpochMillis: Long): Result<Boolean> {
        endIfOpenCalls += trackId to endedAtEpochMillis
        if (endIfOpenFails) return Result.failure(IllegalStateException("disk full"))
        val t = tracks[trackId] ?: return Result.success(false)
        if (t.endedAtEpochMillis != null) return Result.success(false)
        tracks[trackId] = t.copy(endedAtEpochMillis = endedAtEpochMillis)
        return Result.success(true)
    }
    override suspend fun getAll(): Result<List<Track>> = Result.success(tracks.values.toList())
    override suspend fun getById(id: String): Result<Track?> = Result.success(tracks[id])
    override suspend fun getFullRecord(id: String): Result<List<TrackPointRecord>> = Result.success(emptyList())
    override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Track>> = Result.success(emptyList())
    override suspend fun create(track: Track): Result<Unit> { tracks[track.id] = track; return Result.success(Unit) }
    override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> = Result.success(Unit)
    override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> = Result.success(Unit)
    override suspend fun setOriginWaypoint(trackId: String, waypointId: String): Result<Unit> = Result.success(Unit)
    override suspend fun delete(id: String): Result<Unit> = Result.success(Unit)
}

private object NoWaypoints : WaypointRepository {
    override suspend fun getAll(): Result<List<Waypoint>> = Result.success(emptyList())
    override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Waypoint>> = Result.success(emptyList())
    override suspend fun getById(id: String): Result<Waypoint?> = Result.success(null)
    override suspend fun getForTrack(trackId: String): Result<List<Waypoint>> = Result.success(emptyList())
    override suspend fun detachFromTrack(trackId: String): Result<Unit> = Result.success(Unit)
    override suspend fun save(waypoint: Waypoint): Result<Unit> = Result.success(Unit)
    override suspend fun delete(id: String): Result<Unit> = Result.success(Unit)
}
