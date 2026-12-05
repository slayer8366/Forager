package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope

/**
 * A [RecordingSession] with every input a test double, for the virtual-time tests (the owner, "Virtual-time tests
 * (Recommended)", RECORD -2287). Fixes go in through [send], barometer readings through [pressure], the clock is
 * [nowNanos]; what was written, logged and asked for is read back from [writes], [warnings], [infos], [calls],
 * [sundownEvaluations] and [backByEvaluations]; every write begun, finished or not, from [writesBegun]. The session's jobs run in the test's `backgroundScope`, so `runTest`
 * cancels them at its end and none outlives the test (CLAUDE.md, the unstopped poll loop).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RecordingSessionRig(
    mode: TrackRecordingMode = TrackRecordingMode.HIGH_ACCURACY,
    /** Which listener calls throw, by name, as [calls] names them. */
    private val throwing: Set<String> = emptySet(),
    /** Which listener calls throw a [CancellationException], by name, as a call inside a cancelled job would. */
    private val cancelling: Set<String> = emptySet(),
    /** Run inside each listener call, after it is recorded in [calls]: a test's look at the session mid-fix. */
    private val duringCall: (String) -> Unit = {},
    /** The sundown watch's answer for a raw fix, by its timestamp. */
    private val sundownAsks: (TrackPoint) -> Boolean = { false },
    private val backByAsks: (TrackPoint) -> Boolean = { false },
    /** `true` makes every write fail. */
    var failWrites: Boolean = false,
    /** When set, every write waits for it before it is stored: a write held in flight. */
    private val writeGate: CompletableDeferred<Unit>? = null,
) {
    val writesBegun = mutableListOf<List<TrackPoint>>()
    val writes = mutableListOf<List<TrackPoint>>()
    val warnings = mutableListOf<String>()
    val infos = mutableListOf<String>()
    val calls = mutableListOf<String>()
    var sundownEvaluations = 0
    var backByEvaluations = 0
    var permissionDenied = 0
    var nowNanos = 0L

    private val fixes = Channel<LocationFix>(Channel.UNLIMITED)
    val pressure = MutableSharedFlow<PressureReading?>(extraBufferCapacity = 64)

    private val repository = object : TrackRepository {
        override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> {
            writesBegun += points
            writeGate?.await()
            if (failWrites) return Result.failure(IllegalStateException("planted write failure"))
            writes += points
            return Result.success(Unit)
        }
        override suspend fun getAll(): Result<List<Track>> = error("not used")
        override suspend fun getById(id: String): Result<Track?> = error("not used")
        override suspend fun getFullRecord(id: String): Result<List<TrackPointRecord>> = error("not used")
        override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Track>> = error("not used")
        override suspend fun create(track: Track): Result<Unit> = error("not used")
        override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> = error("not used")
        override suspend fun setOriginWaypoint(trackId: String, waypointId: String): Result<Unit> = error("not used")
        override suspend fun delete(id: String): Result<Unit> = error("not used")
    }

    private val listener = object : RecordingFixListener {
        private fun call(name: String) {
            calls += name
            duringCall(name)
            if (name in throwing) throw IllegalStateException("planted: $name")
            if (name in cancelling) throw CancellationException("planted: $name")
        }
        override fun returnOnFix(point: TrackPoint, provider: FixProvider) = call("returnOnFix")
        override fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean { call("sundownOnFix"); return sundownAsks(point) }
        override fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean { call("backByOnFix"); return backByAsks(point) }
        override fun wayHomeOnFix(point: TrackPoint, provider: FixProvider) = call("wayHomeOnFix")
        override fun returnOnKeptPoint(point: TrackPoint) = call("returnOnKeptPoint")
        override fun wayHomeOnKeptPoint(trackId: String, point: TrackPoint) = call("wayHomeOnKeptPoint")
        override fun recordingLineOnKeptPoint(trackId: String, point: TrackPoint) = call("recordingLineOnKeptPoint")
    }

    val session = RecordingSession(
        trackId = TRACK_ID,
        mode = mode,
        locationTracker = object : LocationTracker { override val fixes: Flow<LocationFix> = this@RecordingSessionRig.fixes.receiveAsFlow() },
        pressureProvider = object : PressureProvider { override val readings: Flow<PressureReading?> = pressure },
        elapsedRealtime = { nowNanos },
        recordTrackPoints = RecordTrackPointsUseCase(repository),
        listener = listener,
        log = object : RecordingLog {
            override fun info(message: String) { infos += message }
            override fun warn(message: String, error: Throwable?) { warnings += message }
        },
        evaluateSundownNow = { sundownEvaluations++ },
        evaluateBackByNow = { backByEvaluations++ },
        onPermissionDenied = { permissionDenied++ },
    )

    /** The three jobs, in the service's order, into [scope] (a test's `backgroundScope`). */
    fun launch(scope: CoroutineScope) {
        session.launchBarometer(scope)
        session.launchFixes(scope)
        session.launchFlushTimer(scope)
    }

    fun send(fix: LocationFix) {
        check(fixes.trySend(fix).isSuccess)
    }

    companion object {
        const val TRACK_ID = "track-under-test"

        /** Fix [i]: 10 s and 0.001 degrees (about 111 m) after fix i - 1, accuracy 4 m, GPS: every mode's sampler keeps it. */
        fun keptFix(i: Int, accuracy: Float = 4f, provider: FixProvider = FixProvider.GPS) = LocationFix.Update(
            lat = 45.0 + i * 0.001,
            lng = -122.0,
            altitude = null,
            accuracyMeters = accuracy,
            timestampEpochMillis = 1_790_000_000_000L + i * 10_000L,
            provider = provider,
        )
    }
}

/** Runs what is due now on the test's scheduler: the fixes sent and the writes they start. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.settle() = testScheduler.runCurrent()
