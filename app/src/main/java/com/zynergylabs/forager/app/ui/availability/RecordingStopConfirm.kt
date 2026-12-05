package com.zynergylabs.forager.app.ui.availability

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * The on-screen Stop asks first (dispatch 2026-12-05-01; the owner: "Confirm from the bottom", RECORD -2288). Composes
 * [StopRecordingSheet] while it is open and hands back what the Record badge should call: while [isRecording], a tap only opens
 * the sheet, and only its "Stop recording" calls [onToggleRecording]; while not recording, a tap calls [onToggleRecording] at
 * once, so Record starts as before. The badge keeps calling one lambda, so the upright pill and the landscape L are both covered.
 *
 * The notification's "Stop recording" does not come here and stays one tap (the owner: "Stays one tap (Recommended)", RECORD
 * -2293): it is the service's own action, the one control that must work whatever this screen believes.
 *
 * The open flag is [rememberSaveable], so the sheet survives the activity being recreated (a dark-mode switch); rotation does not
 * recreate `MainActivity` (its manifest entry handles orientation). After process death it probably does not come back: the
 * effect below closes it if the restored screen first reads not recording (review N6; unverified, a phone check). If the recording ends by any other route
 * while the sheet is up (the shade, a halt), the sheet closes: there is nothing left to ask about, and closing it stops nothing.
 */
@Composable
internal fun recordingStopConfirm(
    isRecording: Boolean,
    onToggleRecording: () -> Unit,
    /** Whether a map is drawn beneath the sheet (the Maps tab): its container is then at the map chrome's alpha. */
    overMap: Boolean,
): () -> Unit {
    var asking by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isRecording) {
        if (!isRecording) asking = false
    }
    if (asking) {
        StopRecordingSheet(
            onStop = {
                asking = false
                onToggleRecording()
            },
            onKeep = { asking = false },
            overMap = overMap,
        )
    }
    return if (isRecording) ({ asking = true }) else onToggleRecording
}
