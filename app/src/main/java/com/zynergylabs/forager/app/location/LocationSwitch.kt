package com.zynergylabs.forager.app.location

import android.content.Context
import androidx.core.location.LocationManagerCompat

/**
 * Bug 31, job 1: no recording starts while Location is off.
 *
 * The record button's third case, between the missing-permission case and the start (`MainActivity`'s
 * `onToggleRecording`): a tap with the phone's Location switched off in its own settings starts
 * nothing — no Track row, no service, no notification — and asks for a dialog instead. The permission
 * above it says the app may be told where it is; this says the phone is willing to say. Both are true
 * of a recording or neither is, and only the second one has no OS error behind it: a recording that
 * starts with Location off simply never gets a fix, which is the fault this job exists for.
 *
 * `LocationManagerCompat.isLocationEnabled` needs no permission and reads the phone's own switch; an
 * app cannot turn it on, which is why the dialog's first button opens the phone's Location settings
 * page ([LocationSettingsPages]) rather than acting here. Nothing starts by itself after that: the
 * walker taps record again.
 *
 * ## The seam
 *
 * [LocationSwitchProbe] is the one function this answer goes through, so a test can replace it —
 * Robolectric has no switch for the phone's Location to report. [platformLocationSwitchOn] is the real
 * one, and nothing else reads it: the whole of the gate is [locationSwitchOn].
 */
fun interface LocationSwitchProbe {
    fun probe(context: Context): Boolean
}

/** The real answer, as the platform gives it. */
internal val platformLocationSwitchOn = LocationSwitchProbe { context ->
    LocationManagerCompat.isLocationEnabled(context.getSystemService(android.location.LocationManager::class.java))
}

/** Whether Location is on, as the phone reports it, through [probe]. */
fun locationSwitchOn(context: Context, probe: LocationSwitchProbe = platformLocationSwitchOn): Boolean =
    probe.probe(context)