package com.zynergylabs.forager.app.ui.availability

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.R
import com.zynergylabs.forager.app.ui.map.MapChromeSheetNavigationBar
import com.zynergylabs.forager.app.ui.map.mapChromeContainerColor
import com.zynergylabs.forager.app.ui.map.mapChromeContentColor
import com.zynergylabs.forager.app.ui.map.mapChromeFill
import com.zynergylabs.forager.app.ui.theme.Spacing
import com.zynergylabs.forager.app.ui.theme.navigationBarContainerColor

internal const val STOP_RECORDING_SHEET_TAG = "stop-recording-sheet"
internal const val STOP_RECORDING_SHEET_STOP_TAG = "stop-recording-sheet-stop"
internal const val STOP_RECORDING_SHEET_KEEP_TAG = "stop-recording-sheet-keep"

/** Each choice's row: above the 48 dp minimum, for a moving, gloved or wet thumb (field-instrument rule 2). */
private val STOP_RECORDING_SHEET_ROW_MIN_HEIGHT = 56.dp

/**
 * What a tap on Stop raises (dispatch 2026-12-05-01; the owner: "Confirm from the bottom", RECORD -2288): two choices from the
 * bottom of the screen, "Stop recording" then "Keep recording", and nothing else (no title: the ruling names the two choices).
 *
 * The app's one modal sheet pattern, reused rather than a new component: Material3's [ModalBottomSheet] as
 * `ui/log/RecordDetailsSheet.kt` holds it, fully expanded, its container the navigation bar's colour at the map chrome's alpha
 * over a map and solid elsewhere, its content colour opaque (CLAUDE.md, "Nothing fully obstructs the map view"), and the band
 * under it following the sheet ([MapChromeSheetNavigationBar]). Only [onStop] stops; "Keep recording", a scrim touch, a drag
 * down and Back all call [onKeep]. A second tap on Stop lands on the scrim, so it can only keep recording, never confirm.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StopRecordingSheet(
    onStop: () -> Unit,
    onKeep: () -> Unit,
    /** Whether a map is drawn beneath: the container is then at the map chrome's alpha. */
    overMap: Boolean,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerColor = mapChromeFill(navigationBarContainerColor(), overMap)
    val contentColor = contentColorFor(navigationBarContainerColor())
    ModalBottomSheet(
        onDismissRequest = onKeep,
        sheetState = sheetState,
        modifier = Modifier.testTag(STOP_RECORDING_SHEET_TAG).mapChromeContainerColor(containerColor),
        containerColor = containerColor,
        contentColor = contentColor,
    ) {
        if (overMap) MapChromeSheetNavigationBar()
        StopRecordingSheetContent(onStop = onStop, onKeep = onKeep)
    }
}

/** The sheet's two rows, in the ruling's order. Its own composable so a screenshot can draw it without the sheet's window. */
@Composable
internal fun StopRecordingSheetContent(onStop: () -> Unit, onKeep: () -> Unit) {
    Column(
        modifier = Modifier
            .mapChromeContentColor(LocalContentColor.current)
            .fillMaxWidth()
            .padding(bottom = Spacing.lg),
    ) {
        StopRecordingSheetRow(stringResource(R.string.stop_recording_sheet_stop), STOP_RECORDING_SHEET_STOP_TAG, onStop)
        StopRecordingSheetRow(stringResource(R.string.stop_recording_sheet_keep), STOP_RECORDING_SHEET_KEEP_TAG, onKeep)
    }
}

@Composable
private fun StopRecordingSheetRow(text: String, tag: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = STOP_RECORDING_SHEET_ROW_MIN_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg)
            .testTag(tag),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
