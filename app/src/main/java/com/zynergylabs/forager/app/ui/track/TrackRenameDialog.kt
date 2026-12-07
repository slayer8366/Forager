package com.zynergylabs.forager.app.ui.track

import androidx.compose.runtime.Composable

internal const val TRACK_RENAME_DIALOG_TAG = "track-rename-dialog"
internal const val TRACK_RENAME_FIELD_TAG = "track-rename-field"
internal const val RENAME_TRACK_FAILED_MESSAGE = "STUB"

/** STUB for the red run. */
@Composable
internal fun TrackRenameDialog(currentName: String?, startTime: String, overMap: Boolean, onSave: (String) -> Unit, onDismiss: () -> Unit) = Unit
