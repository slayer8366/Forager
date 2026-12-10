package com.zynergylabs.forager.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The recording service's report that it has stored a track's end (dispatch 2026-10-21-02, RECORD -1521):
 * the id of the last track whose `endedAtEpochMillis` the service wrote. Held by `AppContainer`, as
 * [RecordingHalts] is, so it outlives the Activity; the service writes it, the recording ViewModel reads it.
 *
 * **Why a report and not a reload on Stop.** The screen's Stop only clears the screen's state. The service
 * ends the row later, asynchronously, after it has written the buffered points
 * (`TrackRecordingService.stopRecording`). A reload started from the screen's Stop could run before that
 * write and find the track still open, or not yet worth showing. This is reported only after the write has
 * succeeded, so a reload it starts can never be early.
 *
 * **What it is for.** The ViewModel reloads its track list when this changes, so a finished track is in
 * Records at once (it was missing until the Tracks chip was tapped or the app restarted). The ViewModel
 * decides to reload (RECORD -1450); this only says the write is done.
 *
 * A [StateFlow] keeps only the latest id, so a ViewModel created later reads the last one and reloads once.
 * That is harmless: a reload reads what is stored. A second report of the same id does not emit again, which
 * is also harmless: the reload the first one started already read that track's end.
 *
 * **An end that could not be stored** (the owner, 2026-12-10: "Tell me, on both phones"; the planner's calls, made so the
 * owner's words are true): the service reports it through [reportFailed] after its one immediate retry. [failed] keeps each
 * such track, with the time of its Stop, for the screen to end the next time it comes to the foreground; in a later process
 * the list is empty and the abandoned-track sweep ends the track instead. [notice] carries the words to tell, once, for a
 * Stop only (a halt has already said why): forgotten by [acknowledgeNotice] when shown, or dropped by [reportEndedLater] if
 * the end is stored before it was shown.
 */
class TrackEnds {
    private val _latest = MutableStateFlow<String?>(null)
    val latest: StateFlow<String?> = _latest.asStateFlow()

    private val _failed = MutableStateFlow<List<TrackEndFailure>>(emptyList())
    val failed: StateFlow<List<TrackEndFailure>> = _failed.asStateFlow()

    private val _notice = MutableStateFlow<TrackEndFailedNotice?>(null)
    val notice: StateFlow<TrackEndFailedNotice?> = _notice.asStateFlow()

    private var noticeSeq = 0

    /** The service stored the end of [trackId]. Call only after the write has succeeded. */
    fun report(trackId: String) {
        _latest.value = trackId
    }

    /** The service could not store [trackId]'s end, stopped at [stoppedAtEpochMillis]; [tellPerson] for a Stop, not a halt. */
    fun reportFailed(trackId: String, stoppedAtEpochMillis: Long, tellPerson: Boolean) {
        _failed.update { list -> list.filterNot { it.trackId == trackId } + TrackEndFailure(trackId, stoppedAtEpochMillis) }
        if (tellPerson) _notice.value = TrackEndFailedNotice(trackId, synchronized(this) { ++noticeSeq })
    }

    /** The notice [seq] was shown: forget it. A later notice is kept. */
    fun acknowledgeNotice(seq: Int) {
        _notice.update { current -> if (current?.seq == seq) null else current }
    }

    /** [trackId]'s end was stored later, by the screen's retry: off the list, reported as an end, and its notice dropped if unshown. */
    fun reportEndedLater(trackId: String) {
        _failed.update { list -> list.filterNot { it.trackId == trackId } }
        _notice.update { current -> if (current?.trackId == trackId) null else current }
        report(trackId)
    }
}

/** A track whose end could not be stored, and when its recording was stopped: the end time a retry writes. */
data class TrackEndFailure(val trackId: String, val stoppedAtEpochMillis: Long)

/** The words to tell for [trackId]'s failed end; [seq] tells one report from the next. */
data class TrackEndFailedNotice(val trackId: String, val seq: Int)
