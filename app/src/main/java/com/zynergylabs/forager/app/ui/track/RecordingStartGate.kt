package com.zynergylabs.forager.app.ui.track

import android.content.Context
import com.zynergylabs.forager.app.location.LocationSwitchProbe
import com.zynergylabs.forager.app.location.platformLocationSwitchOn
import com.zynergylabs.forager.app.location.locationSwitchOn
import com.zynergylabs.forager.app.location.hasLocationPermission

/**
 * What the record button's tap decides, before anything starts (bug 31, job 1). One small function of
 * its own — not a condition threaded into `MainActivity`'s `onToggleRecording` — so a test can replace
 * the phone's answer and read the decision.
 *
 * The order is the dispatch's: a recording that runs stops, then permission, then Location off, then
 * the start. Location off is the last check before starting because a tap on a running recording must
 * stop it whatever the phone's switch says: the walker who turned Location off mid-walk still has to
 * be able to end the track.
 *
 * Nothing here starts anything. [RecordingStartDecision.Start] is what the caller may act on; the other
 * three are reasons it may not.
 */
enum class RecordingStartDecision {
    /** A recording is running: the tap stops it. */
    Stop,

    /** The app holds no location permission: today's refusal, unchanged. */
    PermissionMissing,

    /** The phone's Location switch is off: nothing starts, and the Location-off dialog is asked for. */
    LocationOff,

    /** The tap may start a recording. */
    Start,
}

/**
 * The record button's gate. [hasPermission] and [isLocationOn] are the two questions it asks, and both
 * are seams: [recordStartDecisionFor] defaults each to the platform's real answer, and a test replaces
 * either. Neither is asked inside this function, so nothing here can reach the phone.
 */
fun recordStartDecision(
    isRecording: Boolean,
    hasPermission: Boolean,
    isLocationOn: Boolean,
): RecordingStartDecision = when {
    isRecording -> RecordingStartDecision.Stop
    !hasPermission -> RecordingStartDecision.PermissionMissing
    !isLocationOn -> RecordingStartDecision.LocationOff
    else -> RecordingStartDecision.Start
}

/**
 * [recordStartDecision] with both questions asked of the phone: the recording's own state, the app's
 * own permission through [permissionHeld], and the platform's Location switch through [probe]. Both
 * are replaceable, so a test drives this without a phone.
 */
fun recordStartDecisionFor(
    context: Context,
    isRecording: Boolean,
    probe: LocationSwitchProbe = platformLocationSwitchOn,
    permissionHeld: () -> Boolean = { hasLocationPermission(context) },
): RecordingStartDecision = recordStartDecision(
    isRecording = isRecording,
    hasPermission = permissionHeld(),
    isLocationOn = locationSwitchOn(context, probe),
)