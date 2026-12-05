package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One recording's loop: the fixes collected, each handed to the watches and run through [LocationSampler], the kept
 * points buffered and written in batches through [RecordTrackPointsUseCase], each kept point carrying the barometer's
 * latest reading if it is fresh. Shared so the Android service and an iOS holder drive the same loop (dispatch
 * 2026-12-04-06, `docs/audits/2026-12-04-shared-recording-session.md`; the owner, "A: the loop only (Recommended)",
 * RECORD -2287). Until then this was the body of `TrackRecordingService.startRecording`, moved here line for line.
 *
 * ## What it owns, and what it does not
 *
 * It owns the sampler and the last kept point, the buffer of kept points not yet written, the barometer's latest
 * reading, and three jobs: the barometer's collector, the fix collector, and the flush timer. It does **not** begin or
 * end any watch, end the track, post or take down any notification, or decide when a recording starts or stops: the
 * holder does all of that, and every decision to start or stop stays with it.
 *
 * ## One per recording
 *
 * Its buffer is its own. Before, the service held one buffer for every recording, and a stop's last write ran after the
 * service had already been cleared for the next start, so a start arriving before that write could have put the new
 * track's first points under the old track (the design report, section 4). The owner: "Accept it (Recommended)"
 * (RECORD -2287). A holder makes a new session for each recording and calls [flush] on the one that is ending.
 *
 * ## How a holder drives it
 *
 * [launchBarometer], [launchFixes] and [launchFlushTimer] each launch one job into the holder's scope, so the holder
 * calls them where the jobs belong among its own (on Android, at the same three positions in the recording's job as the
 * code they replaced, in the same order: launch order is behaviour, `.claude/skills/modular-code/SKILL.md`). Cancelling
 * the holder's job stops all three. To stop, the holder cancels first and then calls [flush] from outside the cancelled
 * job, so the last points are written and not cancelled with it.
 *
 * ## Threading
 *
 * Whatever the holder's scope runs on (Android: `Dispatchers.Default`). The buffer is guarded by [bufferMutex], so the
 * timer's write and the twentieth point's write never take the same point; the barometer's reading is [Volatile]; the
 * sampler and the last kept point are touched only by the fix collector.
 */
