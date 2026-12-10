package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.TrackEnds
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel.Companion.TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A Stop whose end the service could not store, on the screen's side, beside [TrackRecordingViewModel] as its deletes and
 * renames are (the owner, 2026-12-10: "Tell me, on both phones", with the words of [TRACK_END_FAILED_MESSAGE]; the planner's
 * technical calls, made so those words are true on Android, where the abandoned-track sweep runs only in a later process).
 *
 * - [watch] copies [TrackEnds.notice] into [TrackRecordingUiState.trackEndFailedNotice], the notice-with-id the screen's one
 *   snackbar host shows (`AvailabilityScreenNotices`), on every tab. [onNoticeShown] forgets it as it is shown, here and in
 *   [TrackEnds], so it is shown once, a recreated or reopened screen included.
 * - [retryFailedEnds] runs at each return to the foreground (`onEnteredForeground`): each track in [TrackEnds.failed] is ended
 *   at the time of its Stop through `endIfOpen`, which writes only a row still open. Stored: [TrackEnds.reportEndedLater],
 *   which reloads the lists (Records shows the walk's figures) and drops the notice if it was not yet shown; nothing is said.
 *   Failed again: logged, nothing new is said, and the next return to the foreground tries again. Words already handed to the
 *   screen for that track are withdrawn through [TrackRecordingUiState.trackEndFailedNoticeWithdrawn] (independent review S2):
 *   the snackbar is indefinite, and would otherwise go on saying the end was not saved.
 */
internal class TrackRecordingEndFailures(
    private val updateState: ((TrackRecordingUiState) -> TrackRecordingUiState) -> Unit,
    private val scope: () -> CoroutineScope,
    private val trackEnds: TrackEnds?,
    private val trackRepository: TrackRepository,
    private val errorLog: ErrorLog,
) {
    private var shownSeq: Int? = null

    /** The notice id handed to the screen for each track, so a later saved end can take its words down (review S2). */
    private val noticeIdByTrack = mutableMapOf<String, Int>()

    fun watch() {
        val ends = trackEnds ?: return
        scope().launch {
            ends.notice.collect { notice ->
                shownSeq = notice?.seq
                notice?.let { noticeIdByTrack[it.trackId] = it.seq }
                updateState { it.copy(trackEndFailedNotice = notice?.let { n -> RecordingNotice(n.seq, TRACK_END_FAILED_MESSAGE) }) }
            }
        }
    }

    fun onNoticeShown() {
        updateState { it.copy(trackEndFailedNotice = null) }
        shownSeq?.let { seq -> trackEnds?.acknowledgeNotice(seq) }
    }

    fun retryFailedEnds() {
        val ends = trackEnds ?: return
        for (failure in ends.failed.value) {
            scope().launch {
                trackRepository.endIfOpen(failure.trackId, failure.stoppedAtEpochMillis)
                    .onSuccess {
                        ends.reportEndedLater(failure.trackId)
                        // Words already on screen (or queued behind another snackbar) no longer hold: take them down (review S2).
                        noticeIdByTrack.remove(failure.trackId)?.let { id -> updateState { it.copy(trackEndFailedNoticeWithdrawn = id) } }
                    }
                    .onFailure { error -> errorLog.w(TAG, "Couldn't end track '${failure.trackId}' on return; the next return tries again.", error) }
            }
        }
    }
}
