package com.zynergylabs.forager.app.location

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log

/**
 * The phone's own Location settings page, where the "Turn it on" button of the Location-off dialog
 * goes (bug 31, job 1). An app cannot switch Location on itself, so the button hands the walker to the
 * phone's page; Back returns to Forager. Nothing starts by itself afterwards: the walker taps record
 * again.
 *
 * Follows [com.zynergylabs.forager.app.ui.availability.launchAppDetailsSettings], the app's own App
 * info page: no new-task flag, opened from the Activity so Back comes back to it, and a phone with no
 * such page is logged and not crashed on.
 */
internal fun locationSettingsIntent(): Intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)

/** Opens the phone's Location settings page. A phone with no such page is logged, not crashed on. */
internal fun launchLocationSettings(context: Context, onOpened: (Boolean) -> Unit = {}) {
    try {
        context.startActivity(locationSettingsIntent())
        onOpened(true)
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "This phone has no Location settings page to open; the Location-off dialog did nothing.", e)
        onOpened(false)
    }
}

private const val TAG = "LocationSettings"