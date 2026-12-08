package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.RenameTrackUseCase
import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel.Companion.TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Renaming a track for [TrackRecordingViewModel] (dispatch 2026-12-06-02; the owner: "Rename on both", Forager-iOS RECORD
 * -338; "Button in details sheet", "All tracks", "Couldn't rename track.", RECORD -2309), beside it in the pattern of
 * [TrackRecordingPendingDeletes]: every write to the screen's state goes through [updateState], and the coroutine launches in
 * [scope], the ViewModel's own `viewModelScope`, read each time rather than kept, so a write outlives a closed sheet. It
 * starts and stops none of the recording's jobs.
 *
 * Where the rename stands is [TrackRecordingUiState.trackRename], which the prompt reads (the owner, 2026-12-08: "Keep the
 * prompt open, error inside (Recommended)"): SAVING while it writes; SAVED once the name is written and the list re-read, and
 * the prompt then closes; FAILED when the write failed, logged, and the prompt stays open with the typed name and "Couldn't
 * rename track." under the field. The line above the Tracks list is not used for a rename. [clear] forgets it when the
 * prompt closes.
 */
internal class TrackRecordingRenames(
    private val updateState: ((TrackRecordingUiState) -> TrackRecordingUiState) -> Unit,
    private val scope: () -> CoroutineScope,
    private val renameTrack: RenameTrackUseCase,
    private val errorLog: ErrorLog,
    private val reloadTracks: () -> Job,
) {
    fun rename(trackId: String, name: String?) {
        set(TrackRenameState(trackId, TrackRenameState.Outcome.SAVING))
        scope().launch {
            renameTrack(trackId, name)
                .onSuccess {
                    // The list is re-read before SAVED, so the title the prompt uncovers is already the new one.
                    reloadTracks().join()
                    set(TrackRenameState(trackId, TrackRenameState.Outcome.SAVED))
                }
                .onFailure { error ->
                    errorLog.w(TAG, "Couldn't rename track '$trackId'.", error)
                    set(TrackRenameState(trackId, TrackRenameState.Outcome.FAILED))
                }
        }
    }

    fun clear() = set(null)

    private fun set(state: TrackRenameState?) = updateState { it.copy(trackRename = state) }
}
