package com.zynergylabs.forager.app.ui.track

/**
 * Where one rename stands (dispatch 2026-12-06-02; the owner, 2026-12-08: "Keep the prompt open, error inside"): the track
 * being renamed and whether its write is still running, failed, or saved. Held by [TrackRecordingUiState.trackRename], so a
 * rotation does not lose it.
 */
data class TrackRenameState(val trackId: String, val outcome: Outcome) {
    enum class Outcome { SAVING, FAILED, SAVED }
}

/**
 * What the details sheet needs to rename a track, passed down as one bundle (modular-code: a composable takes a bundle, not a
 * growing list of parameters): the current [state], [onRename] (the track's id and the typed name) and [onDone], which the
 * prompt calls when it closes, to forget the state.
 */
class TrackRenaming(
    val state: TrackRenameState?,
    val onRename: (String, String?) -> Unit,
    val onDone: () -> Unit,
)
