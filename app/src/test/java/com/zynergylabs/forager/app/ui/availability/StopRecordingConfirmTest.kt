package com.zynergylabs.forager.app.ui.availability

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertTextEquals
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.RECORD_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.STOP_SHEET_KEEP_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.STOP_SHEET_STOP_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.STOP_SHEET_TAG
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Dispatch 2026-12-05-01, the owner's "Confirm from the bottom" (RECORD -2288): a tap on Stop raises two choices from the bottom
 * of the screen, "Stop recording" and "Keep recording". Only "Stop recording" stops; everything else keeps recording. A tap on
 * Record while not recording still starts at once. The shade's Stop is not on this screen and stays one tap (RECORD -2293, Q-C).
 * That "Stop recording" saves the track is the existing `stopRecording()` path's, which `MainActivity` calls from this callback
 * (`TrackRecordingViewModelTest`); this class asserts the callback.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StopRecordingConfirmTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(StopExitConfirmRig.declareHostActivity()).around(composeRule)

    private val rig = StopExitConfirmRig(composeRule)

    @Test
    fun `a touch on Stop does not stop, and raises the sheet`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        assertEquals("the touch did not stop the recording", 0, rig.recordCalls)
        assertEquals("the sheet is up", 1, rig.count(STOP_SHEET_TAG))
    }

    @Test
    fun `the sheet's two choices read Stop recording then Keep recording`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        composeRule.onNodeWithTag(STOP_SHEET_STOP_TAG).assertTextEquals("Stop recording")
        composeRule.onNodeWithTag(STOP_SHEET_KEEP_TAG).assertTextEquals("Keep recording")
        val stopTop = composeRule.onNodeWithTag(STOP_SHEET_STOP_TAG).fetchSemanticsNode().boundsInRoot.top
        val keepTop = composeRule.onNodeWithTag(STOP_SHEET_KEEP_TAG).fetchSemanticsNode().boundsInRoot.top
        assertEquals("Stop recording sits above Keep recording", true, stopTop < keepTop)
    }

    @Test
    fun `Stop recording stops once and closes the sheet`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        rig.touch(STOP_SHEET_STOP_TAG)
        assertEquals("one stop", 1, rig.recordCalls)
        assertEquals("the sheet is gone", 0, rig.count(STOP_SHEET_TAG))
    }

    @Test
    fun `Keep recording keeps recording and closes the sheet`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        rig.touch(STOP_SHEET_KEEP_TAG)
        assertEquals("no stop", 0, rig.recordCalls)
        assertEquals("the sheet is gone", 0, rig.count(STOP_SHEET_TAG))
    }

    @Test
    fun `a touch on the scrim keeps recording and closes the sheet`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        assertEquals("the sheet is up", 1, rig.count(STOP_SHEET_TAG))
        rig.touchScrim()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        assertEquals("no stop", 0, rig.recordCalls)
        assertEquals("the sheet is gone", 0, rig.count(STOP_SHEET_TAG))
    }

    @Test
    fun `a touch on Record while not recording starts at once, with no sheet`() {
        rig.recording = false
        rig.setScreen()
        rig.touch(RECORD_TAG)
        assertEquals("one start", 1, rig.recordCalls)
        assertEquals("no sheet", 0, rig.count(STOP_SHEET_TAG))
    }

    @Test
    fun `the sheet closes by itself when the recording ends by another route`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        assertEquals("the sheet is up", 1, rig.count(STOP_SHEET_TAG))
        composeRule.runOnIdle { rig.recording = false }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        assertEquals("the sheet is gone", 0, rig.count(STOP_SHEET_TAG))
        assertEquals("nothing called from here", 0, rig.recordCalls)
        composeRule.onNodeWithText("Stop recording").assertDoesNotExist()
    }

    @Test
    fun `the open sheet survives the activity being recreated`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { rig.Screen() }
        composeRule.waitForIdle()
        rig.touch(RECORD_TAG)
        assertEquals("the sheet is up", 1, rig.count(STOP_SHEET_TAG))
        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        assertEquals("the sheet is up again after the restore", 1, rig.count(STOP_SHEET_TAG))
        assertEquals("no stop", 0, rig.recordCalls)
    }
}
