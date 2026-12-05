package com.zynergylabs.forager.app.ui.availability

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.EXIT_PROMPT_TAG
import com.zynergylabs.forager.app.ui.availability.StopExitConfirmRig.Companion.HUD_EXIT_TAG
import com.zynergylabs.forager.app.ui.map.mapChromeFill
import com.zynergylabs.forager.app.ui.theme.ForagerTheme
import com.zynergylabs.forager.app.ui.theme.navigationBarContainerColor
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
 * Dispatch 2026-12-05-01: pictures of the Stop sheet and of the X's "Exit navigation?" prompt, light and dark. Written to
 * build/test-results/testDebugUnitTest/stop-exit-confirm/. What Robolectric can and cannot draw, seen in runs 47478906879 to
 * 47482243086 (each capture saved and looked at):
 * - The prompt: the real [AvailabilityScreen] over a stand-in map, the X touched, and the prompt's own node captured (its
 *   window's root returns the same picture), drawn centred over the activity's capture, where the phone centres a dialog. The
 *   activity's capture does not contain the dialog window, so the composite is the only way to see both.
 * - The sheet: its window cannot be captured here: the sheet node's capture is the scrim's grey alone, the sheet surface not
 *   drawn at its bounds, and its window root's capture is the activity's pixels. So the picture is the sheet's own content
 *   ([StopRecordingSheetContent]) on a surface of the sheet's own colours, with Material's drag handle, at the screen's foot over
 *   the stand-in map. The scrim, the window and the slide-in are not in it; the touch tests use the real sheet.
 * Robolectric reports no insets, so neither picture shows placement against real system bars.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StopExitConfirmScreenshotTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(StopExitConfirmRig.declareHostActivity()).around(composeRule)

    private val rig = StopExitConfirmRig(composeRule)

    private fun write(name: String, out: Bitmap) {
        val dir = File("build/test-results/testDebugUnitTest/stop-exit-confirm").apply { mkdirs() }
        val file = File(dir, "$name.png")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREENSHOT|${file.absolutePath}|${out.width}x${out.height}")
        assertTrue("the screenshot $name was written", file.length() > 0)
    }

    private fun settle() {
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()
    }

    private fun exitPrompt(dark: Boolean) {
        rig.dark = dark
        rig.returning = true
        rig.setScreen()
        rig.touch(HUD_EXIT_TAG)
        settle()
        assertTrue("the prompt is up", composeRule.onAllNodes(hasTestTag(EXIT_PROMPT_TAG), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        val screen = composeRule.onAllNodes(isRoot()).onFirst().captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, true)
        val prompt = composeRule.onNodeWithTag(EXIT_PROMPT_TAG).captureToImage().asAndroidBitmap()
        AndroidCanvas(screen).drawBitmap(prompt, ((screen.width - prompt.width) / 2).toFloat(), ((screen.height - prompt.height) / 2).toFloat(), null)
        write(if (dark) "exit-prompt-dark" else "exit-prompt-light", screen)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun stopSheet(dark: Boolean) {
        composeRule.setContent {
            ForagerTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().testTag(SCENE_TAG)) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Color(0xFFD8D4C8))
                        var x = -size.height
                        while (x < size.width) {
                            drawLine(Color(0xFF7A3FB0), Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = 18f)
                            x += 90f
                        }
                    }
                    Surface(
                        shape = BottomSheetDefaults.ExpandedShape,
                        color = mapChromeFill(navigationBarContainerColor(), overMap = true),
                        contentColor = contentColorFor(navigationBarContainerColor()),
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            BottomSheetDefaults.DragHandle()
                            StopRecordingSheetContent(onStop = {}, onKeep = {})
                        }
                    }
                }
            }
        }
        settle()
        write(if (dark) "stop-sheet-dark" else "stop-sheet-light", composeRule.onNodeWithTag(SCENE_TAG).captureToImage().asAndroidBitmap())
    }

    @Test fun `the Stop sheet, light`() = stopSheet(dark = false)

    @Test fun `the Stop sheet, dark`() = stopSheet(dark = true)

    @Test fun `the X's Exit navigation prompt, light`() = exitPrompt(dark = false)

    @Test fun `the X's Exit navigation prompt, dark`() = exitPrompt(dark = true)

    private companion object {
        const val SCENE_TAG = "stop-sheet-scene"
    }
}
