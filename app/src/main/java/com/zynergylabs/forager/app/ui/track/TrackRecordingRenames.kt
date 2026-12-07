package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.RenameTrackUseCase
import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel.Companion.TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Renaming a track for [TrackRecordingViewModel] (dispatch 2026-12-06-02; the owner: "Rename on both", Forager-iOS RECORD
 * -338; "Button in details sheet", "All tracks", "Couldn't rename track.", RECORD -2309), beside it in the pattern of
 * [TrackRecordingPendingDeletes]: every write to the screen's state goes through [updateState], and the coroutine launches in
 * [scope], the ViewModel's own `viewModelScope`, read each time rather than kept. It starts and stops none of the recording's
 * jobs.
 *
 * A written name reloads the list ([reloadTracks]), which also clears an earlier failure line. A failed write is logged and
 * shown above the Tracks list as [RENAME_TRACK_FAILED_MESSAGE]; the list is not touched, so the track keeps the name it had.
 */
internal class TrackRecordingRenames(
    private val updateState: ((TrackRecordingUiState) -> TrackRecordingUiState) -> Unit,
    private val scope: () -> CoroutineScope,
    private val renameTrack: RenameTrackUseCase,
    private val errorLog: ErrorLog,
    private val reloadTracks: () -> Unit,
) {
    fun rename(trackId: String, name: String?) {
        scope().launch {
            renameTrack(trackId, name)
                .onSuccess { reloadTracks() }
                .onFailure { error ->
                    errorLog.w(TAG, "Couldn't rename track '$trackId'.", error)
                    updateState { it.copy(tracksErrorMessage = RENAME_TRACK_FAILED_MESSAGE) }
                }
        }
    }
}
