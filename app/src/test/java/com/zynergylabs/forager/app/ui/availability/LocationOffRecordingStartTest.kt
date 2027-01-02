package com.zynergylabs.forager.app.ui.availability

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.location.LocationSwitchProbe
import com.zynergylabs.forager.app.location.launchLocationSettings
import com.zynergylabs.forager.app.ui.track.RecordingStartDecision
import com.zynergylabs.forager.app.ui.track.recordStartDecision
import com.zynergylabs.forager.app.ui.track.recordStartDecisionFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Bug 31, job 1: no recording starts while Location is off.
 *
 * Two halves, and this file is both.
 *
 * **The gate.** [recordStartDecisionFor] is the function the record button's tap goes through: it asks
 * the app's own permission and the phone's Location switch, and returns what the tap may do. Both
 * questions are seams here; the Activity uses the platform's real answers. The rig can set the phone's
 * Location switch too (`LocationSwitchTest` does), so nothing about the real answer is uncheckable —
 * these tests replace it only so each case can be driven on its own.
 *
 * **The dialog.** Driven from a real Activity, because the first button's whole claim is the screen it
 * opens: an app cannot switch Location on itself, so the button hands the walker to the phone's own
 * Location settings page, and that intent is read back off the Activity. The host below composes the
 * dialog exactly as `MainActivity` does it, from a flag its two buttons clear.
 *
 * Robolectric's package manager does *not* refuse an intent because nothing handles it — it records it —
 * so the "this phone has no such page" route is arranged with a Context that throws it, in
 * `LocationSwitchTest`; what is checked here is the half this screen owns, that the app goes on and the
 * dialog closes.
 *
 * **These tests were written after the dialog and the gate existed, not before.** They were not seen
 * red first; what shows they bite is five revert runs, one edit each, each restored — named in the
 * report against the test each turned red.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w384dp-h823dp-xxhdpi")
class LocationOffRecordingStartTest {

