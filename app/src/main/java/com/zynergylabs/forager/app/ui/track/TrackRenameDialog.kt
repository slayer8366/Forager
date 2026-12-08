package com.zynergylabs.forager.app.ui.track

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zynergylabs.forager.app.ui.map.mapChromeContainerColor
import com.zynergylabs.forager.app.ui.map.mapChromeFill
import com.zynergylabs.forager.app.ui.theme.Spacing

/** The rename prompt's surface and its one field, for tests. */
internal const val TRACK_RENAME_DIALOG_TAG = "track-rename-dialog"
internal const val TRACK_RENAME_FIELD_TAG = "track-rename-field"
internal const val TRACK_RENAME_ERROR_TAG = "track-rename-error"

/** Dispatch 2026-12-06-02: the owner's words, Forager-iOS RECORD -339 ("Approved as written"). */
internal const val RENAME_TRACK_ACTION_LABEL = "Rename"
internal const val RENAME_TRACK_TITLE = "Rename track"
internal const val RENAME_TRACK_SAVE_LABEL = "Save"

/**
 * Shown under the field when a rename could not be written: the words, RECORD -2309 ("Approved as written"); the place, the
 * owner 2026-12-08: "Keep the prompt open, error inside (Recommended)".
 */
internal const val RENAME_TRACK_FAILED_MESSAGE = "Couldn't rename track."

/**
 * "Rename track" (dispatch 2026-12-06-02; the owner's words, Forager-iOS RECORD -339): one field holding the track's current
 * name, showing [startTime] (as the track's title would read with no name) until something is typed, and "Cancel" and "Save".
 * A failed Save keeps the prompt open with what was typed and [RENAME_TRACK_FAILED_MESSAGE] under the field (the owner,
 * 2026-12-08, "Keep the prompt open, error inside"); Save can be tried again, Cancel closes.
 * Save is always offered: saving an empty field clears the name, and the placeholder already shows what the track will then
 * be called (RECORD -2309, "All tracks": a blank name shows the start time). The keyboard's Done saves. What is typed
 * survives a rotation. Trimming is the use case's ([com.zynergylabs.forager.app.domain.RenameTrackUseCase]).
 *
 * A plain [Dialog] with `usePlatformDefaultWidth = false`, as `WaypointNameDialog` is, for the reason recorded there (an
 * `AlertDialog` whose only focusable is a text field never settled under Robolectric). Over a map its fill is at the map
 * chrome's alpha, as every surface over a map is (CLAUDE.md, UX defaults).
 */
@Composable
internal fun TrackRenameDialog(
    currentName: String?,
    startTime: String,
    overMap: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    /** The last Save failed: [RENAME_TRACK_FAILED_MESSAGE] under the field, in the error colour, and announced. */
    failed: Boolean = false,
    /** A Save is being written: both buttons wait, and Back or a tap outside does not close the prompt mid-write. */
    saving: Boolean = false,
) {
    val initial = currentName.orEmpty()
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initial, selection = TextRange(0, initial.length)))
    }
    val focus = remember { FocusRequester() }
    val dialogColor = mapChromeFill(MaterialTheme.colorScheme.surfaceContainerHigh, overMap)
    Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(Spacing.md),
            color = dialogColor,
            modifier = Modifier
                .padding(horizontal = Spacing.lg)
                .testTag(TRACK_RENAME_DIALOG_TAG)
                .mapChromeContainerColor(dialogColor),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(RENAME_TRACK_TITLE, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = field,
                    onValueChange = { field = it },
                    placeholder = { Text(startTime) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (!saving) onSave(field.text) }),
                    isError = failed,
                    supportingText = if (failed) {
                        {
                            Text(
                                RENAME_TRACK_FAILED_MESSAGE,
                                modifier = Modifier
                                    .testTag(TRACK_RENAME_ERROR_TAG)
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(TRACK_RENAME_FIELD_TAG),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
                    TextButton(onClick = { onSave(field.text) }, enabled = !saving) { Text(RENAME_TRACK_SAVE_LABEL) }
                }
                // The field takes focus when the prompt opens, with the name selected, so typing replaces it at once.
                LaunchedEffect(Unit) { focus.requestFocus() }
            }
        }
    }
}
