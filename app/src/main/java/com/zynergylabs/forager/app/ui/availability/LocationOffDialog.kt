package com.zynergylabs.forager.app.ui.availability

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.zynergylabs.forager.app.R
import com.zynergylabs.forager.app.ui.map.mapChromeContainerColor
import com.zynergylabs.forager.app.ui.map.mapChromeContentColor
import com.zynergylabs.forager.app.ui.map.mapChromeFill
import com.zynergylabs.forager.app.ui.theme.navigationBarContainerColor

/** The Location-off dialog's nodes, for the tests. */
internal const val LOCATION_OFF_DIALOG_TAG = "location-off-dialog"
internal const val LOCATION_OFF_DIALOG_TURN_ON_TAG = "location-off-dialog-turn-on"
internal const val LOCATION_OFF_DIALOG_NOT_NOW_TAG = "location-off-dialog-not-now"

/**
 * Bug 31, job 1: with the phone's Location switched off, a tap on record starts nothing and says why.
 * The four words are the owner's, in `values/strings.xml`.
 *
 * The same [AlertDialog] shape as [ExitNavigationPrompt] and the rest of this app's dialogs over a map:
 * the map chrome's container colour at 80% where a map is drawn beneath, the content colour pinned to
 * the unaltered role's own, and a test tag on the dialog and on both buttons.
 *
 * Only "Turn it on" acts. "Not now", a tap outside and the dialog's own Back all dismiss it and do
 * nothing else — in particular nothing starts, and the walker taps record again after turning Location
 * on. The first button opens the phone's Location settings page; an app cannot switch Location on
 * itself, so the change is the phone's to make. See
 * [com.zynergylabs.forager.app.location.launchLocationSettings].
 */
@Composable
internal fun LocationOffDialog(
    onTurnOn: () -> Unit,
    onNotNow: () -> Unit,
    /** Whether a map is drawn on screen beneath the dialog: its container is then at the map chrome's alpha. */
    overMap: Boolean = false,
) {
    val dialogColor = mapChromeFill(navigationBarContainerColor(), overMap)
    AlertDialog(
        onDismissRequest = onNotNow,
        title = { Text(stringResource(R.string.location_off_dialog_title)) },
        text = { Text(stringResource(R.string.location_off_dialog_text), modifier = Modifier.mapChromeContentColor(LocalContentColor.current)) },
        confirmButton = {
            TextButton(onClick = onTurnOn, modifier = Modifier.testTag(LOCATION_OFF_DIALOG_TURN_ON_TAG)) { Text(stringResource(R.string.location_off_dialog_turn_on)) }
        },
        dismissButton = {
            TextButton(onClick = onNotNow, modifier = Modifier.testTag(LOCATION_OFF_DIALOG_NOT_NOW_TAG)) { Text(stringResource(R.string.location_off_dialog_not_now)) }
        },
        modifier = Modifier.testTag(LOCATION_OFF_DIALOG_TAG).mapChromeContainerColor(dialogColor),
        containerColor = dialogColor,
    )
}