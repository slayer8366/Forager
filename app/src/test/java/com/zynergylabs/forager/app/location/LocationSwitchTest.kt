package com.zynergylabs.forager.app.location

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Bug 31, job 1, the two pieces the record button's gate is built from: the answer to "is Location on",
 * and the phone's Location settings page.
 *
 * The answer has two halves, and this file pins both. The real one reads the phone's own switch —
 * Robolectric sets it with `setLocationEnabled`, and the answer follows it (its own refusal of
 * `setLocationMode` on API 28 and above names that method); a replaced one is what the question
 * returns, which is what the gate's tests drive it with.
 *
 * Both the Activity and the decision read the platform's probe by default; only the tests replace it.
 *
 * The settings page is read off a real [Activity], as `DirectionsIntentTest` reads a `geo:` intent:
 * what the framework was actually asked to start, not a stand-in for it. Robolectric's package manager
 * does *not* refuse an intent because nothing handles it — it records it — so the "this phone has no
 * such page" route is driven below with a Context that throws it, and the other direction registers a
 * page.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocationSwitchTest {

    private lateinit var context: Application

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `a replaced answer is what the question returns, whichever way the phone's own would go`() {
        val on = locationSwitchOn(context) { true }
        val off = locationSwitchOn(context) { false }

        assertTrue("the probe said on: the answer is on", on)
        assertFalse("the probe said off: the answer is off", off)
    }

    /*
     * Both halves are pinned here: the replaced answer, above, which is what the gate's tests drive it
     * with, and the real one, directly below, which follows the phone's own switch. What no rig can say
     * is what a particular phone reports on its own screen; that stays a device check and is claimed
     * nowhere in this change.
     */

    @Test
    fun `the real answer reads the phone's own Location switch`() {
        // Robolectric refuses `setLocationMode` on API 28 and above and names this one instead: the
        // phone's own switch, which is what the platform's helper reads. Providers are not it — that is
        // what the earlier attempts toggled, and why they moved nothing.
        val shadow = Shadows.shadowOf(context.getSystemService(android.location.LocationManager::class.java))

        shadow.setLocationEnabled(true)
        val on = platformLocationSwitchOn.probe(context)

        shadow.setLocationEnabled(false)
        val off = platformLocationSwitchOn.probe(context)

        assertTrue("Location on, as the phone's switch says", on)
        assertFalse("Location off, as the phone's switch says", off)
    }

    @Test
    fun `the settings page is the phone's own Location settings, with no new task`() {
        val intent = locationSettingsIntent()

        assertEquals(
            "the phone's own Location settings page",
            Settings.ACTION_LOCATION_SOURCE_SETTINGS,
            intent.action,
        )
        assertEquals(
            "opened from Forager, so Back returns here",
            0,
            intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK,
        )
        assertNull("no particular app is named", intent.component)
        assertNull("and no data comes with it", intent.data)
    }

    @Test
    fun `opening the page asks the phone to show its own Location settings`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        registerLocationSettingsPage(activity)

        val opened = mutableListOf<Boolean>()
        launchLocationSettings(activity) { opened.add(it) }

        assertEquals("the page opened", listOf(true), opened)
        assertEquals(
            Settings.ACTION_LOCATION_SOURCE_SETTINGS,
            Shadows.shadowOf(activity).nextStartedActivity?.action,
        )
    }

    /**
     * The "no such page on this phone" route, as the App info page helper for the background prompt has
     * it: a phone whose package manager cannot resolve the page throws `ActivityNotFoundException`, and
     * that must be caught, not carried. Driven with a Context that throws it, because Robolectric's own
     * package manager does *not* throw when nothing is registered — it records the intent instead
     * (read: this test's own run, where the unregistered case came back `true`), so the throw has to be
     * arranged rather than assumed.
     */
    @Test
    fun `a phone with no Location settings page is logged, not crashed on`() {
        val bare = object : android.content.ContextWrapper(ApplicationProvider.getApplicationContext()) {
            override fun startActivity(intent: android.content.Intent): Unit =
                throw android.content.ActivityNotFoundException("no Location settings page on this phone")
        }

        val opened = mutableListOf<Boolean>()
        launchLocationSettings(bare) { opened.add(it) }

        assertEquals("the dialog's caller is told the page did not open", listOf(false), opened)
    }
}

/** A phone that has the page: the component that answers the Location settings action. */
private fun registerLocationSettingsPage(activity: Activity) {
    val component = ComponentName(activity, "com.example.fakesettings.LocationSettingsActivity")
    val packageManager = Shadows.shadowOf(activity.packageManager)
    packageManager.addActivityIfNotPresent(component)
    packageManager.addIntentFilterForActivity(
        component,
        IntentFilter(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
        },
    )
}