package com.zynergylabs.forager.app.ui.availability

import androidx.activity.ComponentActivity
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
}
