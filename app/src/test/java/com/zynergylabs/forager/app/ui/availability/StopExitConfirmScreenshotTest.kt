package com.zynergylabs.forager.app.ui.availability

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.EXIT_PROMPT_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.HUD_EXIT_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.RECORD_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.STOP_SHEET_TAG
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Dispatch 2026-12-05-01: screenshots of the Stop sheet and of the X's "Exit navigation?" prompt, light and dark, on the real
 * [AvailabilityScreen] over a stand-in map. The sheet and the prompt are each their own window; Robolectric's capture of the
 * activity's root draws every window, so that one capture is the picture. Seen in the first run (47478906879): Robolectric
 * places a dialog window at the screen's top left, not where the phone centres it, and a capture of the dialog's own root
 * returned the activity's pixels, so it is not used. Robolectric reports no insets either. The pictures show form, words and
 * colour, not placement. Written to build/test-results/testDebugUnitTest/stop-exit-confirm/.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StopExitConfirmScreenshotTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(StopExitConfirmRig.declareHostActivity()).around(composeRule)

    private val rig = StopExitConfirmRig(composeRule)

    private fun shoot(name: String, overlayTag: String) {
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()
        assertTrue("$overlayTag is up", composeRule.onAllNodes(hasTestTag(overlayTag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        val dir = File("build/test-results/testDebugUnitTest/stop-exit-confirm").apply { mkdirs() }
        val roots = composeRule.onAllNodes(isRoot()).fetchSemanticsNodes()
        println("SCREENSHOT-ROOTS|$name|${roots.size}|${roots.joinToString { "${it.boundsInWindow}" }}")
        val shots = listOf(
            "" to composeRule.onAllNodes(isRoot()).onFirst().captureToImage(),
            "-window" to composeRule.onNode(isRoot() and hasAnyDescendant(hasTestTag(overlayTag))).captureToImage(),
            "-node" to composeRule.onNodeWithTag(overlayTag).captureToImage(),
        )
        for ((suffix, image) in shots) {
            val out = image.asAndroidBitmap()
            val file = File(dir, "$name$suffix.png")
            file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("SCREENSHOT|${file.absolutePath}|${out.width}x${out.height}")
            assertTrue("the screenshot $name$suffix was written", file.length() > 0)
        }
    }

    private fun stopSheet(dark: Boolean) {
        rig.dark = dark
        rig.setScreen()
        rig.touch(RECORD_TAG)
        shoot(if (dark) "stop-sheet-dark" else "stop-sheet-light", STOP_SHEET_TAG)
    }

    private fun exitPrompt(dark: Boolean) {
        rig.dark = dark
        rig.returning = true
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        shoot(if (dark) "exit-prompt-dark" else "exit-prompt-light", EXIT_PROMPT_TAG)
    }

    @Test fun `the Stop sheet, light`() = stopSheet(dark = false)

    @Test fun `the Stop sheet, dark`() = stopSheet(dark = true)

    @Test fun `the X's Exit navigation prompt, light`() = exitPrompt(dark = false)

    @Test fun `the X's Exit navigation prompt, dark`() = exitPrompt(dark = true)
}
