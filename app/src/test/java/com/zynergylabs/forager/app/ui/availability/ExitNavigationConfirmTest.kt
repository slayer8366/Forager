package com.zynergylabs.forager.app.ui.availability

import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import com.zynergylabs.forager.app.domain.WaypointNavigation
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.EXIT_PROMPT_EXIT_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.EXIT_PROMPT_KEEP_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.EXIT_PROMPT_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.HUD_EXIT_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.RETURN_TAG
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Dispatch 2026-12-05-01, the owner's "Option 1, but apply to Android also" (RECORD -2288) with "Return only (Recommended)" and
 * "No prompt (Recommended)" (RECORD -2293): during the return, the navigation card's X and the lit Return open "Exit
 * navigation?"; "Exit" ends the return and the track keeps recording; "Keep navigating" and Back keep navigating. While "Arrived"
 * is held the X closes at once. A waypoint or route navigation's X ends at once, as before: that is held by the tests that
 * already say so (`AvailabilityScreenWaypointNavigateTest`, `RouteCardNavigatingButtonsTest`, `RouteCardNavigatedFromCardEndsTest`,
 * `RouteCardStopDeletedWhileNavigatingTest`), unchanged.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExitNavigationConfirmTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(StopExitConfirmRig.declareHostActivity()).around(composeRule)

    private val rig = StopExitConfirmRig(composeRule).apply { returning = true }

    private fun assertPromptUp(after: String) {
        assertEquals("$after: the return did not end", 0, rig.returnCalls)
        assertEquals("$after: the prompt is up", 1, rig.count(EXIT_PROMPT_TAG))
        composeRule.onNodeWithText("Exit navigation?").assertExists()
        composeRule.onNodeWithText("Your track will keep recording.").assertExists()
    }

    @Test
    fun `the X during the return raises Exit navigation and does not end it`() {
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        assertPromptUp("the X")
    }

    @Test
    fun `the lit Return during the return raises Exit navigation and does not end it`() {
        rig.setScreen()
        rig.touch(RETURN_TAG)
        assertPromptUp("the lit Return")
    }

    @Test
    fun `Exit ends the return once and the recording goes on`() {
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        rig.touch(EXIT_PROMPT_EXIT_TAG)
        assertEquals("one end of the return", 1, rig.returnCalls)
        assertEquals("the recording was not touched", 0, rig.recordCalls)
        assertEquals("the prompt is gone", 0, rig.count(EXIT_PROMPT_TAG))
    }

    @Test
    fun `Keep navigating keeps navigating`() {
        rig.setScreen()
        rig.touch(RETURN_TAG)
        rig.touch(EXIT_PROMPT_KEEP_TAG)
        assertEquals("no end", 0, rig.returnCalls)
        assertEquals("the prompt is gone", 0, rig.count(EXIT_PROMPT_TAG))
    }

    @Test
    fun `Back with the X's prompt up keeps navigating`() {
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        assertEquals("the prompt is up", 1, rig.count(EXIT_PROMPT_TAG))
        rig.pressBack()
        assertEquals("no end", 0, rig.returnCalls)
        assertEquals("the prompt is gone", 0, rig.count(EXIT_PROMPT_TAG))
    }

    @Test
    fun `Back during the return still raises the same prompt, unchanged`() {
        rig.setScreen()
        rig.pressBack()
        assertEquals("Back raised the prompt", 1, rig.count(EXIT_PROMPT_TAG))
        assertEquals("Back did not end the return", 0, rig.returnCalls)
    }

    @Test
    fun `while Arrived is held the X closes at once, with no prompt`() {
        rig.returning = false
        rig.arrivalHeld = true
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        assertEquals("closed at once", 1, rig.returnCalls)
        assertEquals("no prompt", 0, rig.count(EXIT_PROMPT_TAG))
    }

    @Test
    fun `while recording and not navigating the Return button starts the return at once`() {
        rig.returning = false
        rig.setScreen()
        rig.touch(RETURN_TAG)
        assertEquals("started at once", 1, rig.returnCalls)
        assertEquals("no prompt", 0, rig.count(EXIT_PROMPT_TAG))
    }

    // ── Review S1 (RECORD -2296): each clause of the rule pinned. Both states are brief in production (the arrival hold starts
    // one update before the return flag drops, TrackRecordingViewModel.kt:430-433; a waypoint start pauses the return in another
    // ViewModel), so a test sets both flags at once. ──

    @Test
    fun `with the return flag and Arrived both set, the X closes at once, with no prompt`() {
        rig.arrivalHeld = true
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        assertEquals("closed at once", 1, rig.returnCalls)
        assertEquals("no prompt", 0, rig.count(EXIT_PROMPT_TAG))
    }

    @Test
    fun `with the return flag and a waypoint navigation both set, the X ends the waypoint at once, with no prompt`() {
        rig.waypointNavigation = WaypointNavigation(StopExitConfirmRig.WAYPOINT_ID, resumesReturn = true)
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        assertEquals("the waypoint navigation ended at once", 1, rig.stopWaypointCalls)
        assertEquals("the return was not touched", 0, rig.returnCalls)
        assertEquals("no prompt", 0, rig.count(EXIT_PROMPT_TAG))
    }

    // ── Review S3 (RECORD -2296): the prompt's own window dismissing it, not the activity's Back toggle. ──

    /** The prompt's window: Compose's dialog is a [ComponentDialog], the one shown. */
    private fun promptDialog(): ComponentDialog {
        val shown = ShadowDialog.getShownDialogs().filterIsInstance<ComponentDialog>().filter { it.isShowing }
        assertEquals("one dialog window is showing", 1, shown.size)
        return shown.single()
    }

    @Test
    fun `a touch outside the prompt's window keeps navigating`() {
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        assertEquals("the prompt is up", 1, rig.count(EXIT_PROMPT_TAG))
        val dialog = promptDialog()
        composeRule.runOnIdle {
            val now = SystemClock.uptimeMillis()
            // Far outside the dialog's own window, as a finger on the dimmed map around it.
            val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, -200f, -200f, 0)
            val up = MotionEvent.obtain(now, now + 50, MotionEvent.ACTION_UP, -200f, -200f, 0)
            dialog.dispatchTouchEvent(down)
            dialog.dispatchTouchEvent(up)
            down.recycle()
            up.recycle()
        }
        composeRule.waitForIdle()
        assertEquals("no end", 0, rig.returnCalls)
        assertEquals("the prompt is gone", 0, rig.count(EXIT_PROMPT_TAG))
    }

    @Test
    fun `Back delivered to the prompt's own window keeps navigating`() {
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        assertEquals("the prompt is up", 1, rig.count(EXIT_PROMPT_TAG))
        val dialog = promptDialog()
        composeRule.runOnIdle { dialog.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals("no end", 0, rig.returnCalls)
        assertEquals("the prompt is gone", 0, rig.count(EXIT_PROMPT_TAG))
    }
}
