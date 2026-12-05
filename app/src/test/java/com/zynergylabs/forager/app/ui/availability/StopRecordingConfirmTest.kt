package com.zynergylabs.forager.app.ui.availability

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.text.TextLayoutResult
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
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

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

    // ── RECORD -2296, the owner: "Set Stop apart + spoken title": "Stop recording" in the error colour, a TalkBack-only pane
    // title, no visible title and no new visible words. ──

    private fun textColour(tag: String): Color {
        val node = composeRule.onNode(hasTestTag(tag), useUnmergedTree = true).onChildren().filter(hasText("", substring = true)).onFirst().fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        return layouts.single().layoutInput.style.color
    }

    @Test
    fun `Stop recording is in the theme's error colour, and Keep recording is not`() {
        rig.dark = false
        rig.setScreen()
        rig.touch(RECORD_TAG)
        assertEquals("Stop recording's colour", rig.errorColour, textColour(STOP_SHEET_STOP_TAG))
        assertNotEquals("Keep recording's colour", rig.errorColour, textColour(STOP_SHEET_KEEP_TAG))
    }

    @Test
    fun `in dark too, Stop recording is in the theme's error colour`() {
        rig.dark = true
        rig.setScreen()
        rig.touch(RECORD_TAG)
        assertEquals("Stop recording's colour", rig.errorColour, textColour(STOP_SHEET_STOP_TAG))
    }

    @Test
    fun `the sheet's pane is titled Stop recording? for TalkBack, and no visible text says it`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        val titled = composeRule.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Stop recording?"), useUnmergedTree = true)
            .fetchSemanticsNodes()
        // Every pane title in the tree, for the report: Material's own sheet title may sit beside this one.
        val panes = composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.config[SemanticsProperties.PaneTitle] }
        println("PANE-TITLES|$panes")
        assertEquals("one pane titled Stop recording?", 1, titled.size)
        composeRule.onNodeWithText("Stop recording?").assertDoesNotExist()
        // The visible words are the ruled two and nothing new.
        val texts = composeRule.onAllNodes(hasAnyAncestor(hasTestTag(STOP_SHEET_TAG)) and hasText("", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { n -> n.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text } }
        assertEquals("the sheet's visible words", listOf("Stop recording", "Keep recording"), texts)
    }

    // ── Review S3 (RECORD -2296): Back delivered to the sheet's own window. ──

    @Test
    fun `Back delivered to the sheet's own window keeps recording and closes it`() {
        rig.setScreen()
        rig.touch(RECORD_TAG)
        assertEquals("the sheet is up", 1, rig.count(STOP_SHEET_TAG))
        val shown = ShadowDialog.getShownDialogs().filterIsInstance<ComponentDialog>().filter { it.isShowing }
        assertEquals("one dialog window is showing (the sheet's)", 1, shown.size)
        composeRule.runOnIdle { shown.single().onBackPressedDispatcher.onBackPressed() }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
        assertEquals("no stop", 0, rig.recordCalls)
        assertEquals("the sheet is gone", 0, rig.count(STOP_SHEET_TAG))
    }
}
