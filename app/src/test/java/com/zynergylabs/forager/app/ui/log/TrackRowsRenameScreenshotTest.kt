package com.zynergylabs.forager.app.ui.log

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.ui.theme.ForagerTheme
import com.zynergylabs.forager.app.ui.theme.Spacing
import com.zynergylabs.forager.app.ui.theme.navigationBarContainerColor
import com.zynergylabs.forager.app.ui.track.RENAME_TRACK_FAILED_MESSAGE
import com.zynergylabs.forager.app.ui.track.TRACK_RENAME_DIALOG_TAG
import com.zynergylabs.forager.app.ui.track.TrackExportList
import com.zynergylabs.forager.app.ui.track.TrackRenameDialog
import java.io.File
import org.junit.Assert.assertTrue
import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.robolectric.Shadows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Dispatch 2026-12-06-02: pictures, light and dark, written to build/test-results/testDebugUnitTest/track-rows-rename/.
 * - The Tracks list: a renamed walk, an unnamed one, one still recording ("recording" alone), an import, in kilometres.
 * - The details sheet's content (Robolectric cannot draw a sheet's window; see StopExitConfirmScreenshotTest) on a surface of
 *   the sheet's own colours, with Rename beside Share and Delete.
 * - The "Rename track" prompt's own node, an unnamed track's: the empty field showing the start time.
 * - The Tracks list with "Couldn't rename track." above it, as a failed rename leaves it (RECORD -2309).
 * Robolectric reports no insets and draws no keyboard. Synthetic coordinates.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrackRowsRenameScreenshotTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** Robolectric's package manager does not know the test's host activity until it is declared (as TrackDeleteTest does). */
    private val declareHostActivity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(declareHostActivity).around(composeRule)

    private fun write(name: String, out: Bitmap) {
        val dir = File("build/test-results/testDebugUnitTest/track-rows-rename").apply { mkdirs() }
        val file = File(dir, "$name.png")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREENSHOT|${file.absolutePath}|${out.width}x${out.height}")
        assertTrue("the screenshot $name was written", file.length() > 0)
    }

    private fun settle() {
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()
    }

    private fun list(dark: Boolean, errorMessage: String? = null, name: String = "rows") {
        composeRule.setContent {
            ForagerTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize().testTag(SCENE_TAG)) {
                    TrackExportList(
                        tracks = listOf(RECORDING, RENAMED, UNNAMED, IMPORTED),
                        distanceUnit = DistanceUnit.KILOMETERS,
                        onOpenTrackDetails = {},
                        onDeleteTrack = {},
                        errorMessage = errorMessage,
                    )
                }
            }
        }
        settle()
        write(if (dark) "$name-dark" else "$name-light", composeRule.onNodeWithTag(SCENE_TAG).captureToImage().asAndroidBitmap())
    }

    private fun sheet(dark: Boolean) {
        composeRule.setContent {
            ForagerTheme(darkTheme = dark) {
                Surface(
                    color = navigationBarContainerColor(),
                    contentColor = contentColorFor(navigationBarContainerColor()),
                    modifier = Modifier.fillMaxSize().testTag(SCENE_TAG),
                ) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        TrackDetails(
                            track = RENAMED,
                            waypoints = emptyList(),
                            distanceUnit = DistanceUnit.KILOMETERS,
                            getFullRecord = { Result.success(emptyList()) },
                            onDeleteTrack = {},
                            onOpenWaypoint = null,
                            overMap = false,
                            onRenameTrack = { _, _ -> },
                        )
                    }
                }
            }
        }
        settle()
        composeRule.onNodeWithTag(RECORD_DETAILS_DELETE_TAG).assertIsDisplayed()
        write(if (dark) "sheet-dark" else "sheet-light", composeRule.onNodeWithTag(SCENE_TAG).captureToImage().asAndroidBitmap())
    }

    private fun prompt(dark: Boolean) {
        composeRule.setContent {
            ForagerTheme(darkTheme = dark) {
                TrackRenameDialog(currentName = null, startTime = START_TIME_SHOWN, overMap = false, onSave = {}, onDismiss = {})
            }
        }
        settle()
        write(if (dark) "prompt-dark" else "prompt-light", composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).captureToImage().asAndroidBitmap())
    }

    @Test fun `the Tracks rows, light`() = list(dark = false)

    @Test fun `the Tracks rows, dark`() = list(dark = true)

    /** A taller window than the others, so the sheet's whole content, down to its wrapped Delete, is in the picture. */
    @Config(qualifiers = "w360dp-h860dp-xhdpi")
    @Test fun `the details sheet with Rename, light`() = sheet(dark = false)

    @Config(qualifiers = "w360dp-h860dp-xhdpi")
    @Test fun `the details sheet with Rename, dark`() = sheet(dark = true)

    @Test fun `a failed rename's line above the Tracks list, light`() = list(dark = false, errorMessage = RENAME_TRACK_FAILED_MESSAGE, name = "rename-failed")

    @Test fun `a failed rename's line above the Tracks list, dark`() = list(dark = true, errorMessage = RENAME_TRACK_FAILED_MESSAGE, name = "rename-failed")

    @Test fun `the Rename track prompt, light`() = prompt(dark = false)

    @Test fun `the Rename track prompt, dark`() = prompt(dark = true)

    private companion object {
        const val SCENE_TAG = "track-rows-rename-scene"
        const val START_TIME_SHOWN = "Oct 7, 2026, 2:14 PM"

        /** About 6.2 km north over 2 h 10 min, in four legs; synthetic. */
        private val WALK = listOf(0L to 0.0, 40L to 0.014, 90L to 0.034, 130L to 0.0558).map { (minute, lat) ->
            TrackPoint(lat = lat, lng = 0.0, altitude = 100.0 + minute, accuracyMeters = 5f, timestampEpochMillis = 1_791_400_000_000L + minute * 60_000L)
        }
        val RENAMED = Track(id = "t-renamed", name = "Creek walk", startedAtEpochMillis = WALK.first().timestampEpochMillis, endedAtEpochMillis = WALK.last().timestampEpochMillis, points = WALK)
        val UNNAMED = RENAMED.copy(id = "t-unnamed", name = null, points = WALK.take(2), endedAtEpochMillis = WALK[1].timestampEpochMillis)
        val RECORDING = RENAMED.copy(id = "t-rec", name = null, endedAtEpochMillis = null)
        val IMPORTED = RENAMED.copy(id = "t-imported", name = "ridge-loop", importedAtEpochMillis = 1_791_500_000_000L)
    }
}
