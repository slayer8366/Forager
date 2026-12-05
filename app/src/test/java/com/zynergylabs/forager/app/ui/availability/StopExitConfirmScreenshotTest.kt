package com.zynergylabs.forager.app.ui.availability

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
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
 * [AvailabilityScreen] over a stand-in map. The sheet and the prompt are each their own window, so each picture is the main
 * window with the overlay window drawn over it, centred (the sheet's window is the screen's size; the dialog's is centred on the
 * device). Robolectric reports no insets, so the band at the foot is not the phone's; the pictures show form, words and colour,
 * not placement against real system bars. Written to build/test-results/testDebugUnitTest/stop-exit-confirm/.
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
        val main = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val overlay = composeRule.onNode(isRoot() and hasAnyDescendant(hasTestTag(overlayTag))).captureToImage().asAndroidBitmap()
        val out = main.copy(Bitmap.Config.ARGB_8888, true)
        Canvas(out).drawBitmap(overlay, ((out.width - overlay.width) / 2).toFloat(), ((out.height - overlay.height) / 2).toFloat(), null)
        val dir = File("build/test-results/testDebugUnitTest/stop-exit-confirm").apply { mkdirs() }
        val file = File(dir, "$name.png")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREENSHOT|${file.absolutePath}|${out.width}x${out.height}")
        assertTrue("the screenshot $name was written", file.length() > 0)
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
