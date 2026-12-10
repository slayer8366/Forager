package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel.Companion.TAG
import com.zynergylabs.forager.app.domain.TRACK_READ_FAILURES_BEFORE_UNAVAILABLE
import com.zynergylabs.forager.app.domain.TrackReadStatus
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.KeptTail
import com.zynergylabs.forager.app.domain.NETWORK_FIXES_RECORDING_NOTICE
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.isMostlyNetworkFixes
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel.Companion.POLL_INTERVAL_MILLIS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The breadcrumb poll of [TrackRecordingViewModel] (UI split Phase 2.7, PR 4, dispatch 2026-10-19-30,
 * RECORD -1439), moved out of the ViewModel unchanged. It holds the poll's one job, the track the poll
 * last read, and the once-per-recording network-fixes flag. The ViewModel decides when the poll starts
 * and stops, from the same lines as before: [begin] from `startRecording`, `takeUpRunningRecording` and
 * `startReturn`; [cancel] from `clearRecordingState`; [cancelOnCleared] from `onCleared`. Each is
 * synchronous. The poll launches in [scope], the ViewModel's own `viewModelScope`, read each time rather
 * than kept, so it gets no scope, dispatcher or lifetime of its own. What it calls back into the
 * ViewModel ([settleTakenUpOrigin], [handStartPointToWatch], [nextNoticeId]) is called from the same place
 * in the poll body, in the same order, as before.
 *
 * ## Why breadcrumbs are polled, not reactive
 *
 * (Moved here from the ViewModel's own doc by the split before the way home, dispatch 2026-10-23-09 Amendment 1, part 0.)
 * [com.zynergylabs.forager.app.domain.TrackRepository] is plain suspend calls, matching every other Room-backed repository in this
 * app — there is no `Flow<Track>` to collect. [com.zynergylabs.forager.app.service.TrackRecordingService]
 * itself batches writes (every 20 points or 30 seconds, whichever first) rather than writing per
 * fix, so polling at roughly that same cadence ([POLL_INTERVAL_MILLIS]) shows breadcrumbs about as
 * fresh as the data actually is, without adding a reactive-query layer this database has never
 * needed anywhere else.
 *
 * ## The kept points not yet written (dispatch 2026-10-26-05, RECORD -1651)
 *
 * Polled alone, the line ended at the last written point, up to a write (30 s) and a poll (15 s) behind the walker.
 * So [begin] also collects [keptTail], the service's newest kept points (`AppContainer.recordingKeptTail`), into
 * [TrackRecordingUiState.recordingKeptTail], on each point kept; the line drawn is
 * [TrackRecordingUiState.recordingLine]. The flow is a `StateFlow` with no lock behind it, so nothing here waits on
 * the service's thread. [cancel] and [cancelOnCleared] stop it with the poll. What is written, and when, is unchanged.
 */
internal class TrackRecordingPoller(
    private val uiState: () -> TrackRecordingUiState,
    private val updateState: ((TrackRecordingUiState) -> TrackRecordingUiState) -> Unit,
    private val scope: () -> CoroutineScope,
    private val trackRepository: TrackRepository,
    private val settleTakenUpOrigin: suspend (ActiveTrack, Track) -> Unit,
    private val handStartPointToWatch: () -> Unit,
    /** The ViewModel's one notice counter, `++recordingNoticeIds`, shared with the trip-start warning and the background prompt. */
    private val nextNoticeId: () -> Int,
    /** The service's newest kept points (`AppContainer.recordingKeptTail.tail`); `null`, none collected. */
    private val keptTail: StateFlow<KeptTail>? = null,
    private val errorLog: ErrorLog = ErrorLog { _, _, _ -> },
) {

    private var pollingJob: Job? = null
    private var keptTailJob: Job? = null

    /** The track the 15 s poll last read for the active recording: what the route tick routes along. */
    var lastPolledTrack: Track? = null
        private set

    private var networkFixesNoticeShown = false

    /** Whether this recording's track has been read ([TrackReadStatus], in :shared, the rule both phones apply). */
    private var readStatus = TrackReadStatus.START

    /** The last failed read's throwable, for the recovery's log line; `null` once read again. */
    private var lastReadError: Throwable? = null

    /**
     * A recording started on this screen (`startRecording`): no track read yet, and the network-fixes
     * notice may show again. The ViewModel's two writes, `lastPolledTrack = null` and
     * `networkFixesNoticeShown = false`, in one call.
     */
    fun resetForNewRecording() {
        lastPolledTrack = null
        networkFixesNoticeShown = false
        resetReadStatus()
    }

    /**
     * No track read yet, the notice flag left as it is: a recording taken up (`takeUpRunningRecording`,
     * which deliberately does not reset the flag) and a cleared one (`clearRecordingState`).
     */
    fun resetPolledTrack() {
        lastPolledTrack = null
        resetReadStatus()
    }

    private fun resetReadStatus() {
        readStatus = TrackReadStatus.START
        lastReadError = null
        updateState { it.copy(wayBackTrackNotRead = false) }
    }

    fun begin(trackId: String) {
        keptTailJob?.cancel()
        keptTailJob = keptTail?.let { tail -> scope().launch { tail.collect { kept -> updateState { it.copy(recordingKeptTail = kept) } } } }
        pollingJob?.cancel()
        pollingJob = scope().launch {
            while (true) {
                trackRepository.getById(trackId).onFailure { error ->
                    // The owner, 2026-12-10: a failed read is no longer dropped in silence, and enough of them, with no track
                    // ever read, make the way back "Unable to calculate route" (TrackReadStatus).
                    if (uiState().activeTrack?.trackId == trackId) {
                        readStatus = readStatus.afterFailedRead()
                        lastReadError = error
                        updateState { it.copy(wayBackTrackNotRead = readStatus.routeUnavailable) }
                        val n = readStatus.failuresInARow
                        if (shouldLogFailedRead(n)) {
                            errorLog.w(TAG, "Couldn't read track '$trackId' for the breadcrumbs and the way back: failed read $n in a row.", error)
                        }
                    }
                }.onSuccess { track ->
                    if (track != null && uiState().activeTrack?.trackId == trackId) {
                        val failedBefore = readStatus.failuresInARow
                        readStatus = readStatus.afterRead()
                        updateState { it.copy(wayBackTrackNotRead = false) }
                        // The recovery, logged with the last failure's own throwable (ErrorLog takes a real one, never a made-up one).
                        lastReadError?.takeIf { failedBefore > 0 }?.let { last ->
                            errorLog.w(TAG, "Track '$trackId' read again after $failedBefore failed reads in a row; the last failure follows.", last)
                        }
                        lastReadError = null
                    }
                    updateState { it.copy(breadcrumbPoints = track?.points.orEmpty()) }
                    val active = uiState().activeTrack
                    if (track != null && active != null && active.trackId == trackId) settleTakenUpOrigin(active, track)
                    if (track != null && uiState().activeTrack?.trackId == trackId) lastPolledTrack = track
                    handStartPointToWatch()
                    // Timestamp-filter dispatch, Item 3: once per recording, the moment the read
                    // seam is seen to be excluding most of this track — see isMostlyNetworkFixes for
                    // why the threshold also waits for ten stored points before it can fire.
                    if (track != null && !networkFixesNoticeShown && track.isMostlyNetworkFixes()) {
                        networkFixesNoticeShown = true
                        updateState { it.copy(networkFixesNotice = RecordingNotice(nextNoticeId(), NETWORK_FIXES_RECORDING_NOTICE)) }
                    }
                }
                delay(POLL_INTERVAL_MILLIS)
            }
        }
    }

    /** Stops the poll: `clearRecordingState`'s own two lines, moved here unchanged. */
    fun cancel() {
        pollingJob?.cancel()
        pollingJob = null
        keptTailJob?.cancel()
        keptTailJob = null
    }

    /** `onCleared`'s own line: cancels the poll and, as before, leaves the field as it is. */
    fun cancelOnCleared() {
        pollingJob?.cancel()
        keptTailJob?.cancel()
    }
}

/**
 * Which failed reads in a row are logged (independent review S3): the first, the [TRACK_READ_FAILURES_BEFORE_UNAVAILABLE]th
 * (when the way back turns to "Unable to calculate route"), then every [FAILED_READ_LOG_EVERY]th, about every 5 minutes at the
 * 15 s poll, so a stuck database does not write a line every 15 s. The recovery is logged once, in the poll.
 */
internal fun shouldLogFailedRead(failuresInARow: Int): Boolean =
    failuresInARow == 1 || failuresInARow == TRACK_READ_FAILURES_BEFORE_UNAVAILABLE || failuresInARow % FAILED_READ_LOG_EVERY == 0

internal const val FAILED_READ_LOG_EVERY = 20