class RecordingSession(
    private val trackId: String,
    mode: TrackRecordingMode,
    private val locationTracker: LocationTracker,
    private val pressureProvider: PressureProvider,
    private val elapsedRealtime: ElapsedRealtimeClock,
    private val recordTrackPoints: RecordTrackPointsUseCase,
    private val listener: RecordingFixListener,
    private val log: RecordingLog,
    /** One sundown evaluation, launched when [RecordingFixListener.sundownOnFix] asks for one. It must not throw. */
    private val evaluateSundownNow: suspend () -> Unit,
    /** One back-by evaluation, launched when [RecordingFixListener.backByOnFix] asks for one. It must not throw. */
    private val evaluateBackByNow: suspend () -> Unit,
    /**
     * Called from inside the fix collector when the tracker reports the permission gone; the holder reports the halt and
     * stops the recording (RECORD -660, item 4). The collector is cancelled by that stop.
     */
    private val onPermissionDenied: () -> Unit,
) {
    private val sampler = LocationSampler(mode)
    private var lastAccepted: TrackPoint? = null

    private val bufferMutex = Mutex()
    private val pendingPoints = mutableListOf<TrackPoint>()

    /** The barometer's latest reading while the recording runs (RECORD -867); `null` with no barometer or none yet. */
    @Volatile private var latestPressure: PressureReading? = null

    /**
     * The barometer, only while recording (RECORD -864, -867). Each kept point carries the latest reading if it is fresh
     * ([pressureForPoint]); with no barometer the walk's heights are read from smoothed GPS.
     */
    fun launchBarometer(scope: CoroutineScope): Job = scope.launch {
        pressureProvider.readings.collect { reading ->
            if (reading == null) log.info("No barometer on this phone; track '$trackId' reads its heights from smoothed GPS.")
            latestPressure = reading
        }
    }

    /**
     * The fix collector. For each fix, in this order: every raw fix to the return, sundown, back-by and way-home watches;
     * then the sampler; then, for a kept point, to the return watch, the way home and the recording line, and into the
     * buffer, written at once when it holds [FLUSH_BATCH_SIZE].
     */
    fun launchFixes(scope: CoroutineScope): Job = scope.launch {
        locationTracker.fixes.collect { fix ->
            when (fix) {
                is LocationFix.Update -> {
                    val candidate = fix.toTrackPoint().copy(pressureHpa = pressureForPoint(latestPressure, elapsedRealtime.nowNanos()))
                    // Dispatch 2026-09-28-658 (R1): each watch call is guarded, as the
                    // sundown tick is. A watch that throws on this fix loses this fix; the
                    // point is still sampled and saved, and the recording goes on.
                    guardWatch("The return watch", candidate) { listener.returnOnFix(candidate, fix.provider) }
                    // Dispatch 2026-09-28-516: every raw fix to the sundown watch too, and
                    // an evaluation at once on the first, so a recording started past the
                    // leave-by time does not wait for the timer.
                    if (guardWatch("The sundown watch", candidate) { listener.sundownOnFix(candidate, fix.provider) } == true) {
                        launch { evaluateSundownNow() }
                    }
                    // Dispatch 2026-09-28-645 (RECORD -674, -687): every raw fix to the
                    // back-by watch, guarded as the two above are, so a back-by watch that
                    // throws loses this fix and nothing else.
                    // Dispatch 2026-09-28-796 (RECORD -797): and evaluated at once when its time has come, not
                    // only on the timer, which stalls while the processor sleeps.
                    if (guardWatch("The back-by watch", candidate) { listener.backByOnFix(candidate, fix.provider) } == true) {
                        launch { evaluateBackByNow() }
                    }
                    // Dispatch 2026-10-24-10: every raw fix to the way home too, guarded as the others are.
                    guardWatch("The way-home watch", candidate) { listener.wayHomeOnFix(candidate, fix.provider) }
                    if (sampler.shouldAccept(lastAccepted, candidate)) {
                        lastAccepted = candidate
                        // Dispatch 2026-09-28-425: the kept point to the watch too, which
                        // measures a return against the track as it stood at Return.
                        guardWatch("The return watch's kept point", candidate) { listener.returnOnKeptPoint(candidate) }
                        // Dispatch 2026-10-25-10 (RECORD -1636): and to the way home, which starts from the newest
                        // kept point, written or not. Guarded as the others are.
                        guardWatch("The way-home watch's kept point", candidate) { listener.wayHomeOnKeptPoint(trackId, candidate) }
                        // Dispatch 2026-10-26-05 (RECORD -1651): and to the recording line, which reaches the newest
                        // kept point, written or not. Nothing below, what is written or when, changes.
                        guardWatch("The recording line's kept point", candidate) { listener.recordingLineOnKeptPoint(trackId, candidate) }
                        val shouldFlush = bufferMutex.withLock {
                            pendingPoints += candidate
                            pendingPoints.size >= FLUSH_BATCH_SIZE
                        }
                        if (shouldFlush) flush()
                    }
                }
                LocationFix.PermissionDenied -> onPermissionDenied()
            }
        }
    }

    /** Every [FLUSH_INTERVAL_MILLIS] from the start, whatever the twentieth point wrote in between: not reset by it. */
    fun launchFlushTimer(scope: CoroutineScope): Job = scope.launch {
        while (isActive) {
            delay(FLUSH_INTERVAL_MILLIS)
            flush()
        }
    }

    /**
     * Writes the kept points not yet written, and empties the buffer. A failed write is logged with its count and its
     * points are not put back, as before. Called by the session itself, and by the holder once on stop, after
     * cancelling its job.
     */
    suspend fun flush() {
        val toWrite = bufferMutex.withLock {
            val copy = pendingPoints.toList()
            pendingPoints.clear()
            copy
        }
        if (toWrite.isEmpty()) return
        recordTrackPoints(trackId, toWrite).onFailure { error ->
            log.warn("Couldn't persist ${toWrite.size} point(s) for track '$trackId'.", error)
        }
    }

    /**
     * One watch call for one fix (dispatch 2026-09-28-658, R1). Anything it throws is logged and dropped: the collector
     * runs as a child of the recording, and an exception escaping it would cancel the recording with it, so no later
     * point would be saved. Returns the call's result, or `null` when it threw.
     */
    private inline fun <T> guardWatch(what: String, fix: TrackPoint, call: () -> T): T? =
        try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn("$what failed on the fix at ${fix.timestampEpochMillis}; the point is still recorded and the next fix tries again.", e)
            null
        }

    companion object {
        // Whichever comes first flushes the buffer: this many points accepted, or this much time
        // elapsed — the same "don't let irreplaceable field data sit unwritten for too long if the
        // service is killed" reasoning as ForagerDatabase's doc comment on why tracks get a real
        // migration in the first place, just applied to the in-memory buffer ahead of it.
        const val FLUSH_BATCH_SIZE = 20
        const val FLUSH_INTERVAL_MILLIS = 30_000L
    }
}