    /** Stands in for the record button's tap having found Location off: [open] is that tap's flag. */
    class HostActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent {
                var open by remember { mutableStateOf(true) }
                Text(if (open) "the screen behind" else "nothing started")
                if (open) {
                    LocationOffDialog(
                        onTurnOn = {
                            open = false
                            launchLocationSettings(this@HostActivity)
                        },
                        onNotNow = { open = false },
                        overMap = true,
                    )
                }
            }
        }
    }

    private val composeRule = createAndroidComposeRule<HostActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(declareHostActivity()).around(composeRule)

    // ---- the gate: what a tap decides, in the dispatch's order ------------------------------------

    @Test
    fun `with Location off and the permission given, a tap on record decides Location off`() {
        grantLocationPermission()

        val decision = recordStartDecisionFor(phone(), isRecording = false, probe = probeSays(false))

        assertEquals("nothing starts, and the dialog is asked for", RecordingStartDecision.LocationOff, decision)
    }

    @Test
    fun `with Location on and the permission given, a tap on record decides the start`() {
        grantLocationPermission()

        val decision = recordStartDecisionFor(phone(), isRecording = false, probe = probeSays(true))

        assertEquals("it starts", RecordingStartDecision.Start, decision)
    }

    @Test
    fun `without the permission the decision is the refusal, whatever Location does`() {
        denyLocationPermission()

        assertEquals(
            "Location off: still the permission's refusal, not the dialog",
            RecordingStartDecision.PermissionMissing,
            recordStartDecisionFor(phone(), isRecording = false, probe = probeSays(false)),
        )
        assertEquals(
            "Location on: still the permission's refusal",
            RecordingStartDecision.PermissionMissing,
            recordStartDecisionFor(phone(), isRecording = false, probe = probeSays(true)),
        )
    }

    @Test
    fun `a recording that runs stops on a tap, also with Location off`() {
        grantLocationPermission()

        assertEquals(
            "the running recording comes first, so the walker can always end it",
            RecordingStartDecision.Stop,
            recordStartDecisionFor(phone(), isRecording = true, probe = probeSays(false)),
        )
        assertEquals(
            "and the same with Location on",
            RecordingStartDecision.Stop,
            recordStartDecisionFor(phone(), isRecording = true, probe = probeSays(true)),
        )
    }

    @Test
    fun `the order is stop, then permission, then Location off, then start`() {
        // The dispatch's order, read off the decision itself rather than assumed from the caller.
        assertEquals(RecordingStartDecision.Stop, recordStartDecision(isRecording = true, hasPermission = false, isLocationOn = false))
        assertEquals(RecordingStartDecision.PermissionMissing, recordStartDecision(isRecording = false, hasPermission = false, isLocationOn = false))
        assertEquals(RecordingStartDecision.LocationOff, recordStartDecision(isRecording = false, hasPermission = true, isLocationOn = false))
        assertEquals(RecordingStartDecision.Start, recordStartDecision(isRecording = false, hasPermission = true, isLocationOn = true))
    }

    // ---- the dialog: the owner's four words, and what each button does ---------------------------

    @Test
    fun `the dialog is the owner's four words`() {
        composeRule.onNodeWithText("Location is off").assertIsDisplayed()
        composeRule.onNodeWithText("Forager can't record a track without it.").assertIsDisplayed()
        composeRule.onNodeWithText("Turn it on").assertIsDisplayed()
        composeRule.onNodeWithText("Not now").assertIsDisplayed()
    }

    @Test
    fun `Turn it on opens the phone's Location settings page, and the dialog closes`() {
        registerLocationSettingsPage()

        touch(DIALOG_TURN_ON_TAG)

        assertEquals(
            "the phone's own Location settings page",
            Settings.ACTION_LOCATION_SOURCE_SETTINGS,
            Shadows.shadowOf(composeRule.activity).nextStartedActivity?.action,
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Turn it on").assertDoesNotExist()
    }

    @Test
    fun `Not now closes the dialog and opens nothing`() {
        touch(DIALOG_NOT_NOW_TAG)

        assertNull(Shadows.shadowOf(composeRule.activity).nextStartedActivity)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Turn it on").assertDoesNotExist()
    }

    /**
     * The tap on "Turn it on" neither crashes nor leaves the dialog up, whatever the phone does with
     * the page. **Not** a claim that a phone with no such page throws: Robolectric's package manager
     * records the intent instead of refusing it (read: this test's own run), so the throw has to be
     * arranged, and is — in `LocationSwitchTest`, which drives it with a Context that throws it. What
     * is checked here is the half this screen owns: the app goes on and the dialog closes.
     */
    @Test
    fun `Turn it on leaves the app running and the dialog closed`() {
        touch(DIALOG_TURN_ON_TAG)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Turn it on").assertDoesNotExist()
        composeRule.onNodeWithText("Not now").assertDoesNotExist()
    }

    // ---- the decision, asked the way the Activity asks it -------------------------------------------
    //
    // `MainActivity`'s record lambda reads [recordStartDecisionFor] and acts on the answer; the order
    // lives in that function and nowhere else. **No test here drives the record button itself** — the
    // rig has no test that launches the Activity, and building one is a harness project outside this
    // job. So what these two assert is only that the decision the Activity reads, asked the way the
    // Activity asks it, is Location off with Location off and Start with Location on. That the Activity
    // is wired to this function is shown by reading the code, and by a run in which its call site was
    // broken and every test still passed — see the report. Anyone who changes that wiring has no test
    // to tell them.

    @Test
    fun `the decision asked with Location off is Location off, never a start`() {
        val decision = tapDecides(locationOn = false, permissionGranted = true)

        assertEquals(RecordingStartDecision.LocationOff, decision)
    }

    @Test
    fun `the decision asked with Location on is the start, and no dialog`() {
        val decision = tapDecides(locationOn = true, permissionGranted = true)

        assertEquals(RecordingStartDecision.Start, decision)
        assertEquals(
            "and no dialog: the Activity raises one only for Location off, and this is not it",
            false,
            raisesDialog(locationOn = true, permissionGranted = true),
        )
        assertEquals(
            "which Location off does raise",
            true,
            raisesDialog(locationOn = false, permissionGranted = true),
        )
    }

    /**
     * Whether the Activity raises the dialog for this tap: it raises it for one answer and no other
     * (`MainActivity`'s `locationOffDialogOpen`), so this is that branch read as a question.
     */
    private fun raisesDialog(locationOn: Boolean, permissionGranted: Boolean): Boolean =
        tapDecides(locationOn = locationOn, permissionGranted = permissionGranted) == RecordingStartDecision.LocationOff

    /**
     * The decision as the Activity asks it: nothing recording, the permission given as the Activity's
     * own check would answer here, and the phone's Location answer set by the caller.
     */
    private fun tapDecides(locationOn: Boolean, permissionGranted: Boolean): RecordingStartDecision =
        recordStartDecisionFor(
            phone(),
            isRecording = false,
            probe = LocationSwitchProbe { locationOn },
            permissionHeld = { permissionGranted },
        )

    // ---- rig -------------------------------------------------------------------------------------

    private fun phone(): Application = ApplicationProvider.getApplicationContext()

    private fun probeSays(on: Boolean) = LocationSwitchProbe { on }

    private fun grantLocationPermission() {
        Shadows.shadowOf(phone()).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }

    private fun denyLocationPermission() {
        Shadows.shadowOf(phone()).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }

    /** A phone that has the page, so "Turn it on" has something to start. */
    private fun registerLocationSettingsPage() {
        val activity = composeRule.activity
        val component = ComponentName(activity, "com.example.fakesettings.LocationSettingsActivity")
        val packageManager = Shadows.shadowOf(activity.packageManager)
        packageManager.addActivityIfNotPresent(component)
        packageManager.addIntentFilterForActivity(
            component,
            IntentFilter(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply { addCategory(Intent.CATEGORY_DEFAULT) },
        )
    }

    private fun touch(tag: String) {
        composeRule.onNodeWithTag(tag).performTouchInput { click(center) }
        composeRule.waitForIdle()
    }

    /** The host must be known to the package manager before the rule launches it. */
    private fun declareHostActivity() = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, HostActivity::class.java))
        }
    }

    private companion object {
        const val DIALOG_TURN_ON_TAG = "location-off-dialog-turn-on"
        const val DIALOG_NOT_NOW_TAG = "location-off-dialog-not-now"
    }
}